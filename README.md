![骑时 · 骑行有时，还车有数](docs/images/ride.svg)

# 骑时

出发时点一下，看看这趟骑了多久。骑共享单车时，也可以让系统时钟提醒你还车，再打开扫码页。

**Android 8.0 及以上** · 简体中文 · 无需注册 · 不读取订单或定位

[下载 v1.0.0 正式版 APK](https://github.com/G-JW/RideTime/releases/download/v1.0.0/RideTime-v1.0.0.apk) · [SHA-256](https://github.com/G-JW/RideTime/releases/download/v1.0.0/RideTime-v1.0.0.apk.sha256) · [所有版本](https://github.com/G-JW/RideTime/releases) · [使用说明](#怎么用) · [本地构建](#本地开发)

正式版与早期 Debug 测试版可以共存，设置互不相通。首次安装正式版时，请重新选择常用平台。

<details>
<summary>怎样核对正式包？</summary>

下载同一版本的 APK 和 `.sha256` 文件，在下载目录运行 `shasum -a 256 -c RideTime-v1.0.0.apk.sha256`。如已安装 Android Build Tools，可用 `apksigner verify --print-certs RideTime-v1.0.0.apk` 核对正式签名。

- 包名为 `com.gjw.ridetime`
- 签名证书 SHA-256 为 `b3df04629885d93684fcf53a29f057c04c644625be194d21bda8da7d653089ce`

</details>

## 怎么用

### 只记录骑行时长

新安装默认选中「骑时」。点「开始骑行」后，锁屏或切换应用都能继续计时。到达后点「结束骑行」，本次结果会保留到下一次开始。重启手机会中断计时。这个模式无需安装其他应用，也不会设置还车提醒。

| 出发前 | 骑行中 | 结束后 |
| :---: | :---: | :---: |
| ![骑时首页](docs/images/home.png) | ![深色模式下的实时计时](docs/images/riding.png) | ![本次骑行时长](docs/images/finished.png) |

### 设置还车提醒并扫码

点首页右上角的齿轮，在「平台」里选美团、哈啰或青桔。点首页的分钟数调整提醒时间，再点「开始骑行」。骑时会先请求系统时钟倒计时，再尝试打开对应的扫码页。

| 美团单车 | 哈啰单车 | 滴滴青桔 |
| :---: | :---: | :---: |
| ![美团单车浅色首页](docs/images/meituan.png) | ![哈啰单车深色首页](docs/images/hello.png) | ![青桔单车深色首页](docs/images/qingju.png) |
| 美团扫一扫 | 支付宝扫一扫 | 青桔或滴滴扫一扫 |

如果只打开了平台首页，请手动点「扫一扫」。系统时钟弹出时，**5 秒内返回骑时**可继续自动扫码。超过 5 秒，点「打开」继续，不会重复设置倒计时。

**首次使用建议先试 1 分钟。** 在系统时钟确认倒计时已开始，锁屏检查能否听见提醒。铃声、振动和勿扰模式由手机控制。计时可能早于开锁，请以单车平台的还车结果为准。提前还车后，记得到系统时钟取消多余的倒计时。

## 按自己的习惯设置

「启动模式」决定何时请求计时。「自动打开单车平台」决定计时后是否接着扫码。两项只对外部单车平台生效。

| 应用设置 | 平台选择 | 高级设置 | 提醒时间 |
| :---: | :---: | :---: | :---: |
| ![设置页](docs/images/settings.png) | ![四个平台](docs/images/platforms.png) | ![高级设置默认值](docs/images/advanced.png) | ![提醒时间快捷选择和滑块](docs/images/duration.png) |

以上均为 Android 15 模拟器截图。主题色随平台切换，桌面图标默认白底。开启「桌面图标底色跟随平台」后，退出应用才更新图标，部分桌面可能延迟刷新。

在「应用设置 → 高级设置」中调整下列时间。已有设置会在升级时保留。

| 设置 | 默认值 | 什么时候用 |
| --- | ---: | --- |
| 提醒时间 | 50 分钟 | 按自己的骑行习惯选择 1–180 分钟，首页也能改 |
| 扫码延迟 | 1 秒 | 如果系统时钟来不及启动，可试试 1.5 或 2 秒，可调范围为 0.1–5 秒 |
| 再次启动间隔 | 60 秒 | 自动模式下，离开首页满这个时间再返回，会请求新的倒计时。可调范围为 1–3600 秒 |

「返回时自动开始」默认开启，只在自动模式下生效。从最近任务返回也可能触发。只想查看上次状态时，可关闭这个开关。若桌面支持快捷菜单，长按图标选「应用设置」或「打开首页」也不会触发计时。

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

项目所有者可在已配置本地工具链的 Mac 上审阅并交互运行 [首次签名脚本](scripts/setup-release.sh)。脚本在仓库外创建或复用长期密钥，在本地构建验签，并在所有者确认后将配置写入仅允许 `v*` 标签的 GitHub `release` 环境。已有密钥时，也可运行 `bash scripts/setup-release.sh --mac-dialog`，在 Mac 弹窗中输入密码并确认上传。请分开备份密钥和密码。**切勿在 CI 中运行此脚本。**

也可按以下步骤手动配置。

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

## 平台入口与兼容性

| 平台 | 扫码入口参考 | 无法派发时 |
|---|---|---|
| 美团单车 · 黄 | [scanQRCode](https://github.com/Simiely/meituan-bike-reminder/blob/main/DEVELOPMENT.md) | 尝试打开美团首页 |
| 哈啰单车 · 蓝 | [支付宝扫一扫](https://github.com/axs66/URL-Scheme) | 先尝试支付宝首页，再尝试哈啰首页 |
| 滴滴青桔 · 绿 | [青桔扫码链接](https://www.v2ex.com/t/1131354) 依次限定青桔独立应用、滴滴出行 | 优先打开滴滴首页，手动点扫码；未安装滴滴时尝试青桔首页 |

以上为公开资料中的候选路径，未确认各 Android 版本都能直达扫码。若平台已接收请求但忽略路径，请手动扫码。没有可用目标应用时不会先请求计时。

Kotlin、Coroutines、AndroidX、Material 3、Okio、ListenableFuture 和 JSpecify 采用 [Apache 2.0](app/src/main/assets/licenses/Apache-2.0.txt)。DataStore 打包的 Protobuf 适用 [BSD-3-Clause](app/src/main/assets/licenses/protobuf.txt)。第三方许可不代表本项目已授权。
