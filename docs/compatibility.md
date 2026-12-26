# 使用与兼容性

## 骑行计时

默认的「骑时」只记录时长。锁屏后继续计时，重启手机会中断。结束后保留结果，直到下次开始。

<img src="images/home.png" width="210" alt="骑时首页">

## 还车提醒

第一次可先试 1 分钟，锁屏听一下铃声。铃声、振动和勿扰模式由系统时钟控制。倒计时从扫码前开始，计费以平台订单为准。

每次点「开始骑行」都会按当前时长请求系统计时。Android 的 [SET_TIMER](https://developer.android.com/reference/android/provider/AlarmClock#ACTION_SET_TIMER) 不返回可供定向重置的计时器标识。骑时不会清除其他计时器。部分时钟会保留上一次提醒，提前还车时可点「查看系统倒计时」取消。

若系统时钟弹到前台，5 秒内返回可继续自动扫码。超过 5 秒可点「继续打开」对应平台，不会再请求计时。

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

## 手动更新

仅在主动检查或下载时访问 GitHub。正式版检查 vX.Y.Z，Debug 版检查 debug-X.Y.Z-构建号。两者分开安装，设置互不相通。下载后会核对 SHA-256、包名、版本和已安装应用的签名，拒绝降级。首次安装更新时，请按系统提示允许骑时安装应用，返回后确认安装。

如果 GitHub 连接失败，可切换网络后重试，或从[发布页](https://github.com/G-JW/RideTime/releases)下载同一通道的 APK。校验失败时请勿安装，文件核对方法见[构建与发布](development.md)。

## 平台入口与兼容性

| 平台 | 扫码入口参考 | 无法派发时 |
|---|---|---|
| 美团单车 · 黄 | [scanQRCode](https://github.com/Simiely/meituan-bike-reminder/blob/main/DEVELOPMENT.md) | 尝试打开美团首页 |
| 哈啰单车 · 蓝 | [支付宝扫一扫](https://github.com/axs66/URL-Scheme) | 先尝试支付宝首页，再尝试哈啰首页 |
| 滴滴青桔 · 绿 | [青桔扫码链接](https://www.v2ex.com/t/1131354) 依次限定青桔独立应用、滴滴出行 | 优先打开滴滴首页，手动点扫码；未安装滴滴时尝试青桔首页 |

以上为公开资料中的候选路径，未确认各 Android 版本都能直达扫码。若平台已接收请求但忽略路径，请手动扫码。没有可用目标应用时不会先请求计时。

Kotlin、Coroutines、AndroidX、Material 3、Okio、ListenableFuture 和 JSpecify 采用 [Apache 2.0](../app/src/main/assets/licenses/Apache-2.0.txt)。DataStore 打包的 Protobuf 适用 [BSD-3-Clause](../app/src/main/assets/licenses/protobuf.txt)。第三方许可不代表本项目已授权。
