# NNU Helper 交接手册（HANDOFF）

> 面向接手的开发者或 AI 智能体：读完这份文档就能直接编译、定位代码、验证和继续开发。
> 待办事项见 [TASKS.md](TASKS.md)。

## 1. 项目概览

- **NNU Helper**（仓库名 `Nh`）——面向南京师范大学的 Android 校园助手，把课表、校园卡、宿舍电费与生活用水码收进一个 App。
- 包名 `io.github.xinya28.nnuhelper`；`versionName 1.0` / `versionCode 1`；`minSdk 26`、`targetSdk 37`、`compileSdk 37.2`。
- 图标为元素周期表 113 号元素 **Nh（Nihonium）** 方块（矢量，底色 `#FF16539C`）：`res/drawable/ic_launcher_foreground.xml`、`ic_launcher_monochrome.xml`、`ic_oobe_logo.xml`。
- 单 Activity + Jetpack Compose，界面代码在 `app/src/main/kotlin/.../nnuhelper/`。
- 当前状态：功能已实现、可编译安装，虚拟屏逐页验证通过；仍为 debug 签名包，无 R8 / Baseline Profile（见 TASKS）。

## 2. 技术栈

| 组件 | 版本 | 说明 |
|---|---|---|
| Kotlin / Compose 编译器插件 | 2.5.0 | AGP 9 内置 Kotlin，无需 `kotlin-android` 插件 |
| AGP | 9.5.3 | 只用 `com.android.application` + `org.jetbrains.kotlin.plugin.compose` |
| Gradle | 9.9.4（wrapper） | 本机 `distributionUrl` 指向本地 zip（见 §3） |
| Compose Multiplatform | 1.13.0 | 由 Miuix 传递引入 |
| Miuix | 0.9.5-rc06 | `ui / preference / icons-symbol / blur / squircle / nav / glass / material` 8 个模块 |
| activity-compose | 1.13.1 | |
| JDK | 21 | `jvmTarget = 21` |

依赖坐标见 `app/build.gradle.kts`。新增依赖需要联网拉取（`--offline` 会失败）。

## 3. 构建与安装

```sh
cd nnuhelper
. ./toolchain.env          # 本机才有：JAVA_HOME / ANDROID_HOME / GRADLE_USER_HOME
./gradlew --no-daemon :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`。安装到设备：

```sh
cp app/build/outputs/apk/debug/app-debug.apk /data/local/tmp/nnuhelper-debug.apk
pm install -r /data/local/tmp/nnuhelper-debug.apk
am force-stop io.github.xinya28.nnuhelper
```

注意事项：

- `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 在当前开发机指向 `file:/opt/downloads/gradle-9.9.4-bin.zip`。**换机器**时改成 `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`，或直接用已装的 Gradle 9.9.4 执行 `gradle :app:assembleDebug`。
- aarch64 Linux 上 `build-tools/*/aapt2` 是 x86-64 ELF（`Exec format error`），但 AGP 会自动从 Maven 拉取 `linux_arm64` 版 aapt2 到 Gradle 缓存，无需手工替换。
- `miuix-blur` 声明 minSdk 33，Manifest 已用 `<uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur"/>` 放行。
- **密钥注入**：`app/build.gradle.kts` 从仓库根目录 `secrets.properties`（或同名环境变量）读取 `NNU_SIGN_SECRET`、`NNU_UWC_DES_KEY`、`NNU_UWC_MERCHANT_KEY`，生成 `BuildConfig` 字段；`ApiPresets.kt` 与 `UwcClient.kt` 只引用 `BuildConfig`。`secrets.properties` 已被 `.gitignore` 排除，**不要提交**。缺少时对应预设值为空，电费 / 用水码不可用。
- `local.properties`（`sdk.dir`）、`toolchain.env`、`*NOTES.md` 均被 `.gitignore` 排除，不入库。
- 首次构建约 3 分钟（依赖下载 + 编译），增量构建约 20–30 秒；建议加 `--no-daemon`。

## 4. 代码地图

```
io/github/xinya28/nnuhelper/
├─ MainActivity.kt          单 Activity，创建 AppState / 各 Controller，绑定生命周期
├─ AppState.kt              全局轻量状态（onboarded、appearance、uiStyle、学号/昵称…）持久化到
│                           campus_helper_prefs
├─ CampusHelperApp.kt       根组合：启动动画 SplashScreen + 未引导完成 → OobeScreen，否则 HomeScreen
├─ electric/                ElectricRepository / ElectricStore：电费查询、多宿舍存储
├─ feature/
│  ├─ auth/                 UnifiedAuth、AuthWebViewDialog（CAS 统一认证 WebView）、LoopbackCallbackServer
│  ├─ schedule/             ScheduleApi / ScheduleController / ScheduleModels：课表拉取、周次、缓存
│  ├─ card/                 CardController / CardStore / EasytongClient：校园卡余额、交易、etToken
│  ├─ water/                WaterCodeClient / WaterCodeController / WaterCodeStore / UwcClient(3DES)
│  └─ config/               ApiConfigStore（接口配置）、ApiPresets（南师大默认端点）
├─ net/                     DirectNetwork（直连校园网）、ElectricApi、NnuApiSigner（时间戳签名）
├─ security/                SecurePrefs（Keystore AES/GCM 加密 SharedPreferences）、WebSessionCleaner
├─ widget/                  ElectricWidgetProvider：电费桌面小组件
└─ ui/
   ├─ SplashScreen.kt       启动动画：Nh 方块字标 → NNU Helper 字标展开
   ├─ HomeScreen.kt         NavDisplay 路由 + HomeTabs（4 个主 Tab Pager）+ 顶栏 / 底栏
   ├─ AppTheme.kt / theme/  CampusHelperTheme、UiStyle(Miuix)、UiStyleTokens、
   │                        StyledCard、BlurMode、MotionTokens、StyleBackdrop、StyledBars
   ├─ components/           MilletBars（顶栏）、MilletBottomBar（底栏/导航栏）、MilletWidgets、MiuixSettings、
   │                        HomeCards、StyledControls（Miuix 控件薄封装）、Ticker、SecureScreen、Motion、TopAppBarScroll
   ├─ oobe/OobeScreen.kt    引导页（账号 → 权限 → 完成）
   ├─ screens/              Dashboard / Schedule / CampusCard / Electricity / WaterCode / Settings /
   │                        Account / NotificationSettings / PrivacyPermissions / OtherSettings /
   │                        About（含开源许可、开源地址、隐私说明子页）/ Appearance / ApiSettings
   └─ icons/AppSymbol.kt    应用内矢量图标
```

## 5. 架构要点

- **状态**：`AppState` 管全局配置；各功能用 Controller（`ScheduleController`、`CardController`、`WaterCodeController` 等）+ Store（SharedPreferences 封装），在 `MainActivity` 创建并随生命周期 `start()/stop()`。
- **敏感存储**：`SecurePrefs` 用 Android Keystore AES/GCM（别名 `nnuhelper_secure_prefs_key`）透明加密字符串（密文前缀 `enc1:`），带 SecretKey 缓存与 64 条明文 LRU。
- **主界面**：`HomeScreen` 用 `NavDisplay` 管理二级页，`HomeTabs` 内是 `HorizontalPager` 4 个主 Tab（主页 / 课表 / 校园卡 / 电费），`beyondViewportPageCount = 4` 全预组合。
- **设置结构**：顶页只保留六个入口：账号信息、个性化、通知、隐私与权限、其他、关于；各自进入独立二级页。账号信息页（`AccountScreen`）是独立页面，**不得复用 OOBE**。关于页直接照搬 XMillet AboutScreenMiuix（动态背景 + Logo Blend + 折叠头部 + 入门错峰动画 + 子页滑动转场 + 系统与环境 / 内容与许可 / 子页）。
- **OOBE**：首次启动不播放 Splash（直接进入 OOBE 欢迎页动画）；已 onboarded 的冷启动才播放 `SplashScreen`。引导步骤为 外观（仅明暗模式，**不提供界面样式选择**）→ 隐私（5 秒阅读倒计时后可勾选/继续）→ 通知 → 统一认证（5 秒倒计时后「登录」/「跳过，暂不登录」，登录在 OOBE 内嵌 WebView 完成）→ 设置完成（「开始体验」）；每步有「上一步」「下一步」，步骤切换为方向感知的滑动淡入淡出。
- **主题设置（个性化）**：仿 KernelSU（顶部浅色/深色预览卡、跟随系统 / 启用 Monet 开关），无常驻长说明；右上角 `?` 打开说明卡，各功能行尾小问号为行内展开说明。
- **电费选宿舍**：`ElectricityScreen` 的 `PickerScreen` 使用 Miuix `OverlayDropdownPreference` 逐级下拉：校区 → 园区（电费项目）→ 片区 → 楼栋 → 楼层 → 房间；选项用 `Collator(Locale.CHINA)` 按拼音排序，选定最终房间后点「添加并查询电量」保存。
- **启动动画**：`SplashScreen` 在 `CampusHelperApp` 顶层覆盖显示，`Nh` 方块字标展开为 `NNU Helper` 字标（时间线 1700ms，随后 280ms 淡出）。
- **网络**：南师大接口多数只对校园网开放且部分要求明文 HTTP。`DirectNetwork` 绑定非默认网络直连，`NnuApiSigner` 生成时间戳签名；`network_security_config.xml` 只为校园域名与 `202.119.107.126` 放行明文。
- **统一认证**：只通过 `AuthWebViewDialog` 内 WebView 走 CAS，不保存统一认证密码；退出登录时 `WebSessionCleaner.clearAll()` 清 WebView 数据。
- **校园卡**：登录走统一认证 SSO（`http://202.119.107.126/easytong_app/h5/h5FunctionList/SSO2H5`），etToken 从一卡通 H5 会话取。
- **小组件**：`ElectricWidgetProvider`（RemoteViews），只能由系统 `APPWIDGET_UPDATE` 与内部 `updateAll()` 触发（已移除外部广播入口）。
- **首页**：`DashboardScreen` 照搬 millet HomeScreenMiuix / KernelSU HomeMiuix：StatusHeroCard（状态大卡）→ 两张并排 DataSummaryCard（今日课程 / 校园卡余额）→ Card + ArrowPreference（宿舍电费 / 用水码）→ Card + BasicComponent（统一认证状态 / 接口配置 / 今日课程 / 版本）。支持 Miuix `PullToRefresh` 下拉刷新与前台自动刷新（首次进入、回到前台、每 60 秒检查）：`CardController` / `ScheduleController` 为进程级单例（`shared()`），首页与对应 Tab 实时同步；电费经 `ElectricRepository.refreshIfStale`，用水码由 `WaterCodeController` 循环查询。

## 6. Miuix UI 规范（必须遵守）

**全部 UI 统一使用 compose-miuix-ui（Miuix）**：`UiStyle` 仅有 `Miuix` 一项，旧持久化值（`material`/`hyperos3`/`hyperos4`/`liquid_glass`）一律回落为 `Miuix`；`org.jetbrains.compose.material3` 依赖已移除。

- 主题由 `CampusHelperTheme`（`ui/AppTheme.kt`）驱动，根节点是 `MiuixTheme { ... }`；颜色取 `MiuixTheme.colorScheme`，文字取 `MiuixTheme.textStyles`。
- 写界面时**一律使用 Miuix 组件及其薄封装**（禁止 Material 3 控件 / 手写基础控件）：
  - 控件：`StyleButton`、`StyleTextButton`、`StyleIconButton`、`StyleTextField`、`StyleSwitch*` / `StyleRadioButton*` / `StyleCheckbox*` / `StyleArrowPreference`、`StyleHorizontalDivider` 等（`ui/components/StyledControls.kt`）。
  - 卡片：`StyledCard`（`ui/theme/StyledCard.kt`）。
  - 栏：`MilletTopAppBar` / `MilletBarIconButton` / `MilletBottomBar` / `MiuixGlassNavigationRail`（内部按样式分派）。
- 顶栏结构（`HomeScreen.kt`）：每个主 Tab 有独立 `MiuixScrollBehavior` 和独立 `MiuixTabTopBarSlot`（`graphicsLayer.translationX` 跟随 Pager），放在 `layerBackdrop` 录制范围**之外**。
- Miuix 无对应组件时（如 OOBE 圆形玻璃箭头按钮、主题预览插图卡、课表网格课程卡片、Miuix OverlayDialog 真机不显示的页内确认遮罩）才允许 Foundation 原语最小封装，并在注释写明 “miuix 无对应组件” 与原因。

## 7. 踩过的坑（重要）

1. **RenderThread 递归栈溢出崩溃**：不要把 Miuix 模糊顶栏（`BlurredBar`）放进 `Modifier.layerBackdrop(backdrop)` 包裹的 Box 里——渐进毛玻璃采样会与 RenderNode 录制形成循环，`prepareTreeImpl` 递归 512 层后 native SIGSEGV。顶栏必须放在 backdrop 录制范围外。
2. **不要 `rm -rf` 其它 App 的数据目录**：曾为截图参考操作过其它 App 的 `/data_mirror/data_ce/null/0/...` 数据目录，`cp -a` 不保留 SELinux 标签，恢复后目录变成 `system_data_file:s0`，导致该 App 读写自身数据失败。修复：`chcon -R u:object_r:app_data_file:s0:cXX,c257,c512,c768 <dir>`。**操作他人的数据前先备份并确认 SELinux 标签一致。**
3. **系统设置必须还原**：截图时临时把 `settings put global animator_duration_scale / transition_animation_scale / window_animation_scale` 设为 0，结束后必须三个都恢复 `1.0`。
4. **组合期不要做重活**：主线程读盘、Keystore 解密、遍历 cache 目录都会造成掉帧。已有做法：`SecurePrefs` 缓存、Controller 读盘放 `Dispatchers.IO`、设置页缓存大小异步计算、主页快照进程级缓存。
5. **Miuix `OverlayDialog` 真机不显示**：确认弹层统一用页内 Box 遮罩 + `StyledCard` 居中确认卡（参考 `WaterCodeScreen`）。
6. **`MiuixScrollBehavior` 不能跨主 Tab 共用**：每个 Tab 独立一份，否则折叠状态错乱。
7. **新增依赖后** 首次构建需联网，`--offline` 会缺缓存报错。
8. **`git commit` 不要带上 `*NOTES.md`**（已忽略）；不要在仓库写明文签名盐值 / 固定口令 / 账号 Cookie / token。

## 8. 验证方法（真机）

**先在后台虚拟屏操作，不打扰主屏。**

```sh
# 安装后启动（虚拟屏由工具 launch_app(display="virtual") 完成）
am force-stop io.github.xinya28.nnuhelper
# 崩溃与异常
logcat -d -b crash | tail -30
logcat -d | grep -E "FATAL|AndroidRuntime" | tail
# 帧率
dumpsys gfxinfo io.github.xinya28.nnuhelper | grep -E "Janky|Missed|Slow"
# 应用数据目录（验证持久化）
ls /data_mirror/data_ce/null/0/io.github.xinya28.nnuhelper/shared_prefs/
```

- 虚拟屏截图 / UI 树：`observe_screen(include_screenshot=true)`；界面操作优先 `tap_element`，坐标看截图用 normalized 坐标。
- 若虚拟屏动画卡住取不到干净帧：可临时把三个动画 scale 置 0，**结束前恢复 1.0**。
- 当前虚拟屏为宽屏（横屏 1156×2510 的旋转），UI 需同时适配窄屏与宽屏 rail。
- 关键路径回归：启动动画 → 主页 → 设置六个入口 → 账号信息页（可编辑保存）→ 通知 / 隐私与权限 / 其他 → 关于及其三个子页 → 电费选宿舍下拉 → 课表 / 校园卡 / 用水码。
- 性能基线：冷启动约 615–676 ms；Miuix 样式切 Tab 主线程帧 avg 5.4 ms / max 17.5 ms（Janky <1%，Missed Vsync 0）。

## 9. 安全设计（已实现，改动时勿破坏）

- `SecurePrefs` Keystore AES/GCM 加密敏感 SharedPreferences；`android:allowBackup="false"`。
- `network_security_config.xml` 默认禁明文；仅对校园域名与 `202.119.107.126` 放行。
- `SecureScreen`（`FLAG_SECURE`）用于用水码页与校园卡页；离开页面移除。
- 复制用水码/接口配置时给 `ClipData` 打 `EXTRA_IS_SENSITIVE`。
- 日志脱敏：`AuthWebViewDialog` 输出 URL 前去掉 query / fragment。
- 小组件：移除外部可广播触发的刷新 action。
- 签名盐值与 UWC 固定口令只存在于本地 `secrets.properties` 与构建产物 `BuildConfig`，**不要写回源码或文档**。

## 10. 外部参考

- [njnu-app-api](https://github.com/xinya28/njnu-app-api)：南师大 App 接口调研与电费小组件（GPL-3.0 脱敏归档）。
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)：UI 组件（Apache-2.0）。
- [univers629/XMillet](https://github.com/univers629/XMillet)：界面布局、玻璃顶底栏、设置 / 关于页、OOBE 与主题模糊实现（GPL-3.0，部分界面代码移植自它）。
- [tiann/KernelSU](https://github.com/tiann/KernelSU)：Miuix 管理器界面、主题设置与滚动折叠参考（GPL-3.0）。
- [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule)：课表页样式参考。
- [ClassIsland/ClassIsland](https://github.com/ClassIsland/ClassIsland)：README 版式参考。
- [ReChronoRain/HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)：OS3 OOBE 光效背景与设备信息读取逻辑参考。
- [wxxsfxyzm/InstallerX-Revived](https://github.com/wxxsfxyzm/InstallerX-Revived)：关于页滚动折叠规范参考。
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)：HyperOS 风格 Compose 组件库（Apache-2.0）。

## 11. 协作约定

- 提交信息统一使用中文（如 `修复：...`、`文档：...`、`界面：...`）。
- `*NOTES.md` 是开发过程笔记，已被 `.gitignore` 排除；对外长期有效的内容请写入本文件或 `TASKS.md`。
- 不要把 token / 密码 / 凭据提交到仓库、remote URL、文档或记忆；推送时不要将 token 写进 `.git/config`。
- 许可：项目以 **GPL-3.0-only** 发布（见 `LICENSE`）。新增代码需保持 GPL-3.0 兼容，不要引入不兼容许可证的代码或资源。
- 文档只写与校园助手核心功能相关的内容，保持简洁、脱敏。
- 改动涉及界面时，浅色与深色都要看一遍；改动涉及性能时用 `dumpsys gfxinfo` 或 atrace 对比。
