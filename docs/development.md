# 构建与发布

## 本地开发

使用 JDK 17、Android SDK Platform 35、Build Tools 35.0.0 和 Platform Tools。
设置 JAVA_HOME 与 ANDROID_HOME，或在 Android Studio Meerkat 中指定 Gradle JDK 与 SDK。
工程固定 AGP 8.9.2、Gradle 8.11.1（Wrapper 校验 SHA-256）、Kotlin 与 Compose 插件 2.1.21。

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb devices
./gradlew :app:installDebug :app:connectedDebugAndroidTest
```

如果本机已在忽略目录 `.tools` 中配置工具链，可在工程根目录先执行以下命令。

```sh
export JAVA_HOME="$PWD/.tools/jdk/Contents/Home" ANDROID_HOME="$PWD/.tools/sdk" GRADLE_USER_HOME="$PWD/.tools/cache"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`，包名后缀为 .debug，可与正式版共存。

## 测试版发布

在原调试签名机器上，提交递增的 versionCode 后运行 `scripts/publish-debug.sh [说明文件]`。脚本会构建并验签、推送 main，等对应提交的 GitHub Actions 通过后发布预发布版，并从公开地址下载核对。需要 GitHub CLI 和仓库写权限。已有版本不会被覆盖。普通推送只执行 CI。

## 正式签名和发布（仅限所有者）

项目所有者可在已配置本地工具链的 Mac 上审阅并交互运行 [首次签名脚本](../scripts/setup-release.sh)。脚本在仓库外创建或复用长期密钥，在本地构建验签，并在所有者确认后将配置写入仅允许 `v*` 标签的 GitHub `release` 环境。已有密钥时，也可运行 `bash scripts/setup-release.sh --mac-dialog`，在 Mac 弹窗中输入密码并确认上传。请分开备份密钥和密码。**切勿在 CI 中运行此脚本。**

也可按以下步骤手动配置。

- 在仓库外按 [PLAN.md §7.3](../PLAN.md#73-所有者一次性创建密钥人工执行) 交互创建长期 JKS，分开备份密钥与密码。使用 keytool -list -v 核对证书 SHA-256。不要把密钥或口令交给聊天、提交到仓库或写入命令行。
- 本地可按 keystore.properties.example 创建 keystore.properties，先设权限 600 再填写。环境变量 ANDROID_KEYSTORE_FILE、ANDROID_KEYSTORE_PASSWORD、ANDROID_KEY_ALIAS、ANDROID_KEY_PASSWORD 优先。运行 `./gradlew --no-daemon :app:assembleRelease`，缺少签名参数会失败。
- GitHub 仓库保护 main 和 v* 标签，限制写入，要求 Android checks 通过。在受保护的 release environment 配置审批与标签限制。添加 Secrets ANDROID_KEYSTORE_BASE64（JKS 的 Base64）、ANDROID_KEYSTORE_PASSWORD、ANDROID_KEY_ALIAS、ANDROID_KEY_PASSWORD，设置变量 ANDROID_SIGNER_SHA256 为证书指纹。Base64 不是加密。具体命令见 PLAN.md §8。
- 在 app/version.properties 递增版本和 versionCode，并在 CHANGELOG.md 添加匹配的二级标题（如 ## v1.1.0）与发布说明。完成 §9 真机验收并备齐签名配置后，在可信 main 提交上按 §8.3 创建并推送匹配 versionName 的 vX.Y.Z 标签。工作流重新执行 CI，再签名、验证指纹、包名和版本，生成校验文件并发布。失败后先检查 Releases 和草稿，不覆盖附件。
- 从本项目 GitHub Releases 下载配对的 APK 与 .sha256，放在同一目录。以下以 v1.1.0为例，需先核对证书指纹再安装。保留已有安装以测试升级。

```sh
shasum -a 256 -c RideTime-v1.1.0.apk.sha256
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs RideTime-v1.1.0.apk
adb install -r RideTime-v1.1.0.apk
```

- 包名为 `com.gjw.ridetime`
- 签名证书 SHA-256 为 `b3df04629885d93684fcf53a29f057c04c644625be194d21bda8da7d653089ce`
