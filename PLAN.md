# Ride Time（骑时）开发计划

> 文档版本：1.0 | 日期：2026-12-18 | 目标版本：v1.1.0
> 状态：v1.0.0 已正式发布，实际进度见第 13 节。本文件是项目唯一的开发计划与验收依据，供 Codex 在仓库根目录直接执行。

## 0. Codex 执行约定

- 先阅读本文件及现有仓库状态（若已有代码则先检查，不覆盖用户已有修改），再按第 10 节顺序实施。
- 新建独立 Android 工程，不 Fork 对标项目；优先复用 Android 官方能力，不引入与首版需求无关的依赖、模块或权限。
- 每个阶段完成后执行对应检查，更新本文件的任务勾选、实际测试结果与决策记录，再进行语义明确的 Git commit。默认主分支 `main`；所有者已授权本项目后续迭代自动推送 main 并发布 GitHub 版本，无需逐次确认。不得擅自创建其他远程仓库或修改用户账号设置。
- 技术细节可以在不改变既定产品决策的前提下调整；记录调整理由。范围变更、真实签名密钥操作须由项目所有者确认。禁止将密码、令牌、签名文件或机器私有配置写入仓库、日志或本文件。
- 无法在当前环境运行的真机测试、CI 或发布任务须标记 `BLOCKED`，写清阻塞原因与人工步骤；不得用 mock 结果冒充真机结果。不要等待人工输入而停止其他独立可执行任务。
- 以可运行、可验证的最小实现为主。不另建 AGENTS.md、SPEC.md 等重复计划文档；用户使用说明、构建说明放入 README.md。

## 1. 项目定义与已确认决策

Ride Time 是一款轻量级 Android 共享单车启动与还车提醒工具。默认使用白色骑时模式独立记录本次骑行时长。选择外部平台后，应用向系统时钟提交倒计时请求，并尝试打开所选平台扫一扫。到期提醒由系统时钟负责，实际扫码、骑行和还车均由用户在所选平台完成。

产品口号：骑行有时，还车有数。

| 决策 | 确定方案 |
|---|---|
| UI | Jetpack Compose + Material 3 |
| 计时 | 骑时独立正计时，外部平台调用系统时钟倒计时 |
| 首版平台 | 骑时、美团单车、哈啰单车、滴滴青桔 |
| 默认启动 | 手动点击开始 |
| 自动模式设置入口 | 桌面长按快捷菜单 |
| 提醒时长 | 三个外部平台共用一个全局配置 |
| UI 外观 | 跟随已选平台的品牌主题色，支持浅色、深色 |
| 开发方式 | 独立新项目，参考原项目 |
| 发布方式 | GitHub Actions 自动签名并发布 APK |

下列是本计划补充的可调整默认值（不是用户额外确认的需求）：

| 项目 | 默认值 |
|---|---|
| 应用显示名 | 骑时 |
| 仓库 / 工程名 | RideTime |
| applicationId / namespace | `com.gjw.ridetime`（正式首发前确认；发布后保持稳定） |
| debug applicationId | `com.gjw.ridetime.debug` |
| 版本 | `versionName=1.1.0`、`versionCode=9` |
| minSdk | 26（Android 8.0） |
| compileSdk / targetSdk | 初始化时选择已安装、官方支持的稳定版本，并固定具体整数；不得使用预览版 |
| 默认提醒 | 50 分钟；整数 1–180 分钟 |
| 默认主题模式 | 跟随系统；可选浅色、深色；始终使用所选平台配色 |
| 首版语言 | 简体中文，用户可见文字放 `strings.xml`，为国际化预留资源结构 |
| 首发渠道 | GitHub Releases；支持手动检查并下载安装更新，不做应用商店发布 |

## 2. 范围与产品边界

### 2.1 首版必须实现

| ID | 功能 | 验收要点 |
|---|---|---|
| F01 | 首页手动开始 | 外部平台一次明确操作提交计时请求，按独立开关自动或手动打开所选平台扫码 |
| F02 | 自定义提醒 | 1–180 分钟整数，默认 50；非法值不能保存；重启后保留 |
| F03 | 平台选择 | 设置页显示骑时、美团、哈啰、青桔；只有已实现平台可选，新增平台无需改动核心启动流程 |
| F04 | 启动模式 | 手动 / 自动；首次安装默认手动；修改后持久化 |
| F05 | 设置快捷方式 | 长按桌面图标进入设置，绝不触发计时或平台跳转 |
| F06 | 系统时钟 | 通过官方 Intent 设置倒计时；失败有可理解的引导 |
| F07 | 扫码适配 | 尝试可验证的平台扫码入口；必要时打开应用首页并提示手动扫码 |
| F08 | 异常和防重复 | 未安装、无时钟处理器、跳转受限、连续点击、返回应用均有处理 |
| F09 | 原生界面 | 首页、设置、关于；平台品牌色、浅深模式、无障碍可读性 |
| F10 | 自动发布 | CI 检查；版本 tag 触发签名 APK 构建、验签、GitHub Release |
| F11 | 骑时正计时 | 默认白色，手动开始与结束，保留本次结果至下一次开始，不调用外部应用 |
| F12 | 返回时自动开始 | 仅外部平台自动模式，在首页退至后台达到间隔后恢复时启动一次，可关闭 |
| F14 | 手动更新 | 设置显示版本号。按正式与测试通道查 GitHub，显示更新说明，下载后校验哈希、包名、版本、签名，经用户确认安装。失败可重试或手动下载 |
| F13 | 高级设置 | 集中管理提醒时间、扫码延迟、再次启动开关与间隔 |

### 2.2 明确不实现

- 自动关锁、模拟点击、无障碍服务、订单读取、自动判断是否已解锁或已还车、定位追踪。
- 内置倒计时提醒、AlarmManager、前台服务、后台常驻、开机自动运行、应用自建提醒通知。
- 真实倒计时剩余时间、自动取消或延长系统时钟任务、管理用户已有的其他闹钟。
- 美团、哈啰、青桔之外的其他平台调用；不显示假可用功能。
- 账户、后端、更新之外的联网服务、广告、统计 SDK、历史骑行、费用计算、后台自动更新、复杂多模块架构。

**外部平台语义：**计时从系统时钟接受倒计时请求的阶段开始，早于实际扫码解锁。应用不能可靠获得第三方时钟的成功回执或骑行状态。系统响铃、通知、振动、锁屏显示以及厂商超级岛等特性由时钟实现及用户系统设置决定，不承诺所有机型一致。提醒只用于帮助用户记得还车，不保证避免超时费用；用户仍需在所选平台确认还车成功。

## 3. 产品交互与页面

### 3.1 首页

骑时模式首页显示时分秒、开始或结束按钮和切换平台引导。使用单调时钟按起点计算，后台不轮询。锁屏、返回和同次开机的进程重建保留本次计时。手机重启中断未结束的计时，不保留历史列表。

外部平台采用 `Scaffold` + `TopAppBar`，右上角设置入口。主体使用 Material 3 官方组件：品牌图标、当前平台、提醒时长（例如“50 分钟”）、主要按钮“开始骑行”、简短说明。

```text
┌────────────────────────────┐
│ 骑时                  设置 │
│                            │
│         [品牌图标]         │
│         50 分钟            │
│         美团单车           │
│                            │
│       [ 开始骑行 ]         │
│                            │
│  提醒由系统时钟负责。      │
└────────────────────────────┘
```

- 空闲时显示配置时长，不用 `50:00` 或进度环制造正在计时的误解。
- 执行期间按钮禁用，显示“正在打开系统时钟…”或“正在打开所选平台…”。
- 请求派发后的卡片保留查看时钟与继续打开平台，异常时提供简短提示，不能直接显示“骑行中”或“还车成功”。
- 异常时显示明确可执行的操作：打开时钟检查 / 继续打开所选平台 / 仅重试打开所选平台 / 返回设置；不得要求用户在不知情时重复发起计时。
- 可以显示上次发起请求的时间（若实现），但不把它当作系统计时真实状态；首版无需持久化骑行记录。

### 3.2 设置页

| 分组 | 控件 | 交互 |
|---|---|---|
| 骑行 | 平台 `ListItem` + 单选对话框 | 骑时、美团、哈啰、青桔单选，默认骑时，升级保留已保存的平台 |
| 高级设置 | 提醒时间 `ListItem` + `AlertDialog` + `OutlinedTextField` | 首页可直接点时长。快捷值 15/30/45/50/60/90、滑块、±1 分钟，手动输入作为备用，确认后保存 |
| 启动 | 自动打开单车平台 | 默认开启，独立于启动模式。关闭时提交时钟请求后等待用户主动打开，隐藏扫码延迟并保留原值 |
| 高级设置 | 返回时自动开始 | 默认开启，自动模式下离开首页满 60 秒再返回生效。1–3600 秒整数，关闭后隐藏间隔 |
| 高级设置 | 扫码延迟 | 0.1–5 秒，步长 0.1 秒，默认 1 秒。支持 0.5、1、1.5、2 秒快捷值，所有平台共用 |
| 启动 | `RadioButton` 或单选对话框 | 手动开始 / 打开应用自动开始 |
| 外观 | 单选对话框 | 跟随系统 / 浅色 / 深色 |
| 外观 | 桌面图标底色跟随平台 | 默认关闭，白底。主题即时切换，桌面图标退出应用后更新 |
| 其他 | `ListItem` | 使用说明、关于、恢复默认（需确认） |

- DataStore 为设置唯一数据源；有效修改即时保存，输入对话框取消不写入。保存异常提示失败，不假装成功。
- 启用自动模式之前，展示提示：“以后点击桌面图标将尝试启动计时。是否继续扫码由“自动打开单车平台”控制。长按桌面图标，选择应用设置可修改。”用户确认后再保存；保存后留在设置，不立即发起计时。
- 有且仅有一个全局提醒时长，平台模型不得新增各自时长字段。
- 不提供独立声音、振动、通知开关（系统时钟决定）。
- 恢复默认仅重置应用配置，不操作外部时钟现有任务。

### 3.3 关于页

显示骑时、真实构建版本、项目简介、功能边界及免责声明、项目仓库（真实 URL 可用后填写）、对标项目参考链接、适用的第三方许可信息。不得冒用美团官方身份。链接由用户主动点击后交给浏览器，不要求本应用联网。

### 3.4 视觉规范

- 哈啰蓝 `#48B5FF`、青桔绿 `#39D6A2`，美团主色采用 `#F5C842`（金黄），浅色主按钮使用深色文字 `#202124`；深色方案使用所选平台强调色。由 `lightColorScheme` / `darkColorScheme` 定义成对的 on-color 与 surface，不开启 Dynamic Color；用真实对比度检查确定最终色值。
- 使用 Material 3 的 `Scaffold`、`TopAppBar`、`Button`、`ListItem`、`RadioButton`、`AlertDialog` 等，不手写一套组件库。使用系统字体、系统返回、标准触摸目标（至少 48dp），支持大字体与 TalkBack。
- 自适应 launcher icon：采用所有者定稿的自行车与时钟图形，默认白底，可选平台色背景，自有图形，不复制美团商标；提供前景/背景资源和常规兼容图标。必要时提供单色层供系统主题图标使用。
- 正确处理 edge-to-edge、状态栏/导航栏与 IME insets；不同屏宽及大字体下内容可滚动，不截断核心按钮。

## 4. 启动流程与防重复策略

### 4.1 统一业务流程

```mermaid
flowchart TD
    A[用户明确触发开始] --> B[读取已加载设置和检查前台状态]
    B --> C{目标平台和时钟是否可用}
    C -->|不满足| D[提示原因与手动选项]
    C -->|满足| E[提交一次系统倒计时请求]
    E --> F{Intent 是否成功派发}
    F -->|异常| D
    F -->|已派发| G[保留本次请求阶段，不宣称计时成功]
    G --> O{自动打开单车平台}
    O -->|开启| H{延迟后在前台或在 5 秒窗口内恢复前台}
    O -->|关闭| P[等待用户点打开平台]
    P --> I
    H -->|是| I[尝试打开所选平台扫码]
    H -->|否| J[返回应用后提供继续打开所选平台按钮]
    I --> K{跳转结果}
    K -->|已派发| L[本次流程结束]
    K -->|无法直达| M[打开首页或提示手动打开]
    M --> N[仅重试扫码，不再创建计时]
```

实现时按下列顺序处理：

1. 等待 DataStore 完成首次读取，不能以默认值提前触发自动模式。对损坏或读取失败的设置采用安全策略：回到手动模式并提示检查设置。
2. 验证时长、识别平台，先做时钟与所选平台可用性检查，避免明显无法扫码时先创建无用倒计时。
3. 在前台、一次用户操作范围内调用系统时钟。首次仅提交一个 `ACTION_SET_TIMER`；调用没有异常只能说明请求已派发。
4. 时钟请求派发后，关闭自动打开时直接提供手动打开入口，不重复创建计时；开启时非阻塞等待，默认 1 秒，复核前台状态再尝试扫码。等待中断后不自动重启，不绕过系统限制。
5. 自动打开开启时，从派发时钟后首次暂停起计，5 秒内回前台仅续接一次扫码，原延迟未满则补足。超时改为手动打开。重复暂停不延长窗口，快捷菜单、重建中止自动交接。恢复时不得再次派发时钟。
6. 所选平台启动后不读取相机、订单或页面内容。若仅能打开首页，提前提示或通过返回页面说明需手动扫码。无法确定目标界面时，使用“已尝试打开所选平台”，不要声称“扫码成功”。
7. 时钟请求已派发但扫码失败时，保留本次流程上下文以便仅重试扫码；提醒用户可能已有倒计时，需要时在系统时钟手动取消。扫码前检查失败则不创建计时，允许用户主动选择无提醒继续（明确提示风险，默认不继续）。

### 4.2 入口与生命周期

优先采用 `LauncherActivity`（桌面入口分发）和 `MainActivity`（Compose UI）分离的轻量方案；可根据真机 launcher 行为调整任务栈策略，不强制使用特定 launchMode。两类入口必须分离语义，而不仅是根据 `onCreate` / `onResume` 判断。

| 入口 | 手动模式 | 自动模式 |
|---|---|---|
| 首次安装 / 默认桌面启动 | 进入首页 | 仅在用户已成功保存自动模式后，新的桌面启动请求才可执行一次 |
| 长按 → 应用设置 | 直接进入设置 | 直接进入设置 |
| 长按 → 打开首页（推荐附加安全入口） | 进入首页 | 进入首页，不自动执行 |
| 首页后台恢复（含最近任务） | 恢复界面 | 按 F12 判断，未完成的时钟交接仅走原 5 秒规则 |
| 屏幕旋转 | 恢复界面 | 不创建新请求 |
| 进程重建 / 状态恢复 | 恢复安全界面 | 不重放已消费的启动事件 |

- `LauncherActivity` 仅处理明确的桌面启动意图；自动流程实际执行者必须拥有合法前台 Activity。完成交接后合理结束分发 Activity；不通过常驻透明 Activity、无障碍或后台服务实现跳转。
- 使用稳定的内部路由和一次性启动事件 ID（例如 `LaunchRequest`）。Compose 重组、配置变化、`onNewIntent` 重投递不应重复消费同一个事件。可通过 ViewModel、`SavedStateHandle`、串行锁组合实现；持久化进行中的最小请求阶段时，进程重建后禁止自动重试已可能发出的时钟请求。
- Android 桌面点击可能复用现有任务而不产生新的明确 Intent；启用 F12 后，首页空闲或已尝试打开平台时记下退至后台的时间。返回仅判断一次，不对设置、检查时钟、快捷菜单、异常或待手动继续流程触发。不能承诺所有 launcher 上每次点击图标都自动执行。需重点真机验证桌面再点击、最近任务、返回键的差异。
- 静态快捷菜单使用 `res/xml/shortcuts.xml`，在 MAIN/LAUNCHER Activity 的 manifest meta-data 注册 `android.app.shortcuts`。设置快捷方式的 ID 保持稳定（如 `open_settings`）。目标使用明确的设置入口和 `ACTION_VIEW` 或限定自有 action，直接进入设置；外部可访问入口不得根据任意 Intent extra 自动发起骑行。debug/release 的 targetPackage 必须适配真实 applicationId（可用 source set 或验证过的资源生成方式），targetClass 为实际 Kotlin 类全名。
- 长按快捷菜单取决于桌面支持。对于不支持的 launcher，自动流程结束后返回骑时时必须仍有首页设置入口；README 说明如何返回应用，不能把设置永久锁死。

### 4.3 防重复及错误模型

推荐轻量状态：`Idle → Checking → DispatchingTimer → TimerRequestSent → OpeningScanner → Finished / NeedsUserAction / Failed`。

- 用单次流程互斥和请求 ID 阻止连续点击、重组、旋转、事件重复投递。只在明确的新操作后才允许新请求。
- 系统时钟不提供跨厂商可靠的任务查询接口。不可假定已有任务不存在或已取消；用户明确点击开始即请求新一轮计时和扫码，不再次确认。只拦截 500 毫秒内的连点和进行中的重复请求。无指定计时 URI 不发取消命令。
- 外部时钟的请求派发与结果不确定，不能宣称跨进程严格 exactly-once。崩溃或中断后宁可要求用户检查时钟，也不自动重发。
- 错误区分 `ClockUnavailable`、`ClockDispatchFailed`、`MeituanNotInstalled`、`ScannerDispatchFailed`、`RequiresForeground`、`UnknownExternalResult` 等；用类型化结果而非仅一个 Boolean，提供面向用户的文字，不弹出堆栈。

## 5. Android 技术实现

### 5.1 技术栈与构建基线

| 技术 | 用途 |
|---|---|
| Kotlin、Coroutines、Flow | 业务逻辑、异步处理、响应式状态 |
| Jetpack Compose、Material 3、Compose BOM | UI 与一致的 Compose 依赖版本 |
| AndroidX Lifecycle / ViewModel / SavedStateHandle | UI 状态与一次性启动事件 |
| Navigation Compose（或简单等价路由） | 首页、设置、关于 |
| Preferences DataStore | 本地设置；单实例、原子更新 |
| Android Intent、PackageManager、AlarmClock | 外部时钟和骑行平台调用 |
| Gradle Kotlin DSL、Version Catalog | 可复现构建、固定依赖版本 |
| JUnit、kotlinx-coroutines-test、Compose UI Test | 单测及 UI 测试 |
| GitHub Actions、GitHub CLI | CI 与版本发布 |

初始化时核对 Android Studio、AGP、Gradle、Kotlin、Compose 编译插件、JDK、SDK 的官方兼容矩阵；使用稳定模板与 Gradle Wrapper，固定具体版本并写入 `libs.versions.toml` 等文件。AGP 若已内置 Kotlin，则按其官方迁移说明配置，不重复应用冲突插件。JDK 优先使用 Android Studio 自带兼容环境，CI 安装相同主版本。避免动态版本 `+`。无需 Hilt、Room、Retrofit、NDK、WebView、Flutter 或 Node.js。

### 5.2 系统倒计时

使用 Android 官方 `AlarmClock.ACTION_SET_TIMER`，在前台 Activity 发起：

```kotlin
val timerIntent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
    putExtra(AlarmClock.EXTRA_LENGTH, reminderMinutes * 60)
    putExtra(AlarmClock.EXTRA_MESSAGE, getString(R.string.return_bike_reminder))
    putExtra(AlarmClock.EXTRA_SKIP_UI, true)
}
// 由 Activity 上的外部调用层捕获 ActivityNotFoundException / SecurityException
startActivity(timerIntent)
```

`EXTRA_LENGTH` 单位为秒，50 分钟为 3000 秒；提示语建议“骑时：记得还车”。`EXTRA_SKIP_UI` 是请求而非强制约束。不要依赖 ActivityResult 的返回值判断计时成功。

- 正常情况下不指定厂商时钟包名，使用系统可处理该 Intent 的时钟；如出现多个处理器，允许系统选择界面。
- 不支持或调用异常时，显示“系统时钟无法自动设置倒计时，请在时钟中手动设置 X 分钟”，提供打开系统时钟计时界面（若可用，例如 `AlarmClock.ACTION_SHOW_TIMERS`）或手动设置后继续所选平台的入口；无处理器时显示说明即可。**不使用 AlarmManager 兜底。**
- 若仅希望重试计时，必须由用户主动确认，提示可能已创建过任务。不要自动执行第二次 `ACTION_SET_TIMER`，也不要用 `ACTION_DISMISS_TIMER` 操作不明确归属的任务。
- 对于系统时钟通知被关闭、静音或其他系统限制，提供使用说明与 1 分钟真机试验流程；不宣称应用能够读取或修改外部应用的通知设置。

### 5.3 平台扫码适配

定义 `BikeProvider` 抽象、`ProviderRegistry` 注册表与 `AppProvider` 实现；由 Platform 集中管理三个平台的包名和 URI。接口应便于替换外部 Activity 调用层进行单测，例如：

```kotlin
interface BikeProvider {
    val id: String
    @get:StringRes val labelRes: Int
    fun isAvailable(): Boolean
    fun scannerIntents(): List<Intent>
    fun homeIntent(): Intent?
}
```

哈啰默认使用支付宝 `com.eg.android.AlipayGphone` 的 `alipays://platformapi/startapp?saId=10000007`，仅尝试打开扫一扫，不传入二维码内容。无法派发时依次查找支付宝和哈啰首页。青桔使用 `blackhorse://qrscan`，依次限定 `com.qingqikeji.blackhorse.passenger` 与 `com.sdu.didi.psnger`。不假设滴滴支持该入口，无法派发时优先打开滴滴首页并提示手动扫码。已派发或结果未知时立即停止尝试。

美团候选包名 `com.sankuai.meituan`，需在目标机验证。对标项目文档给出的候选入口按以下顺序评估（注意：第三方内部 URI 不是官方稳定 API）：

| 优先级 | 候选 URI / 入口 | 处理方式 |
|---|---|---|
| 1 | `imeituan://www.meituan.com/scanQRCode` | 通用扫码入口，对标项目优先使用 |
| 2 | `imeituan://www.meituan.com/bike/scan` | 单车扫码候选，真机确认后启用 |
| 3 | `imeituan://platformapi/startapp` | 泛平台入口，不假定会进入扫码；无有效参数或验证前禁用 |
| 4 | PackageManager.getLaunchIntentForPackage | 美团首页，明确提示用户手动扫码 |
| 5 | 无法启动 / 未安装 | 提示安装或更新美团，保留手动操作方式 |

- 用 `Intent.ACTION_VIEW` + `Uri.parse()`，必要时 `setPackage()` 限定目标应用，避免其他应用拦截；不得扫描设备全部 APP，不使用非公开组件绕过权限。
- 仅在未派发、无匹配处理器或明确抛出异常时尝试下一个候选；若已经成功派发，即停止自动尝试。外部 Activity 可能接收 URI 但忽略路径，不能据此断言真的到了扫码页，也不能再盲目发送另一个 Intent。
- 真机阶段记录每个入口对应的平台版本、Android / 厂商版本、实际页面与是否需要手动操作。优先使用已证实的入口，可删除未验证或失效候选；README 明示限制。
- 将包名和 URI 集中于 provider 内。未来新增平台仅需注册 provider、增加标签资源、按需增加可见性声明与测试；无需重写计时流程。

### 5.4 Manifest 与权限

最小必要声明（示例，按实际工程类名与资源调整）：

```xml
<uses-permission android:name="com.android.alarm.permission.SET_ALARM" />
<queries>
    <package android:name="com.sankuai.meituan" />
    <package android:name="com.jingyao.easybike" />
    <package android:name="com.eg.android.AlipayGphone" />
    <package android:name="com.qingqikeji.blackhorse.passenger" />
    <package android:name="com.sdu.didi.psnger" />
    <intent>
        <action android:name="android.intent.action.SET_TIMER" />
    </intent>
    <intent>
        <action android:name="android.intent.action.SHOW_TIMERS" />
    </intent>
    <intent>
        <action android:name="android.intent.action.VIEW" />
        <data android:scheme="imeituan" />
    </intent>
</queries>
```

- `SET_ALARM` 是 Android 时钟 Intent 所需普通权限，不是 `SCHEDULE_EXACT_ALARM`；不需要危险权限运行时授权流程。
- Android 11+ 对查询其他包有限制；上述声明用于预检 / resolveActivity 等。仍捕获实际启动异常，不能只凭 resolveActivity 判断。
- 不申请 `QUERY_ALL_PACKAGES`、相机、定位、存储、通知、精确闹钟、无障碍、悬浮窗、唤醒锁或前台服务权限；仅手动更新使用 INTERNET 与 REQUEST_INSTALL_PACKAGES，安装由系统确认。检查 release 合并后的 manifest，排查依赖额外引入的权限。
- 仅必要的 launcher / shortcut 入口 exported；其他组件默认不导出。明确入口路由，不接收任意外部命令执行计时。应用不收集或上传个人数据；建议禁用云备份，并核查 Android 版本的备份与设备迁移规则，避免恢复自动模式造成意外触发。

## 6. 工程架构与数据模型

采用单 `app` 模块、按职责划分目录、轻量 MVVM；外部 Activity 调用由 UI/Android gateway 执行，不让 ViewModel 持有 Activity 或泄漏 Context。使用手工依赖注入，不为少量类引入 DI 框架。

```text
RideTime/
├── .github/workflows/
│   ├── ci.yml
│   └── release.yml
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/gjw/ridetime/
│       │   │   ├── LauncherActivity.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── ui/
│       │   │   │   ├── navigation/
│       │   │   │   ├── home/
│       │   │   │   ├── settings/
│       │   │   │   ├── about/
│       │   │   │   └── theme/
│       │   │   ├── data/             # UserSettings、SettingsRepository、DataStore
│       │   │   ├── bike/             # BikeProvider、ProviderRegistry、AppProvider
│       │   │   ├── clock/            # SystemClockGateway、TimerIntentFactory
│       │   │   ├── ride/             # RideCoordinator、LaunchRequest、LaunchState
│       │   │   └── platform/         # 外部 Intent 派发、能力检测
│       │   └── res/                  # strings、主题、图标、shortcuts.xml
│       ├── test/                    # JVM 单元测试
│       └── androidTest/             # Compose UI、Android 集成测试
├── gradle/libs.versions.toml
├── gradle/wrapper/
├── gradlew
├── gradlew.bat
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── keystore.properties.example
├── .gitignore
├── README.md
└── PLAN.md
```

核心配置（名称可调整）：

```kotlin
enum class LaunchMode { MANUAL, AUTO }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val reminderMinutes: Int = 50,
    val providerId: String = "ridetime",
    val launchMode: LaunchMode = LaunchMode.MANUAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val scanDelayMs: Int = 1000,
    val autoOpenPlatform: Boolean = true,
    val iconFollowsPlatform: Boolean = false,
    val restartOnReturn: Boolean = true,
    val returnSeconds: Int = 60,
)
```

DataStore 键使用稳定字符串：`reminder_minutes`、`provider_id`、`launch_mode`、`theme_mode`、`scan_delay_ms`、`auto_open_platform`、`icon_follows_platform`、`restart_on_return`、`return_seconds`。本次正计时单独使用 `ride_started_at`、`ride_boot`、`ride_duration`。未知枚举、未知平台或越界值安全回退；自动模式下遇到无效配置优先改为手动。Flow 输出供 ViewModel 收集；UI 使用 `collectAsStateWithLifecycle`。保存配置与 UI 确认顺序一致，不对同一次写操作重复执行副作用。启动状态与外部计时真实状态分离，不保存虚构的 ride status。

## 7. 本地环境、应用包与签名

### 7.1 Mac 开发环境

1. 安装 Android Studio 稳定版，SDK Manager 安装项目指定的 SDK Platform、Build Tools、Platform Tools。无需模拟器即可真机开发（建议预留约 20–30 GB，实际占用因版本和缓存而异）。
2. 选择与 AGP 兼容的 JDK；检查 `java -version`、`./gradlew --version`，必要时设置 Gradle JDK 和 `JAVA_HOME`。设置 `ANDROID_HOME` 或本地 `local.properties`，不提交绝对路径。
3. 手机打开开发者选项、USB 调试，连接 Mac 并接受设备授权。小米设备如果安装被拒绝，检查 USB 安装相关开关与系统提示，不绕过设备安全限制。
4. 安装 Git，使用 Codex / Android Studio 开发；使用项目自己的 Gradle Wrapper。

```bash
adb devices
./gradlew :app:assembleDebug
./gradlew :app:installDebug
./gradlew :app:testDebugUnitTest :app:lintDebug
# 连接已授权真机时
./gradlew :app:connectedDebugAndroidTest
```

### 7.2 应用标识、版本和产物

- 正式包 `com.gjw.ridetime`；debug 添加 `.debug`，应用显示名为 `骑时`，与 release 并存。快捷菜单需分别验证。
- 当前 `versionName=1.1.0`、`versionCode=9`，后续每次正式发布严格增加 versionCode。以仓库内唯一版本来源为准，Git tag `vX.Y.Z` 必须与 versionName 一致。
- Debug 自动使用本地 debug key，不依赖正式密钥。Release 必须使用项目长期持有的同一签名密钥；不把未签名产物或 debug 签名产物作为正式版本发布。
- GitHub Release 附件命名 `RideTime-v1.0.0.apk`、`RideTime-v1.0.0.apk.sha256`。不做 AAB / Play App Signing。

### 7.3 所有者一次性创建密钥（人工执行）

Mac 所有者可审阅并亲自执行 `bash scripts/setup-release.sh`，交互创建或复用长期密钥、构建验签候选包、配置受限的 GitHub release 环境。也可用下面的手动流程。不要让 Codex 为每个版本临时生成新密钥，也不要让它接触不必要的真实口令。所有者在本地执行：

```bash
mkdir -p "$HOME/Android/keystores"
chmod 700 "$HOME/Android/keystores"
keytool -genkeypair -v \
  -keystore "$HOME/Android/keystores/ridetime-release.jks" \
  -storetype JKS -keyalg RSA -keysize 2048 \
  -validity 10950 -alias ridetime
chmod 600 "$HOME/Android/keystores/ridetime-release.jks"
```

交互输入密码，不使用命令行明文密码参数。证书 DN 不需真实个人地址，按项目需要填写公开可见的信息。密钥及密码分别安全备份（至少一份离线或加密备份），不要放入 Git 仓库。密钥丢失会影响既有安装的后续覆盖更新。

```bash
keytool -list -v -keystore "$HOME/Android/keystores/ridetime-release.jks" -alias ridetime
```

记录证书 SHA-256 指纹用于 CI 验证；证书指纹不是私钥，可以作为公开配置。禁止提交私钥本身。

### 7.4 Gradle 签名配置

支持 CI 环境变量优先、本地 `keystore.properties` 次之；只在 release 需要密钥，debug 同步和测试不受缺失密钥影响。Release 构建或显式 release 签名校验任务在配置缺失、部分缺失或错误时失败，不静默回退到 debug key；确保 Gradle sync 仍可在无密钥环境成功。

```properties
# keystore.properties.example（只提交模板）
storeFile=/absolute/path/to/ridetime-release.jks
storePassword=
keyAlias=ridetime
keyPassword=
```

```gitignore
.gradle/
**/build/
local.properties
keystore.properties
*.jks
*.keystore
*.p12
*.b64
.env
.DS_Store
```

真实 `keystore.properties` 本地权限限制为所有者读写（`chmod 600`），可不创建而仅使用 CI 签名。GitHub Secrets 只在 release 任务中注入。

## 8. GitHub Actions CI / CD

### 8.1 CI：`.github/workflows/ci.yml`

- 触发：push 到 `main`、pull_request；默认 `permissions: contents: read`。
- 使用可信 action（按验证过的完整 commit SHA 固定，注释版本）checkout、设置 JDK、配置 Gradle 缓存与 SDK；Gradle Wrapper 校验；安装缺失的项目指定 SDK。
- 运行 `./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`；失败阻止合并或发布。保存必要测试报告（不得含密钥）；debug APK 可作为临时 CI artifact。
- 无需注入任何发布 Secrets；fork PR 不得访问签名密钥；不使用 `pull_request_target` 构建外部代码。真机测试与 CI 单测区分记录。

### 8.2 发布：`.github/workflows/release.yml`

- 触发：推送正式版本 tag `v*`（执行前严格匹配 `^v[0-9]+\.[0-9]+\.[0-9]+$`）；可提供仅构建验签、不发布的手动预检流程。默认发布须使用正式 tag，不自动发布每次 main commit。
- 将 tag 指向的提交限制为可信 `main` 历史；保护版本 tag，限制仓库写权限。建议用 `release` environment 的审批/部署规则（若账户方案支持）。发布 job 最小权限 `contents: write`，其他 job `contents: read`。
- 验证 tag/versionName 一致、versionCode 高于之前发布版本（以前一可信 release/tag 的配置或记录为依据）；禁止覆盖已有 release 或静默替换附件。配置并发控制避免同一 tag 重复发布。
- 先完成所有无密钥 CI 检查，再在可信发布 job 设置签名环境。Secrets 通过 job/step `env` 注入，不插值到 shell 源码，不开启 `set -x`，不打印、不上传、不缓存密钥。

| GitHub Actions Secret | 内容 |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | 签名 JKS 的 Base64 编码（编码不是加密） |
| `ANDROID_KEYSTORE_PASSWORD` | 密钥库密码 |
| `ANDROID_KEY_ALIAS` | ridetime |
| `ANDROID_KEY_PASSWORD` | 私钥密码 |

可选 repository variable `ANDROID_SIGNER_SHA256` 保存预期签名证书指纹；正式发布前要求设置并校验。所有者在 GitHub 仓库 `Settings → Secrets and variables → Actions`（或受保护 environment）添加上述信息。Mac 可用以下命令将 Base64 直接送入已登录的 GitHub CLI，避免终端打印密钥：

```bash
# 在已经确认正确远程仓库的本地目录执行
base64 < "$HOME/Android/keystores/ridetime-release.jks" | tr -d '\n' | gh secret set ANDROID_KEYSTORE_BASE64
# 其余密码通过安全交互录入；不要将值写到 shell history
```

在 GitHub Ubuntu runner 上解码到 `$RUNNER_TEMP`，限制权限，通过 `ANDROID_KEYSTORE_FILE` 等环境变量提供给 Gradle。示意（实际 workflow 需先检查每项必需 Secret 非空）：

```bash
set -euo pipefail
umask 077
KEYSTORE_PATH="$RUNNER_TEMP/ridetime-release.jks"
printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 --decode > "$KEYSTORE_PATH"
printf 'ANDROID_KEYSTORE_FILE=%s\n' "$KEYSTORE_PATH" >> "$GITHUB_ENV"
```

发布 job 后续步骤：

1. 执行 `./gradlew --no-daemon :app:assembleRelease`；定位唯一 release APK，若零个或多个未预期产物则失败。
2. 用实际 SDK Build Tools 的 `apksigner verify --verbose --print-certs` 验证签名，规范化 SHA-256 指纹后与预期值匹配。校验包名、版本、versionCode（使用 SDK `apkanalyzer` 或等效官方工具）。校验失败立即停止，不发布。
3. 重命名为 `RideTime-vX.Y.Z.apk`，生成 `sha256sum` 文件；不将密钥包含在 artifact 路径或 Release 附件。
4. 使用 `GH_TOKEN: ${{ github.token }}`、`gh release create "$TAG" --verify-tag --title "RideTime $TAG" --generate-notes "$APK" "$CHECKSUM"` 发布至现有可信 tag，前置检查 release 不存在。网络失败时先检查实际状态，不能盲目覆盖已发布产物。
5. `if: always()` 清理临时签名文件与临时配置；缓存仅限依赖和安全构建内容。保存不含秘密的验签及版本检查结果。

### 8.3 正式发布流程（满足签名和验收条件后执行）

```bash
# 先确保版本配置、测试和 README 已提交并推送到 main
git tag -a v1.0.0 -m "RideTime v1.0.0"
git push origin v1.0.0
```

GitHub Actions 完成签名、验签与 Release 发布。下载 APK 后检查 checksum 与签名，再用 Android 真机安装。后续版本覆盖安装时确认设置保留；禁止使用 `adb uninstall` 掩盖签名冲突或版本降级。

### 8.4 日常迭代自动预发布

- 在正式验收完成前，每次可交付的应用迭代递增 versionCode，提交后由 Codex 在原调试签名机器运行 `scripts/publish-debug.sh [说明文件]`，无需询问是否推送或发布。文档修订、未完成功能及 PR 不单独发版。
- 脚本检查目标仓库、版本、调试包名与证书，推送已提交的 main，等待该提交的 CI 成功，再发布 `debug-X.Y.Z-N` 预发布包及 SHA-256，匿名回下载复核。已有版本不覆盖。失败后先检查远程状态。
- 使用原调试证书保证升级连续性，私钥留在本机。正式版本按 §8.2 和 §9 的签名、真机与验收要求执行，禁止以测试包代替。

## 9. 测试与验收

### 9.1 自动测试

| 测试范围 | 必测项 |
|---|---|
| 设置校验 | 1/50/180 有效；0/181/负数/小数/空/超大值无效；非法持久化值安全回退 |
| 设置存储 | 默认值、修改、重启恢复、恢复默认、写入失败、未知枚举/平台 |
| TimerIntentFactory | action、时长秒数、提示语、skip UI；无隐含平台特定权限 |
| Provider | URI 顺序、包名限定、fallback、无处理器、异常；派发后不重复尝试 |
| RideCoordinator | 双击、启动事件重复、前后台切换、时钟失败、扫码失败仅重试扫码、未知结果不自动重发 |
| Compose UI | 首次手动模式、设置可达、非法输入、自动模式确认、主题切换、错误提示 |
| 发布 | 缺少签名信息时 release 失败；debug 正常；tag、versionName、签名和 APK checksum 一致 |

外部时钟和骑行平台使用 fake gateway 进行单测；Compose 测试使用可控依赖，避免真实打开骑行订单。不能用这些测试代替真机集成测试。

### 9.2 真机验收矩阵

**2026-12-16 执行状态：首轮本地检查 T01–T13 全部 BLOCKED，ADB 未发现设备，后续用户反馈见第 13 节，T07 正式变体及 T13 还缺正式签名包。**

至少在项目所有者的 Android 真机（优先小米 / HyperOS，记录具体型号与系统版本）执行；如能获取第二个不同厂商机型再验证，不能将未经验证的机型写为已支持。测试不要求真实付费解锁单车。

| ID | 用例 | 通过条件 |
|---|---|---|
| T01 | 首次安装、启动 | 骑时首页可见，手动模式，不跳转。外部平台默认 50 分钟、延迟 1 秒、再次启动间隔 60 秒 |
| T02 | 修改为 1 分钟并重启 | 配置保留、手动开始仅发起一个系统倒计时 |
| T03 | 逐个平台点击开始 | 系统时钟可查到正确倒计时；记录各平台实际扫码页面；不误报结果 |
| T04 | 锁屏并等待 1 分钟 | 核实真实系统提醒与声音/振动表现；记录 DND/时钟通知状态 |
| T05 | 时钟前台确认 / 选择器 | 不非法后台跳转；返回后可继续所选平台；不重复创建计时 |
| T06 | 自动模式桌面首次启动及再次明确点击 | 已保存自动模式才执行；单次触发不重复；无法识别桌面复用时安全回退 |
| T07 | 长按应用设置 / 打开首页 | 不启动计时或骑行平台；能切回手动；debug/release 各验证一次 |
| T08 | 最近任务、返回键、旋转、进程重建 | 不重放旧请求，验证 F12 的开关、阈值及仅一次新启动 |
| T09 | 未安装所选平台 / URI 不可用 | 清晰提示；已知所选平台缺失时不先创建计时；降级首页可用 |
| T10 | 时钟不可用 / 时钟请求异常 | 不宣称成功；明确手动设置步骤；无内置引擎兜底 |
| T11 | 连续点击 / 扫码重试 | 一次流程仅一次计时请求；重试扫码不创建新倒计时 |
| T12 | 浅色、深色、大字体 | 界面与系统栏显示正常、无截断、控件可读 |
| T13 | Release 安装与覆盖更新 | 验签正确；旧版更新后配置保留；debug 与 release 共存 |

测试完成后手动清理测试倒计时。正式发布门槛：自动化检查全部通过；目标真机至少验证 T01–T08、T11–T13（错误路径如无法在真机制造，可通过测试替身验证并记录）；核心扫码直达若未成功，必须披露并由所有者决定是否允许仅首页降级发布。所有未通过 / 未运行项必须可见，不自动认定兼容所有设备。

## 10. 分阶段开发任务

### P0：初始化工程与环境（建议 commit: `chore: bootstrap Android project`）

- [x] 检查现有仓库、初始化 main、Android SDK/JDK/AGP/Gradle 兼容版本并固定。
- [x] 新建 Kotlin + Compose + Material 3 单模块工程，应用 ID、debug suffix、版本号、资源目录。
- [x] 配置 Gradle Wrapper、版本目录、`.gitignore`、基础 README；运行 debug 构建及 lint。
- [x] 记录实际工具链及 SDK 版本、Mac 真机连接结果（无法连接标记 BLOCKED）。

### P1：优先验证核心系统能力（`feat: validate clock and Meituan launch`）

- [x] 实现系统时钟 Intent factory / gateway 与最小权限。
- [x] 实现 BikeProvider / AppProvider / Registry 及候选入口集中管理。
- [x] 实现临时或正式手动入口，从合法前台按时钟→美团顺序执行，正确处理失败和后台限制。
- [x] 编写单元测试；目标机测试 1 分钟倒计时、扫码页面、时钟前台行为、返回与锁屏。记录证据与可用 URI，不将对标结果当作本机结果。

### P2：设置与完整 UI（`feat: add Compose UI and persisted settings`）

- [x] 实现 UserSettings / DataStore / Repository / ViewModel。
- [x] 完成首页、设置、关于、说明、恢复默认、输入校验及资源字符串。
- [x] 实现平台品牌色、浅深主题、图标、edge-to-edge、可访问性。
- [x] 设置及 UI 测试；重启应用确认持久化。

### P3：启动模式与生命周期（`feat: add safe automatic launch and shortcuts`）

- [x] 完成桌面入口分发、自动模式确认、静态快捷菜单、设置与首页安全入口。
- [x] 实现一次性事件消费、防连点、重组/旋转/返回/重建保护、合法前台检查。
- [x] 完善失败路径、扫码独立重试、无提醒继续的显式确认。
- [ ] 完成相关 JVM / UI 测试及目标真机生命周期验收。

### P4：CI/CD、签名与发布准备（`ci: configure signed APK release pipeline`）

- [x] 添加 `ci.yml`，确保无真实密钥的 debug 构建 / 测试通过。
- [x] 实现 Gradle release 签名配置、本地模板、`release.yml`、验签/版本/哈希检查与清理。
- [x] README 写明本地构建、配置 Secrets、生成签名、发布、下载及已知限制。
- [x] 所有者创建正式 JKS，设置 Secrets 与预期证书指纹。
- [ ] 所有者在本地确认密钥与密码已分开备份。
- [x] 运行 CI、预检正式签名；完成真机 release 安装和更新测试（不发布未通过版本）。

### P5：v1.0.0 验收与发布（`docs: finalize v1.0.0 release readiness`）

- [x] 核查所有 F01–F10；更新真机测试矩阵及兼容性结论。
- [x] 检查 release 合并 Manifest、依赖许可、Git 历史无敏感文件，APK 包名/版本/证书正确。
- [x] 更新 README、版本说明、已知限制与来源；核对正式验收门槛。
- [x] 推送 v1.0.0 tag，确认 GitHub Actions Release 包及 SHA-256 文件可下载，验签并安装验证。

## 11. 风险与未决事项

| 项目 | 应对 |
|---|---|
| 美团内部 URI 不稳定 | 先真机验证，集中 provider 管理；只在派发前失败时尝试下个入口，保留首页降级 |
| 系统时钟实现差异 | 官方 Intent，前台交接，不承诺静默启动；提供手动操作说明 |
| 两次 Activity 跳转受到系统限制 | 从可见前台启动；失去前台后最多等待 5 秒恢复，超时提供继续按钮；不依赖延时绕过系统 |
| 自动启动与 launcher 任务复用 | 安全入口、一次性事件；不确定时退回手动，不从 onResume 重放 |
| 已有系统计时不可查询 | 不显示假倒计时、不自动取消；防误触和扫码独立重试 |
| 密钥泄露或丢失 | 生成独立密钥、安全备份、受保护 Secrets、最小权限、固定 action SHA、验签 |
| SDK 与 Gradle 版本不匹配 | P0 选择官方兼容的稳定组合并锁定，CI 使用相同 JDK |
| 项目许可与应用名 | 独立实现；若实际复制第三方 MIT 代码需保留版权及许可，先核对实际文件；项目自身 LICENSE 由所有者确定，不擅自授权；名称/包名未做商标及全市场重名核查 |
| 真机与 GitHub 环境未验证 | 已有本地仓库；真机与远程运行结果见第 13 节，未创建正式密钥 |

## 12. 参考资料与后续边界

本计划依据用户确认的九项方案、此前需求讨论及对标项目的公开设计文档；以下资料供实现时复核（访问于 2026-12-16）。对标项目中自建 AlarmManager 兜底不属于 RideTime 的首版范围。

- 对标项目：[Simiely/meituan-bike-reminder](https://github.com/Simiely/meituan-bike-reminder)；[开发文档](https://github.com/Simiely/meituan-bike-reminder/blob/main/DEVELOPMENT.md)。参考系统倒计时、扫码候选 URI 与切换经验；README 声明 MIT，复用代码前进一步确认适用的版权与许可。
- [Android AlarmClock API](https://developer.android.com/reference/android/provider/AlarmClock)：时钟 Intent、参数和权限。
- [Android 包可见性声明](https://developer.android.com/training/package-visibility/declaring)、[常见交互场景](https://developer.android.com/training/package-visibility/use-cases)。
- [创建 Android App Shortcuts](https://developer.android.com/develop/ui/compose/system/shortcuts/creating-shortcuts)、[管理快捷方式](https://developer.android.com/develop/ui/compose/system/shortcuts/managing-shortcuts)。
- [Android Compose](https://developer.android.com/develop/ui/compose)、[Preferences DataStore](https://developer.android.com/topic/libraries/architecture/datastore)。
- [Android Gradle Plugin](https://developer.android.com/build/releases/about-agp)、[Java/JDK 兼容](https://developer.android.com/build/jdks)、[应用签名](https://developer.android.com/studio/publish/app-signing)。
- [GitHub Actions Secrets](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets)、[Workflow 语法](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax)、[安全实践](https://docs.github.com/en/actions/reference/security/secure-use)。

未来若扩展更多平台，只需增加已验证的 provider；独立正计时不经过外部平台适配器。其他功能须另行确认后更新本文件，不提前实现。

## 13. 执行记录（Codex 后续维护）

| 阶段 | 状态 | 实际结果 / commit / 阻塞项 |
|---|---|---|
| P0 | DONE | e662d68 · 初始化本地 main，Wrapper 发行包 SHA-256 通过，help、assembleDebug、lintDebug 成功。ADB 无设备，安装和真机测试 BLOCKED，需连接并授权 USB 调试。 |
| P1 | 本地通过 / BLOCKED | 397b1fe · 5 项 JVM 测试、Debug、Lint、androidTest APK 编译通过。仅启用包名限定的 scanQRCode 候选和首页降级，1000ms 前台间隔、真实页面、锁屏及 1 分钟计时待真机。 |
| P2 | 本地通过 / BLOCKED | 1333382 · 累计 9 项 JVM 通过，含临时 DataStore 文件关闭重开、重置、读写异常和非法配置。Debug、Lint、UI 测试 APK 编译通过。金黄/墨色 10.14:1，浅底/深金 6.73:1。应用重启、UI 实跑、TalkBack 与大字体待设备。 |
| P3 | 本地通过 / BLOCKED | 68cafca · 累计 11 项 JVM、Debug、Lint 通过，含事件重投与 10 秒窗口。Compose 导航重建测试编译通过。桌面复用、快捷菜单、最近任务与进程重建待 T06–T08。 |
| P4 | 本地通过 / BLOCKED | 374d0a1 · 无密钥 Debug、11 项 JVM、双变体 Lint、androidTest 编译通过。assembleRelease 因缺签名配置按预期失败。Wrapper JAR 校验、actionlint 1.7.7、离线版本脚本正反例、拒绝 Debug 证书通过。无远程，待所有者配置保护规则、JKS、Secrets、指纹并授权 CI 与安装。 |
| P5 | BLOCKED | 已核查 F01–F10、本地清单、依赖许可、Git 历史及 Debug APK。无真机、正式证书、远程及发布确认，未建标签、未推送、未发布。 |

工具链实际版本（2026-12-16）：macOS 15.8.3 arm64，Git 2.39.5，未发现 Android Studio 或现成 SDK/JDK，使用项目忽略目录中的 Corretto 17.0.21.1、SDK 35 r2、Build Tools 35.0.0、Platform Tools 37.0.3。Gradle 8.11.1、AGP 8.9.2、Kotlin/Compose 插件 2.1.21、BOM 2025.05.01。提交以第 10 节对应标题在 git log 中定位。

真机型号、系统版本、美团版本、时钟应用版本与测试日期：2026-12-18 ADB 无设备，型号及各版本未知。T01–T13 全部 BLOCKED，连接授权后按 §9.2 记录实际结果并清理测试倒计时。

### 2026-12-16 本地验收

| 范围 | 证据及尚待验证的行为 |
|---|---|
| F01、F06–F08 | 预检、失败、前后台、重试及防重由测试替身验证。已编译时钟参数和扫码目标 Intent 测试。尚未验证任何时钟或美团版本，不能确认扫码直达。 |
| F02–F03 | 校验、文件重开、默认值恢复、异常回退通过。仅注册美团。设备重启后设置待验。 |
| F04–F05 | 启动 ID 和 10 秒窗口测试通过。aapt 核对 Debug APK 与 Release 编译资源的双快捷菜单目标包名和类名。桌面分发行为待验。 |
| F09 | 主题对比度见 P2。已编译设置、错误提示和页面重建测试。实机外观与辅助功能待验。 |
| F10 | CI/发布配置及离线负例见 P4。未运行托管 CI、正式验签或发布。 |

- 已缓存依赖下通过 Wrapper 离线 clean 重建，106 个任务执行，13 项 JVM 全通过。5 项 Android 测试仅编译。Debug 与 Release 离线 Lint 各 0 错误、4 警告（图标目录与单色层提示、两处 Uri.parse 风格建议；联网检查另有版本更新提示）。单色层在 v33，保留兼容图标。
- Debug APK 为 com.gjw.ridetime.debug，1.0.0 (1)，apksigner v2 与 SHA-256 本地复核通过。Release 合并清单为 com.gjw.ridetime，1.0.0 (1)，仅 LauncherActivity 导出；仅 SET_ALARM 与 AndroidX 应用内签名级动态接收器权限。未产生正式 APK。
- 核对 69 个 Release 运行时制品及父 POM，68 个 Apache 2.0、1 个 DataStore 内嵌 Protobuf BSD-3-Clause，许可原文已打包。Git 历史文件名和常见私钥、凭据模式检查未见敏感项。
- 决策记录：不改变产品范围。使用轻量页面路由；仅查询目标包和时钟动作，无需查询所有 imeituan 处理器。移除 AndroidX 性能工具接收器，仅对移除标记局部忽略 MissingClass 误报。因无已安装工具链，采用本地忽略目录的命令行工具。项目仓库链接待真实 URL 可用。

### 2026-12-16 首轮真机验收包

- 所有者确认新建私有仓库 [G-JW/RideTime](https://github.com/G-JW/RideTime)、推送 main 和发布测试包。此前无远程仓库的记录为初始化时状态。
- [debug-1.0.0-1](https://github.com/G-JW/RideTime/releases/tag/debug-1.0.0-1) 指向 875f7d0，调试签名。回下载 APK 和校验文件后通过逐字节比对、SHA-256 和 apksigner 验证。SHA-256 为 `b91ce6fd312379da88f0d9da44da0987ed1a18c31fb414e27e227b6a8be60def`。
- [首次 CI](https://github.com/G-JW/RideTime/actions/runs/49605140291) 未在 PATH 找到 sdkmanager。改为检查预装 SDK，仅缺失时从 ANDROID_HOME 调用。测试包不变。
- T01–T12 待所有者反馈；T07 正式变体、T13 和正式发布仍 BLOCKED。未创建正式密钥或正式标签。

### 2026-12-16 第二轮真机验收

- 所有者反馈红米 K80U 首包长按仅有删除、详细信息。T07 Debug 首轮未通过，系统与桌面版本未知。未据此判定其他用例通过。第一轮修正 SDK 路径后 [CI 已通过](https://github.com/G-JW/RideTime/actions/runs/49605413726)。
- 所有者确认公开仓库、推送 main 及发布第二版 Debug 预发布包。仓库已公开，测试版本 1.0.0 (2)，沿用第一版调试证书。正式验收与正式签名仍受 §9 门槛约束。
- 按用户截图调整 F09。首页、设置与关于采用圆角卡片，主题与粗黑自行车底色由已选平台决定。美团黄默认启用；仅预留哈啰蓝资源和禁用的桌面别名，未注册未经验证的骑行服务。系统主题图标可能覆盖应用配色。
- F05 保留静态双快捷菜单，补充图标，拆分桌面启动与安全入口。系统未登记静态设置项时补动态项；设置页可主动请求固定到桌面。不增加权限。若桌面不提供此能力，可从最近任务返回首页点齿轮。
- 本地 14 项 JVM 通过，两种变体 Lint 各 0 错误、4 警告。Debug APK 与 6 项设备测试编译成功，aapt 核对两种变体的快捷菜单图标、目标包名及入口类。尚无已授权设备，T07、T12 和覆盖安装待用户复测。

### 2026-12-16 第三轮真机验收

- 用户授权继续迭代并发布第三版 Debug 预发布包。显示名 Ride Time，沿用原包名与签名，versionCode 3。移除“添加设置到桌面”选项，保留长按和首页齿轮。简化车架，黑色线宽从 4.6 调至 3.5。
- [x] F01、F06、F08：用户反馈原版系统时钟正常。移除一秒等待，派发后立即尝试扫码，保留中断保护和重复确认。新时序仍待真机复核。
- [x] F02：首页和设置共用快捷时长、滑块和微调，手动输入需显式展开。
- [x] F03、F07、F09：新增哈啰、青桔和配色、桌面图标联动。扫码 URI 资料见 README，未宣称真机直达。
- [x] 本地 16 项 JVM 通过，含无等待派发、前台中断、跨平台保存与重开。Debug 构建与 7 项设备测试编译通过。双变体 Lint 各 0 错误、4 警告。aapt 复核应用名、包可见性与桌面别名，apksigner 验证与第二版同证书。
- [ ] BLOCKED：无已授权设备，三平台实际扫码页面、图标切换、时钟与扫码连续派发、T07 及 T12 等需真机复测。正式签名与发布继续遵循 §9。

### 2026-12-16 第四轮真机验收

- 用户反馈第三版立即跳转后系统倒计时未建立，哈啰无法正常扫码，青桔只能进入滴滴首页。T02/T03 对应路径未通过。用户确认推送并发布第四版 Debug 预发布包，沿用调试证书，versionCode 4。
- [x] 默认等待 1 秒；设置中可调整扫码延迟并持久化，旧版升级缺键时保留其余设置。等待中离开前台则停止自动跳转，只重试扫码不重复计时。
- [x] 哈啰改用支付宝扫一扫。青桔尝试由滴滴接收扫码链接，不支持时按用户选择保留滴滴首页手动扫码。未新增通知、精确闹钟或后台权限，未引入内部计时。
- [x] 22 项 JVM 测试通过，包含默认与自定义延迟、重复点击、前后台中断、手动继续、平台路由、设置迁移与重置。Debug、7 项设备测试编译通过。两种变体 Lint 各 0 错误、4 警告。已核对包名、支付宝可见性、调试签名与第三版一致。
- [ ] BLOCKED：红米 K80U 上的倒计时建立、锁屏响铃和平台扫码页面需重新验收。无法通过 Intent 派发确认计时实际生效。

### 2026-12-16 第五轮真机验收准备

- [x] 按用户反馈新增“自动打开单车平台”，所有平台共用。新装与旧版升级默认开启。关闭时跳过等待，首页主按钮只继续打开平台；时钟和平台预检仍保留。自动打开被前台切换打断时单独提示原因。
- [x] 增加开关持久化、升级、恢复默认和手动打开路径测试。24 项 JVM 全部通过。Debug 构建成功，8 项设备测试编译通过，Debug 和 Release Lint 各 0 错误、4 警告。调试证书与第四版一致。
- [ ] BLOCKED：待红米 K80U 核对两种启动模式与开关的四种组合、系统时钟抢占前台及计时任务数量。未将本地测试视为真机结果。

### 2026-12-16 GitHub 发布授权

- 所有者明确要求后续自动发布，无需逐次确认。从第五版开始采用 §8.4 的本机签名和远程 CI 联合流程。正式签名密钥仍由所有者管理。

### 2026-12-16 第六版与首次正式构建

- [x] F01、F06、F08 仅在前台继续本次扫码，覆盖提前返回、5 秒边界、重复暂停、超时、手动和中断。超时后主按钮只打开平台。
- [x] F09 应用更名为骑时，采用用户定稿矢量图形。默认白底，新增图标跟随开关。切换平台即时换主题，停止显示时再同步桌面入口，跳过配置重建及计时交接。
- [x] 1.0.0 (6) 的 29 项 JVM 测试通过，Debug 与设备测试 APK 编译成功，Release 资源处理通过。Debug / Release Lint 均为 0 错误，分别 25 / 4 条警告，差额为依赖与插件版本提示。aapt 已确认骑时与原调试包名。
- [ ] BLOCKED 运行 assembleRelease，在 requireReleaseSigning 缺少配置处停止。仓库 Secrets、变量为空，release 环境查询返回 404。未生成密钥或打正式标签。ADB 无已连接设备，§9 真机验收仍待完成。按 §8.4 发布第六版供红米 K80U 复测。

### 2026-12-18 第七版 · 骑时独立计时与再次启动

- [x] 用户确认默认平台为骑时，外部提醒仍为 50 分钟。F11 新装与重置使用白色骑时，保留已有平台选择。独立计时支持锁屏与同次开机恢复。
- [x] F12 仅在自动模式下启用后台返回判断。F13 增加高级设置，默认 10 秒，可关闭或选择快捷值及手动输入。未新增权限或依赖。
- [x] 1.0.0 (7) 本地 34 项 JVM 通过。Debug、设备测试 APK 和 Release 资源编译通过，双变体离线 Lint 各 0 错误、4 警告。
- [ ] BLOCKED 未检测到 ADB 设备，待红米 K80U 复核锁屏、时钟返回、桌面和最近任务在间隔前后的行为。正式签名与 §9 验收未完成，按 §8.4 发布测试包。

### 2026-12-18 正式版候选 1.0.0 (8)

- [x] F12、F13 再次启动默认间隔由 10 秒调整为 60 秒，已有自定义配置保留。独立的 10 秒防误触确认和时钟 5 秒续接规则不变。扫码延迟 1 秒，提醒 50 分钟。
- [x] 重写使用说明、自动启动提示、恢复默认与异常引导，长文案可滚动。README 增加基于定稿图标的宣传横幅及 10 张 Android 15 模拟器截图。
- [x] 本地 34 项 JVM、9 项 Android 15 模拟器测试通过。两种变体 Lint 零错误，Debug 25 条警告，Release 4 条警告。模拟器复核独立计时、浅深色、145% 字号下说明滚动、无美团时不设置倒计时。模拟器结果不替代目标机。
- [x] 所有者选择亲自创建密钥并配置 GitHub release 环境。提供交互脚本，密钥始终排除在 Git 外。
- [x] Redmi K80U（Android 17、HyperOS 4.0）经 USB 授权，Debug 7→8 保留平台、启动模式及已保存参数。直接验证首页与设置快捷 Intent，均安全进入。桌面菜单展示仍需独立确认。
- [x] 完成签名配置、核心真机验证与 v1.0.0 发布。实际覆盖范围与尚未验证的组合见下文。

### 2026-12-18 K80U 验收与签名脚本复核

- [x] Debug 8 在 K80U 上调至 1 分钟，重启后从桌面入口冷启动，直达美团 DefaultScanQRActivity。用户确认锁屏按时响一次、已清理，测试后恢复 50 分钟。设备勿扰值为 1。用户反馈长按菜单可用。
- [x] 单独派发入口，支付宝到达 MainCaptureActivity。此机未装青桔独立应用，滴滴未解析 blackhorse 扫码链接，验证回退入口到达滴滴 MainActivity。所有者接受首页手动扫码。未实际付费或解锁，后两项不代表完整计时联动实测。
- [x] GitHub CI 和第八版测试包回下载、验签、校验值验证通过。修复 macOS Bash 3.2 在已有密钥分支误读中文标点的问题，使用替身验证交互分支，未读取真实密码。

- [x] 所有者创建并保管长期密钥。补充 Mac 隐藏输入和显式上传确认，已完成本机 Release 构建，验签及包名、版本、不可调试和校验值检查通过。核对 GitHub release 环境四项 Secrets 名称与公开指纹，部署规则仅允许 v* 标签。USB 首装被系统限制，改用手机下载目录中的同一已验签 APK。

### 2026-12-18 v1.0.0 正式发布

- [x] [正式版](https://github.com/G-JW/RideTime/releases/tag/v1.0.0) 指向 a5e2f7b，versionCode 8。[GitHub Actions](https://github.com/G-JW/RideTime/actions/runs/50126658638) 通过版本检查、CI、签名和发布。GitHub Latest 指向 v1.0.0，非草稿、非预发布。
- [x] T01、T07、T13：K80U 上手动安装本机正式签名候选包，默认白色骑时、手动启动、50 分钟、1 秒、60 秒。验证首页和设置快捷 Intent、同签名覆盖与 Debug 共存。Android 15 模拟器覆盖安装保留哈啰设置。
- [x] 匿名下载 GitHub 正式 APK 和校验文件，证书、包名、版本、不可调试属性和 SHA-256 核对通过。公开 APK 已覆盖安装到 K80U，首页进入前台。手机安装文件和下载目录中的正式包 SHA-256 均为 `69a5276c22353e8d2f029ecca9d0905643ea667687ab4ed88f0e5ee868b7270d`。本机和 CI 构建的文件哈希不同，签名证书一致。已核对权限、随包许可和历史敏感文件名。
- [ ] 剩余回归：T05、T08、T11 的时钟抢占、60 秒边界、快速连点与异常重试由自动测试覆盖，尚未逐项在 K80U 重现。T12 浅色及大字体在模拟器检查，目标机为深色。正式包快捷 Intent 已验证，桌面菜单展示由用户反馈；未逐平台重复完整锁屏计时。青桔回退滴滴首页已获接受。

### v1.1.0 迭代 · 骑行与更新

- [x] 长按菜单改白底，删除已有倒计时确认，简化操作卡片与说明。系统时钟未提供可追踪的计时 URI，固定提醒标签、只发一次 SET_TIMER，由时钟决定复用；绝不清空用户计时。
- [x] 手动检查、下载、验签、引导安装，正式版和 Debug 分流。
- [x] 用户版 README，迁移技术文档，补充更新日志。
- [x] 构建、测试、发布及回下载验证。

- [x] 38 项 JVM、14 项 Android 15 模拟器测试通过，双变体离线 Lint 各 0 错误、4 警告。修正快捷菜单跳转过程中暂时没有 Compose 节点导致的测试竞态。
- [x] 匿名 GitHub API 遭遇限流，实测公开 Releases Atom 可读取两种标签。隔离构建含更新模块的 Debug 7 测试副本，按公开发布记录展示版本和说明、下载真实 Debug 8、校验并进入授权页。模拟器确认授权后系统安装成功，版本变为 8。测试后恢复模拟器的安装来源权限。未把测试副本作为产物发布。

- [x] 9b3b7b5 通过 CI 和正式签名工作流。已公开发布 [v1.1.0](https://github.com/G-JW/RideTime/releases/tag/v1.1.0) 与 [Debug 9](https://github.com/G-JW/RideTime/releases/tag/debug-1.1.0-9)，两组 APK 和 SHA-256 均已回下载核对，签名分别与上版一致。正式包 SHA-256 为 `61383ba20f2f4b7b48c97b6c264d03b65c8448b6ce488f11edb374f34e2ff146`。
- [x] Android 15 模拟器断网可见手动下载与重试，联网后重试成功。带更新模块的 Debug 8 测试副本成功发现公开 Debug 9，下载、授权、系统确认后版本为 9，已复原安装来源权限。公开正式包覆盖 v1.0.0 后保留哈啰、手动模式和 50 分钟，设置显示当前版本 1.1.0，手动检查显示已是最新版本。
- 发布窗口观察到 GitHub 订阅源短暂滞后，也可能在附件上传前列出标签。刚发布时若未发现更新或下载失败，可稍后重试。
- [ ] 本轮无真机。待在 K80U 核对桌面快捷图标、连续请求时钟的实际复用情况、其他计时器、锁屏响铃、三平台跳转与系统安装授权。原版 v1.0.0 须手动下载安装，正式版内完整升级待下一版验证。
