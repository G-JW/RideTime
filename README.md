# 骑时

骑行有时，还车有数。Android 8.0 起，简体中文。

## 下载测试版

[下载第七版 Debug APK](https://github.com/G-JW/RideTime/releases/download/debug-1.0.0-7/RideTime-1.0.0-debug.7.apk) · [预发布记录和 SHA-256](https://github.com/G-JW/RideTime/releases/tag/debug-1.0.0-7)

可直接覆盖安装前六版。此包可调试，尚未完成真机验收。桌面长按菜单取决于启动器支持，首页右上角齿轮始终可进入设置。

## 本地开发

使用 JDK 17、Android SDK Platform 35、Build Tools 35.0.0 和 Platform Tools。
设置 JAVA_HOME 与 ANDROID_HOME，或在 Android Studio Meerkat 中指定 Gradle JDK 与 SDK。
工程固定 AGP 8.9.2、Gradle 8.11.1（Wrapper 校验 SHA-256）、Kotlin 与 Compose 插件 2.1.21。

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb devices
./gradlew :app:installDebug :app:connectedDebugAndroidTest
```

本次初始化使用了未入库的本地工具。该目录仍在时，可在工程根目录执行以下命令，再运行上述检查。

```sh
export JAVA_HOME="$PWD/.tools/jdk/Contents/Home" ANDROID_HOME="$PWD/.tools/sdk" GRADLE_USER_HOME="$PWD/.tools/cache"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`，包名后缀为 .debug，可与正式版共存。

## 使用

新安装默认使用白色的「骑时」。点「开始骑行」独立记录时长，锁屏或切到后台后继续计时。点「结束骑行」保留结果，下一次开始时替换。重启手机会中断计时。此模式不设置提醒，也不打开其他应用。

在「应用设置 → 平台」切换到美团、哈啰或青桔，可使用以下功能。升级时保留已保存的平台。

1. 默认手动开始，提醒 50 分钟。点首页时长或进入高级设置，可选 15、30、45、50、60、90 分钟，拖动滑块或用 ± 微调；也可手动输入 1–180 分钟。建议先设 1 分钟，检查系统时钟通知、静音和勿扰设置，锁屏等待提醒，试完手动清理。
2. “自动打开单车平台”默认开启。提交系统倒计时请求后，默认等 1 秒再尝试扫码。关闭后，首页主按钮变为“打开”加平台名称，点击只打开扫码，不会重复计时。扫码延迟保留到下次开启时使用。在应用设置 → 高级设置 → 扫码延迟可选 0.1–5 秒，步长 0.1 秒，三平台共用。若没有建立倒计时，可尝试 1.5 或 2 秒。若系统时钟弹出，5 秒内返回骑时会按原延迟继续扫码。超时后点“打开”即可继续，无需重新计时。扫码失败时只重试扫码，避免再次开始计时。
3. 选择「打开应用自动开始」后，桌面冷启动会尝试新建倒计时。「高级设置 → 再次打开自动开始」默认开启，首页离开前台满 10 秒后返回也会尝试新建倒计时，包括最近任务返回。间隔可设 1–3600 秒。若只想查看首页，可用长按快捷菜单，或关闭此开关。时钟交接和等待手动扫码时不触发新计时。


扫码、解锁和确认还车都由用户在所选平台操作。计时可能早于解锁。应用无法确认计时结果，无法取消外部任务，无法保证避免超时费用。请在系统时钟核实提醒，在所选平台确认还车成功。提醒及锁屏表现由系统和时钟决定。应用无联网服务，不采集个人数据。

## 测试版发布

在原调试签名机器上，提交递增的 versionCode 后运行 `scripts/publish-debug.sh [说明文件]`。脚本会构建并验签、推送 main，等对应提交的 GitHub Actions 通过后发布预发布版，并从公开地址下载核对。需要 GitHub CLI 和仓库写权限。已有版本不会被覆盖。普通推送只执行 CI。

## 正式签名和发布（仅限所有者）

- 在仓库外按 [PLAN.md §7.3](PLAN.md#73-所有者一次性创建密钥人工执行) 交互创建长期 JKS，分开备份密钥与密码。使用 keytool -list -v 核对证书 SHA-256。不要把密钥或口令交给聊天、提交到仓库或写入命令行。
- 本地可按 keystore.properties.example 创建 keystore.properties，先设权限 600 再填写。环境变量 ANDROID_KEYSTORE_FILE、ANDROID_KEYSTORE_PASSWORD、ANDROID_KEY_ALIAS、ANDROID_KEY_PASSWORD 优先。运行 `./gradlew --no-daemon :app:assembleRelease`，缺少签名参数会失败。
- GitHub 仓库保护 main 和 v* 标签，限制写入，要求 Android checks 通过。在受保护的 release environment 配置审批与标签限制。添加 Secrets ANDROID_KEYSTORE_BASE64（JKS 的 Base64）、ANDROID_KEYSTORE_PASSWORD、ANDROID_KEY_ALIAS、ANDROID_KEY_PASSWORD，设置变量 ANDROID_SIGNER_SHA256 为证书指纹。Base64 不是加密。具体命令见 PLAN.md §8。
- 版本仅改 app/version.properties，递增 versionCode。完成 §9 真机验收并备齐签名配置后，在可信 main 提交上按 §8.3 创建并推送匹配 versionName 的 vX.Y.Z 标签。工作流重新执行 CI，再签名、验证指纹、包名和版本，生成校验文件并发布。失败后先检查 Releases 和草稿，不覆盖附件。
- 从本项目 GitHub Releases 下载配对的 APK 与 .sha256，放在同一目录。以下以首版为例，需先核对证书指纹再安装。保留已有安装以测试升级。

```sh
shasum -a 256 -c RideTime-v1.0.0.apk.sha256
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs RideTime-v1.0.0.apk
adb install -r RideTime-v1.0.0.apk
```

## v1.0.0（预发布测试中）

在设置中选择平台。三家共用一个提醒时长，应用主题色立即切换。桌面图标默认白底，可在设置中开启“桌面图标底色跟随平台”，退出应用后生效。部分桌面会缓存旧图标或使用系统配色。

| 平台 | 扫码入口参考 | 无法派发时 |
|---|---|---|
| 美团单车 · 黄 | [scanQRCode](https://github.com/Simiely/meituan-bike-reminder/blob/main/DEVELOPMENT.md) | 尝试打开美团首页 |
| 哈啰单车 · 蓝 | [支付宝扫一扫](https://github.com/axs66/URL-Scheme) | 先尝试支付宝首页，再尝试哈啰首页 |
| 滴滴青桔 · 绿 | [青桔扫码链接](https://www.v2ex.com/t/1131354) 依次限定青桔独立应用、滴滴出行 | 优先打开滴滴首页，手动点扫码；未安装滴滴时尝试青桔首页 |

以上为公开资料中的候选路径，未确认各 Android 版本都能直达扫码。若平台已接收请求但忽略路径，请手动扫码。没有可用目标应用时不会先请求计时。

Kotlin、Coroutines、AndroidX、Material 3、Okio、ListenableFuture 和 JSpecify 采用 [Apache 2.0](app/src/main/assets/licenses/Apache-2.0.txt)。DataStore 打包的 Protobuf 适用 [BSD-3-Clause](app/src/main/assets/licenses/protobuf.txt)。第三方许可不代表本项目已授权。
