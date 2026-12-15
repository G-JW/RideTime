# RideTime · 骑时

骑行有时，还车有数。Android 8.0 起，简体中文。

## 下载测试版

[下载第二版 Debug APK](https://github.com/G-JW/RideTime/releases/download/debug-1.0.0-2/RideTime-1.0.0-debug.2.apk) · [预发布记录和 SHA-256](https://github.com/G-JW/RideTime/releases/tag/debug-1.0.0-2)

可直接覆盖安装第一版。测试包可调试，尚未完成真机验收。首次打开后返回桌面长按图标。如果没有“应用设置”，点首页右上角齿轮 → 添加设置到桌面，按系统提示确认。固定快捷方式取决于桌面支持。当前仅支持美团，配色与图标使用美团黄，系统主题图标可能覆盖底色。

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

1. 首次打开默认手动开始，提醒 50 分钟。应用设置可改为 1–180 分钟。建议先设 1 分钟，检查系统时钟通知、静音和勿扰设置，锁屏等待提醒，试完手动清理。
2. 点“开始骑行”会先提交系统倒计时，再尝试打开美团。若系统时钟需要确认，请完成操作并返回 RideTime 继续打开美团。扫码失败时只重试打开美团，避免再次开始计时。
3. 设置中确认自动模式后，下次明确的桌面启动才可能触发。长按图标选择“应用设置”或“打开首页”均不会计时。如桌面不支持快捷菜单，从最近任务返回首页进入设置。部分桌面只恢复任务，需要手动开始。

扫码、解锁和确认还车都由用户在美团操作。计时可能早于解锁。应用无法确认计时结果，无法取消外部任务，无法保证避免超时费用。请在系统时钟核实提醒，在美团确认还车成功。提醒及锁屏表现由系统和时钟决定。应用无联网服务，不采集个人数据。

## 签名和发布（仅限所有者）

- 在仓库外按 [PLAN.md §7.3](PLAN.md#73-所有者一次性创建密钥人工执行) 交互创建长期 JKS，分开备份密钥与密码。使用 keytool -list -v 核对证书 SHA-256。不要把密钥或口令交给聊天、提交到仓库或写入命令行。
- 本地可按 keystore.properties.example 创建 keystore.properties，先设权限 600 再填写。环境变量 ANDROID_KEYSTORE_FILE、ANDROID_KEYSTORE_PASSWORD、ANDROID_KEY_ALIAS、ANDROID_KEY_PASSWORD 优先。运行 `./gradlew --no-daemon :app:assembleRelease`，缺少签名参数会失败。
- GitHub 仓库保护 main 和 v* 标签，限制写入，要求 Android checks 通过。在受保护的 release environment 配置审批与标签限制。添加 Secrets ANDROID_KEYSTORE_BASE64（JKS 的 Base64）、ANDROID_KEYSTORE_PASSWORD、ANDROID_KEY_ALIAS、ANDROID_KEY_PASSWORD，设置变量 ANDROID_SIGNER_SHA256 为证书指纹。Base64 不是加密。具体命令见 PLAN.md §8。
- 版本仅改 app/version.properties，递增 versionCode。完成 §9 真机验收并经所有者确认后，由所有者在可信 main 提交上按 §8.3 创建并推送匹配 versionName 的 vX.Y.Z 标签。工作流重新执行 CI，再签名、验证指纹、包名和版本，生成校验文件并发布。失败后先检查 Releases 和草稿，不覆盖附件。
- 从本项目 GitHub Releases 下载配对的 APK 与 .sha256，放在同一目录。以下以首版为例，需先核对证书指纹再安装。保留已有安装以测试升级。

```sh
shasum -a 256 -c RideTime-v1.0.0.apk.sha256
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs RideTime-v1.0.0.apk
adb install -r RideTime-v1.0.0.apk
```

## v1.0.0（预发布测试中）

首版仅提供美团单车入口、系统倒计时、手动或自动启动、桌面快捷菜单和浅深外观。参考 [Simiely 的开发文档](https://github.com/Simiely/meituan-bike-reminder/blob/main/DEVELOPMENT.md) 独立实现。仅尝试限定美团包名的 scanQRCode 候选，明确派发失败后才尝试首页。若路径被美团忽略，请手动扫一扫。该 URI 和 1 秒切换间隔尚未实机验证，暂无已确认兼容机型。

Kotlin、Coroutines、AndroidX、Material 3、Okio、ListenableFuture 和 JSpecify 采用 [Apache 2.0](app/src/main/assets/licenses/Apache-2.0.txt)。DataStore 打包的 Protobuf 适用 [BSD-3-Clause](app/src/main/assets/licenses/protobuf.txt)。第三方许可不代表本项目已授权。
