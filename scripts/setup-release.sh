#!/usr/bin/env bash
# Run interactively on the owner's Mac only. Never source this script.
set +x
set -euo pipefail
umask 077
trap 'echo "配置中断（第 $LINENO 行），请检查上一条报错。" >&2' ERR
fail() { echo "$*" >&2; exit 1; }
dialog() {
    osascript - "$1" <<'APPLESCRIPT'
on run argv
    return text returned of (display dialog (item 1 of argv) default answer "" with hidden answer with title "骑时 · 本机签名" buttons {"取消", "继续"} default button "继续" cancel button "取消")
end run
APPLESCRIPT
}
cd "$(git rev-parse --show-toplevel)"
[[ -t 0 && -t 1 || ${1:-} == --mac-dialog ]] || { echo "请在自己的终端中运行。"; exit 1; }
repo=G-JW/RideTime
[[ $(git remote get-url origin) == "https://github.com/$repo.git" ]] || fail "远程仓库不匹配"
export JAVA_HOME="$PWD/.tools/jdk/Contents/Home" ANDROID_HOME="$PWD/.tools/sdk" GRADLE_USER_HOME="$PWD/.tools/cache"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
key="$HOME/Android/keystores/ridetime-release.jks"
envpath="repos/$repo/environments/release"
gh auth status --hostname github.com >/dev/null 2>&1 || { echo "请先运行 gh auth login"; exit 1; }
[[ $(gh api "repos/$repo" --jq .permissions.admin) == true ]] || fail "请检查 GitHub 仓库管理权限。"
mkdir -p "$(dirname "$key")"
if [[ ! -f $key ]]; then
    [[ ! -L $key && ${1:-} != --mac-dialog ]] || fail "需要先在终端创建密钥。"
    echo "将在 $key 创建长期签名。请保存密码，私钥密码提示处可回车沿用。"
    read -r -p '确认这是首次签名？输入 CREATE 继续：' response
    [[ $response == CREATE ]] || exit 1
    keytool -genkeypair -keystore "$key" -storetype JKS -keyalg RSA -keysize 2048 \
        -validity 10950 -alias ridetime -dname 'CN=RideTime'
else
    echo "将使用已有签名文件 ${key}，不会覆盖。"
fi
if [[ ${1:-} == --mac-dialog ]]; then
    store=$(dialog "请输入已创建的 ridetime-release.jks 密钥库密码。密码只用于本机签名，上传 GitHub 前会另行确认。")
    pass=$(dialog "请输入私钥密码。如果与密钥库密码相同，留空点继续。")
else
    read -r -s -p '请输入密钥库密码：' store; echo
    read -r -s -p '私钥密码（相同请回车）：' pass; echo
fi
[[ -n $store ]] || fail "密钥库密码不能为空。"
pass=${pass:-$store}
echo "正在检查密钥库和 ridetime 别名…"
public=$(mktemp)
trap 'rm -f "$public"' EXIT
STORE_PASS="$store" keytool -exportcert -keystore "$key" -alias ridetime -storepass:env STORE_PASS -file "$public" ||
    fail "无法导出证书。请核对密钥库密码和别名。"
fingerprint=$(shasum -a 256 "$public" | cut -d' ' -f1)
echo "证书 SHA-256 $fingerprint"
ANDROID_KEYSTORE_FILE="$key" ANDROID_KEYSTORE_PASSWORD="$store" ANDROID_KEY_ALIAS=ridetime ANDROID_KEY_PASSWORD="$pass" \
    ./gradlew --offline --no-daemon --no-build-cache :app:assembleRelease
apk=app/build/outputs/apk/release/app-release.apk
cert=$("$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs "$apk")
[[ $cert != *"CN=Android Debug"* && $cert == *"certificate SHA-256 digest: $fingerprint"* ]] || fail "候选 APK 的证书不匹配。"
if [[ ${1:-} == --mac-dialog ]]; then
    osascript -e 'display dialog "本机 APK 已验签。将长期密钥及密码写入 G-JW/RideTime 的 GitHub release 环境 Secrets，并保存公开证书指纹？仅允许 v* 标签使用。" with title "骑时 · 配置 GitHub" buttons {"仅本机签名", "确认上传"} default button "仅本机签名" cancel button "仅本机签名"' >/dev/null || exit 0
else
    read -r -p "确认将签名配置写入 $repo 的 release 环境？输入 UPLOAD 继续：" response
    [[ $response == UPLOAD ]] || exit 0
fi
names=$(gh api "repos/$repo/environments" --jq '.environments[].name')
if ! grep -Fxq release <<<"$names"; then
    echo '{"deployment_branch_policy":{"protected_branches":false,"custom_branch_policies":true}}' | gh api -X PUT "$envpath" --input - --silent
fi
[[ $(gh api "$envpath" --jq .deployment_branch_policy.custom_branch_policies) == true ]] || { echo '请先将 release 环境限制为 v* 标签。'; exit 1; }
policies=$(gh api "$envpath/deployment-branch-policies" --jq '.branch_policies[] | [.type,.name] | join("/")')
if [[ -z $policies ]]; then
    gh api -X POST "$envpath/deployment-branch-policies" -f type=tag -f 'name=v*' --silent
elif [[ $policies != 'tag/v*' ]]; then
    echo '请检查已有部署规则，只允许 v* 标签。'; exit 1
fi
previous=$(gh variable list -R "$repo" --env release --json name,value --jq '.[]|select(.name=="ANDROID_SIGNER_SHA256")|.value')
[[ -z $previous || $previous == "$fingerprint" ]] || { echo '已有证书指纹不同，停止配置。'; exit 1; }
gh variable set ANDROID_SIGNER_SHA256 -R "$repo" --env release --body "$fingerprint"
printf %s "$store" | gh secret set ANDROID_KEYSTORE_PASSWORD -R "$repo" --env release
printf %s "$pass" | gh secret set ANDROID_KEY_PASSWORD -R "$repo" --env release
unset store pass
printf %s ridetime | gh secret set ANDROID_KEY_ALIAS -R "$repo" --env release
base64 < "$key" | tr -d '\n' | gh secret set ANDROID_KEYSTORE_BASE64 -R "$repo" --env release
echo "配置完成。请将 $key 和密码分开备份。已生成本机验收包 $apk"
