# NNU Helper 交接手册（HANDOFF）

> 面向接手的开发者或 AI 智能体：读完这份文档就能直接编译、定位代码、验证和继续开发。
> 待办事项见 [TASKS.md](TASKS.md)。

## 1. 项目概览

- **NNU Helper**（仓库名 `Nh`）——面向南京师范大学的 Android 校园助手，把课表、校园卡、宿舍电费与生活用水码收进一个 App。
- 包名 `io.github.xinya28.Nh`；`versionName 1.1.0` / `versionCode 2`；`minSdk 26`、`targetSdk 37`、`compileSdk 37.2`。
- 图标为元素周期表 113 号元素 **Nh（Nihonium）** 方块（矢量，底色 `#FF16539C`）：`res/drawable/ic_launcher_foreground.xml`、`ic_launcher_monochrome.xml`、`ic_oobe_logo.xml`。
- 单 Activity + Jetpack Compose，界面代码在 `app/src/main/kotlin/.../Nh/`。
- 当前状态：业务功能已实现、可编译安装，虚拟屏冒烟验证通过（冷启动、4 Tab 切换、设置页、主题设置页、关于页、电费选宿舍下拉，`logcat -b crash` 无输出）；UI/交互框架已整体移植 XMillet；release 已开启 R8 代码压缩与资源缩减（`app/proguard-rules.pro`），但签名仍沿用 debug keystore，无 Baseline Profile（见 TASKS）。

## 2. 技术栈

| 组件 | 版本 | 说明 |
|---|---|---|
| Kotlin / Compose 编译器插件 | 2.5.0 | AGP 9 内置 Kotlin，无需 `kotlin-android` 插件 |
| AGP | 9.5.3 | 只用 `com.android.application` + `org.jetbrains.kotlin.plugin.compose` |
| Gradle | 9.9.4（wrapper） | 本机 `distributionUrl` 指向本地 zip（见 §3） |
| Compose Multiplatform | 1.13.0 | 由 Miuix 传递引入 |
| Miuix | 0.9.5-rc06 | `ui / preference / icons-symbol / blur / squircle / nav / glass / material` 8 个模块 |
| activity-compose | 1.13.1 | |
| navigationevent / navigationevent-compose | 1.2.0 | 预测性返回与返回动画事件 |
| lifecycle-runtime-compose | 2.11.1 | 生命周期感知状态收集 |
| kotlinx-serialization-json | 1.13.0 | 路由 / 状态序列化 |
| material3 | 1.5.0 | **仅** `dynamicLightColorScheme` / `dynamicDarkColorScheme` 取壁纸主色，不用于 UI 控件 |
| hiddenapibypass | 6.2 | 预测性返回相关隐藏 API 访问 |
| JDK | 21 | `jvmTarget = 21` |

依赖坐标见 `app/build.gradle.kts`。新增依赖需要联网拉取（`--offline` 会失败）。

## 3. 构建与安装

```sh
cd Nh
. ./toolchain.env          # 本机才有：JAVA_HOME / ANDROID_HOME / GRADLE_USER_HOME
./gradlew --no-daemon :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`。release 构建：

```sh
./gradlew --no-daemon :app:assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。release 已开启 R8 代码压缩与资源缩减（规则在 `app/proguard-rules.pro`），但签名仍沿用 debug keystore（非正式发布密钥）。安装到设备：

```sh
cp app/build/outputs/apk/debug/app-debug.apk /data/local/tmp/nnuhelper-debug.apk
pm install -r /data/local/tmp/nnuhelper-debug.apk
am force-stop io.github.xinya28.Nh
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
io/github/xinya28/Nh/
├─ MainActivity.kt          单 Activity，创建 AppState / 各 Controller，绑定生命周期
├─ AppState.kt              全局轻量状态（onboarded、themeState、账号 / 昵称…）持久化到
│                           campus_helper_prefs；appearance 由 themeState 单向派生
├─ CampusHelperApp.kt       根组合：启动动画 SplashScreen + 未引导完成 → OobeScreen，否则 HomeScreen
├─ electric/                ElectricRepository / ElectricStore：电费查询、多宿舍存储
├─ feature/
│  ├─ auth/                 UnifiedAuth、AuthWebViewDialog（CAS 统一认证 WebView）、LoopbackCallbackServer
│  ├─ schedule/             ScheduleApi / ScheduleController / ScheduleModels / ScheduleAdjuster / ScheduleNameStore：课表拉取、换课调整、周次、缓存、自定义课名
│  ├─ card/                 CardController / CardStore / EasytongClient：校园卡余额、交易、etToken
│  ├─ water/                WaterCodeClient / WaterCodeController / WaterCodeStore / UwcClient(3DES)
│  ├─ vpn/                  校园 VPN 隧道与门户登录
│  └─ config/               ApiConfigStore（接口配置）、ApiPresets（南师大默认端点）
├─ net/                     DirectNetwork（直连校园网）、ElectricApi、NnuApiSigner（时间戳签名）
├─ security/                SecurePrefs（Keystore AES/GCM 加密 SharedPreferences）、WebSessionCleaner
├─ widget/                  ElectricWidgetProvider：电费桌面小组件
├─ debug/                  AppLogger（环形缓冲 + 滚动文件 + 崩溃捕获）、LogRedactor（统一脱敏）
└─ ui/
   ├─ SplashScreen.kt       启动动画：Nh 方块字标 → NNU Helper 字标展开
   ├─ HomeScreen.kt         主壳：4 Tab Pager + 三档底栏 / 宽屏侧栏 + NavDisplay 路由 + TopLayer
   ├─ AppTheme.kt           兼容入口（转发到 ui/theme 的 CampusHelperTheme）
   ├─ theme/
   │  ├─ XMilletTheme.kt    UiThemeState、CampusHelperTheme、LocalBlurMode / LocalPopupMaterial 等、
   │  │                     预测性返回 Dispatcher（OnBackInvokedCallback / 兼容回退）
   │  ├─ BlurMode.kt        模糊三档：Off / Gaussian / Progressive
   │  ├─ Colors.kt          16 预设强调色、调色板风格、颜色规范（Spec2021 / Spec2025）
   │  ├─ PopupMaterial.kt   弹出菜单材质：Glass / Solid
   │  ├─ AppearanceUpgradeRules.kt  旧外观配置（appearance、旧底栏 / 莫奈键）迁移规则
   │  ├─ UiPrefsKeys.kt     `ui_*` 持久化键名
   │  └─ MotionTokens.kt    动画时长 / 缓动 token
   ├─ util/
   │  ├─ GlassBars.kt       玻璃顶栏 / BlurredBar 扩展
   │  ├─ BlurExt.kt         backdrop / blur 辅助
   │  ├─ PopupMenus.kt      弹出菜单（玻璃 / 纯色分派）
   │  ├─ TopLayer.kt        TopLayerState / TopLayerHost（弹出层提升到根层）
   │  ├─ DualPane.kt        宽屏 master-detail 常量与工具
   │  ├─ CardClickLock.kt   卡片点击防连点
   │  ├─ TextUtil.kt        文本辅助
   │  ├─ PredictiveBackController.kt  预测性返回桥接
   │  ├─ AboutPhoneUtils.kt 设备 / 系统信息读取
   │  └─ Motion.kt / SecureScreen.kt / Ticker.kt / TopAppBarScroll.kt
   ├─ component/
   │  ├─ BottomBarMiuix.kt  三档底栏入口 + 宽屏 basic/glass 侧栏（MiuixBasicNavigationRail / MiuixGlassNavigationRail）
   │  ├─ FloatingBottomBar.kt  iOS 液态玻璃悬浮底栏（可拖拽切换）
   │  ├─ liquid/            液态玻璃底层（CombinedBackdrop、DampedDragAnimation、Lens、InnerShadow、
   │  │                     InteractiveHighlight、Vibrancy、DragGestureInspector）
   │  ├─ effect/            光效背景（GlowBackground、BgEffectBackground、OS2/OS3BgFrag 等）
   │  ├─ MiuixWidgets.kt    通用小控件与组件辅助
   │  ├─ MiuixSettings.kt   XMillet 风格设置组件（标题 / 卡片 / 折叠分组等）
   │  ├─ FoldablePreferenceCard.kt  FoldablePreferenceSection 等可折叠设置分组
   │  ├─ ProgressiveDialogLayout.kt / DialogBackHandler.kt  弹窗布局与返回拦截
   │  ├─ ColorPickerSheetMiuix.kt  HSV 取色盘
   │  ├─ XMilletIcons.kt    移植图标
   │  └─ HomeCards.kt       首页卡片（StatusHeroCard / DataSummaryCard 等）
   ├─ navigation/           BackAnimation（BackAnimationMode / BackExitDirection）、Navigator
   ├─ screen/ThemeSettingsScreen.kt  主题设置页（导航与外观 / 颜色与深色模式 / 返回与手势）
   ├─ screens/              Dashboard / Schedule / CampusCard / Electricity / WaterCode / Settings /
   │                        Account / NotificationSettings / PrivacyPermissions / OtherSettings /
   │                        Debug / About（含开源许可、开源地址、隐私说明子页）/ Appearance（入口转发）/
   │                        ApiSettings / Vpn
   ├─ oobe/OobeScreen.kt    引导页（Startup → 权限获取 → 协议与隐私 → 统一认证 → 完成，不含外观选择）
   ├─ page/                 （空目录，主壳逻辑仍在 ui/HomeScreen.kt，未抽出 MainPage.kt）
   └─ icons/AppSymbol.kt    应用内矢量图标
```

旧的 `ui/components/`、`ui/theme/{StyledCard,UiStyle,UiStyleTokens,StyleBackdrop,StyledBars}.kt` 已删除，不要恢复。

## 5. 架构要点

- **状态**：`AppState` 管全局配置；各功能用 Controller（`ScheduleController`、`CardController`、`WaterCodeController` 等）+ Store（SharedPreferences 封装），在 `MainActivity` 创建并随生命周期 `start()/stop()`。用水码轮询跟随 App 前后台（`MainActivity.onStart/onStop` 调 `WaterCodeController.start/stop`），页面不各自 `stop()`，后台停止轮询但保留已显示状态缓存。
- **敏感存储**：`SecurePrefs` 用 Android Keystore AES/GCM（别名 `nnuhelper_secure_prefs_key`）透明加密字符串（密文前缀 `enc1:`），带 SecretKey 缓存与 64 条明文 LRU。
- **主壳（`HomeScreen.kt`）**：
  - 4 个主 Tab 的 `HorizontalPager`（主页 / 课表 / 校园卡 / 电费），每个 Tab 独立 `MiuixScrollBehavior`。
  - 导航样式由 `FloatingBottomBarStyle`（0 经典底栏 / 1 Miuix 玻璃悬浮底栏（默认）/ 2 iOS 液态玻璃）决定；`themeState.enableWideScreenRail && 宽度 ≥ 600dp` 时改用左侧导航栏（样式跟随底栏，玻璃侧栏在渐进模糊档下启用，支持折叠状态持久化）。
  - 二级页用 Miuix `NavDisplay`：返回动画三档（`BackAnimationMode`）、横移返回开关、预测性返回；`LocalPopupMenuBackdrop` / `PopupBackdropHolder` 在 NavDisplay 内容层录制弹出菜单采样源；`LocalTopLayer` / `TopLayerHost` 把玻璃弹出菜单提升到根层。
  - 顶栏 / 侧栏通过 `liveRailInsetModifier`、`LocalRailTitleAlpha`、`LocalBarCollapsedRailObstruction` 与内容滚动联动，且**不进入 `layerBackdrop` 录制范围**。
- **设置双栏**：宽屏且 `enableWideScreenRail` 时，设置页按 `SettingsDualPaneMinWidth` 切换 master-detail（左 master + 右 NavDisplay + `settingsDetailStack`）。
- **主题系统（`ui/theme/XMilletTheme.kt`）**：
  - `UiThemeState` 持久化在 `campus_helper_prefs`，键名见 `UiPrefsKeys`（`ui_theme_dark_mode`、`ui_key_color`、`ui_color_customization`、`ui_palette_style`、`ui_color_spec`、`ui_enable_blur`、`ui_progressive_blur`、`ui_floating_bar_style`、`ui_popup_material`、`ui_amoled_black`、`ui_wide_screen_rail`、`ui_predictive_back`、`ui_swipe_back`、`ui_back_animation`、`ui_back_exit_direction` 等）。
  - 旧 `appearance`（light / dark / system / monet）由 `AppearanceUpgradeRules` 迁移为 `darkMode`（0 跟随 / 1 浅色 / 2 深色）+ 取色定制开关；旧悬浮底栏 / 莫奈布尔键迁移为三档底栏与取色定制；旧默认底栏落盘值有一次性的回收迁移。
  - 取色：Monet 壁纸取色（material3 仅用于 `dynamic*ColorScheme`）+ 16 预设色 + HSV 自选色盘 + 10 种调色板风格 + 颜色规范 Spec2021 / Spec2025 + AMOLED 纯黑（深色下将背景替换为纯黑）。
  - 统一模糊档位 `LocalBlurMode`（关闭 / 高斯 / 渐进），全应用（顶栏、底栏、弹窗、玻璃卡片、OOBE）都从这里读；弹出菜单材质 `LocalPopupMaterial`（玻璃 / 纯色）。
  - 预测性返回：`CampusHelperTheme` 内注册 `OnBackInvokedCallback` 并桥接 `NavigationEvent`；切换「预测性返回」开关后调用 `Activity.recreate()` 以重新绑定返回通道。
- **设置结构（`SettingsScreen`）**：照 XMillet `SettingsScreenMiuix` 的 `Scaffold + BlurredBar + MilletTopAppBar + LazyColumn + SmallTitle + Card + FoldablePreferenceSection` 重写：
  - 「外观」分组：折叠的「外观与主题」（内联「深色模式」下拉 +「个性化与主题」入口）。
  - 「通用」分组：账号信息、通知、隐私与权限。隐私与权限页 `PrivacyPermissionsScreen` 列出已声明权限及状态，并提供「申请未授予的权限」：依次申请尚未授予的通知权限与桌面快捷方式（MIUI 打开权限编辑页），无待申请项时打开系统应用设置；页面在 ON_RESUME 时刷新授权状态。
  - 「更多」分组：其他、调试、关于。
  - `summary` 读取 `themeState`；`AppState.appearance` 由 `themeState` 单向派生。账号信息页（`AccountScreen`）是独立页面，**不得复用 OOBE**。
- **主题设置页（`ui/screen/ThemeSettingsScreen.kt`）**：分三组——「导航栏与外观」（悬浮底栏样式、宽屏使用侧栏、背景模糊、弹出菜单材质）、「颜色与深色模式」（深色模式、取色定制、AMOLED 纯黑、动态取色、调色板风格、色彩规范、强调色）、「返回与手势」（预测性返回、横移返回手势、返回动画、退出方向）。`AppearanceScreen` 仅作为旧入口转发到 `ThemeSettingsScreen`。
- **OOBE（`OobeScreen`）**：保留 Nh 完整引导流程（Startup → 权限获取 → 协议与隐私 5 秒倒计时 → 统一认证 WebView 登录 \/ 跳过 → 完成，可退出；OOBE 不含外观选择，外观统一在「设置 → 个性化与主题」中调整）。权限获取步骤列出通知权限（可点击申请）、桌面小组件权限（MIUI / HyperOS，可跳系统应用详情）与随安装授予的网络访问；协议与隐私步骤含 5 秒阅读倒计时与勾选同意；使用 `GlowBackground` \/ `BgEffectBackground` \/ `GlassCard` \/ `MilletSmallTopAppBar`。首次启动不播放 Splash（直接进入 OOBE），已 onboarded 的冷启动才播放 `SplashScreen`。进入权限获取步骤不会自动弹窗，用户点击对应权限项（或底部按钮）后才向系统申请：通知权限申请 POST_NOTIFICATIONS，桌面快捷方式在 MIUI / HyperOS 上打开权限编辑页由用户开启（AppOps 10017「桌面快捷方式」）；通知权限被永久拒绝时卡片与主按钮切换为「前往系统设置」/「去设置」引导到应用详情页；从授权弹窗或系统设置返回时随生命周期 ON_RESUME 刷新权限状态。
- **关于页（`AboutScreen`）**：使用 `BgEffectBackground` / `GlassCard` / `MilletSmallTopAppBar` / `contentScrolledSignal`，含系统与环境、内容与许可、开源地址与隐私说明子页（独立 `HomeRoute`）。
- **首页（`DashboardScreen`）**：XMillet `HomeScreenMiuix` 风格卡片布局——StatusHeroCard（圆环内对勾图标）→ 两张并排 DataSummaryCard（今日课程·当前正在上的课程 / 用水码）→ Card + BasicComponent（宿舍电费 / 校园卡余额，无右侧箭头）→ Card + BasicComponent（接口配置 / 版本），支持 Miuix `PullToRefresh` 下拉刷新与前台自动刷新。`CardController` / `ScheduleController` 为进程级单例（`shared()`），首页与对应 Tab 实时同步；电费经 `ElectricRepository.refreshIfStale`，用水码由 `WaterCodeController` 循环查询。
- **课表（`ScheduleScreen`）**：保留自绘 7 列周视图网格、课程卡片与周次切换（Nexio 风格），不使用通用组件替代。
- **Nh 专有能力保留**：课表自绘网格、SplashScreen 启动动画、电费逐级下拉、桌面小组件、`SecureScreen` 防截屏、敏感剪贴板标记、校园 VPN、调试页等。
- **电费选宿舍**：`ElectricityScreen` 的 `PickerScreen` 仍使用 Miuix `OverlayDropdownPreference` 逐级下拉：公寓（仙林学生公寓 / 随园学生公寓，默认仙林）→ 区（仙林：东区/西区/南区/北区/新北区/博士楼区/青教公寓，均按对应 L1 精确分支展示楼栋→层→宿舍号）或宿舍楼（随园：敬师楼/一舍…十四舍）→ 宿舍楼 → 层（数据为单元时显示「单元」）→ 宿舍号；选定区/宿舍楼后自动按名称解析接口 L1，随园 L2 同楼栋单项自动跳过，拼音/固定顺序排序，选定最终宿舍后点「添加并查询电量」保存。
- **网络**：南师大接口多数只对校园网开放且部分要求明文 HTTP。`DirectNetwork` 绑定非默认网络直连，`NnuApiSigner` 生成时间戳签名；`network_security_config.xml` 只为校园域名与 `202.119.107.126` 放行明文。
- **统一认证**：只通过 `AuthWebViewDialog` 内 WebView 走 CAS，不保存统一认证密码；退出登录时 `WebSessionCleaner.clearAll()` 清 WebView 数据。
- **课表数据（换课 / 未排 / 自定义课名）**：接口走 ehallapp wdkbMobile——`xscxkb.do`（**不传 SKZC** 拉整学期，否则只返回当前周课程）→ 原始 `courses`；`xsdkkc.do`（`/modules/wdkbxq/`，「我的调课」，TKLXDM 01 换课 / 02 停课 / 03 补课）→ `changes`；`xswpkc.do`（「我的微课」未排节次课程）→ `unscheduled`。`ScheduleEndpoint` 对应 `changePath` / `unscheduledPath`（旧配置有一次性迁移补齐）。`ScheduleSnapshot` 存原始课程 + changes + unscheduled，运行时用 `ScheduleAdjuster.adjustCourses()` 计算实际课程；`ScheduleCourse` 含 `courseCode` / `section` / `classId`，`stableKey()` = `KCH|KXH`（缺失回退 `name|teacher`）。解析时清洗 `"null"` 字段、去重、教师去掉 `/工号` 后缀。课程自定义名存 `schedule_name_prefs`（键 `"$term|$stableKey"` → 自定义名），**不随登出清除**；`ScheduleUiState.displayName(course)` 供 UI 使用，颜色按 stableKey 取色。顶部「未排节次课程」「换课通知」折叠卡片与课程详情面板见 `ScheduleScreen.kt`。
- **课表会话过期**：`ScheduleUiState.sessionValid` = `loggedIn && !sessionExpired`；过期态以 `sessionExpired` 覆盖首页顶部会话有效提示（黄色警示「会话已过期」，点击跳课表），账号信息页摘要同步显示已过期；课表过期横幅放在正常布局流中（周视图上方），不遮挡课程。
- **校园卡**：登录走统一认证 SSO（`http://202.119.107.126/easytong_app/h5/h5FunctionList/SSO2H5`），etToken 从一卡通 H5 会话取。
- **小组件**：`ElectricWidgetProvider`（RemoteViews），只能由系统 `APPWIDGET_UPDATE` 与内部 `updateAll()` 触发（已移除外部广播入口）。
- **未移植的 XMillet 专有模块**：墓碑 / 进程 / 策略 / VM 层等与校园功能无关的部分未移植，保留 Nh 业务逻辑与控制器。

## 6. UI 规范（必须遵守）

**全部 UI 统一使用 Miuix + XMillet 框架**：旧的 `Style*` 薄封装（`StyledControls`、`StyledCard`、`UiStyleTokens`、`UiStyle`、`StyleBackdrop`、`StyledBars`）与 `ui/components/` 目录已彻底删除，不要恢复。不要引入 Material 3 UI 控件（`material3` 依赖仅保留 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 取壁纸主色）。

- 主题入口：`CampusHelperTheme(themeState = state.themeState) { ... }`（`ui/theme/XMilletTheme.kt`），根节点使用 `MiuixTheme`；颜色取 `MiuixTheme.colorScheme`，文字取 `MiuixTheme.textStyles`。
- 控件直接用 Miuix 原生组件：`Button` / `TextButton` / `IconButton` / `TextField` / `Switch` / `Checkbox` / `RadioButton` / `Card` / `BasicComponent` / `ArrowPreference` / `SwitchPreference` / `OverlayDropdownPreference` / `SmallTitle` 等。
- XMillet 移植层（新页面应遵循同样结构）：
  - `ui/util/`：`GlassBars`（`BlurredBar` 等）、`BlurExt`、`PopupMenus`、`TopLayer`、`DualPane`、`CardClickLock`、`Motion`、`SecureScreen`、`Ticker`、`TopAppBarScroll`、`PredictiveBackController`。
  - `ui/component/`：`BottomBarMiuix`（三档底栏 + 宽屏侧栏）、`FloatingBottomBar` + `liquid/`、`MiuixWidgets`、`MiuixSettings`、`FoldablePreferenceCard`、`ProgressiveDialogLayout`、`DialogBackHandler`、`ColorPickerSheetMiuix`、`XMilletIcons`、`HomeCards`、`effect/`（`GlowBackground` / `BgEffectBackground`）。
  - 主题设置页位于 `ui/screen/ThemeSettingsScreen.kt`。
- 页面顶栏统一走 `BlurredBar + MilletTopAppBar + contentScrolledSignal`，内容滚动驱动折叠；弹出菜单通过 `Placement` / `PopupMenus` 并依赖 `LocalPopupMenuBackdrop` / `LocalTopLayer`（`TopLayerHost` 在 `HomeScreen` 根层）。
- 新设置项写入 `UiThemeState`（`UiPrefsKeys` 的 `ui_*` 键），不要另起一套外观持久化键；模糊档位统一读 `LocalBlurMode`（或派生的 `LocalEnableBlur` / `LocalEnableProgressiveBlur`），弹出菜单材质读 `LocalPopupMaterial`。
- 每个主 Tab 使用独立的 `MiuixScrollBehavior`，顶栏放在 `layerBackdrop` 录制范围之外。
- 只有 Miuix 确实无对应组件时才允许 Foundation 原语最小封装（如课表网格、Splash 动画、OOBE 圆形玻璃按钮），并在代码注释写明 “miuix 无对应组件” 及原因；部分确认弹层因 `OverlayDialog` 真机不显示仍保留页内遮罩并注释。

## 7. 踩过的坑（重要）

1. **RenderThread 递归栈溢出崩溃**：不要把 Miuix 模糊顶栏（`BlurredBar`）放进 `Modifier.layerBackdrop(backdrop)` 包裹的 Box 里——渐进毛玻璃采样会与 RenderNode 录制形成循环，`prepareTreeImpl` 递归 512 层后 native SIGSEGV。顶栏必须放在 backdrop 录制范围外，**包括 `popupBackdrop` 录制层**（弹出菜单采样层也不能把模糊顶栏录进去）。
2. **不要 `rm -rf` 其它 App 的数据目录**：曾为截图参考操作过其它 App 的 `/data_mirror/data_ce/null/0/...` 数据目录，`cp -a` 不保留 SELinux 标签，恢复后目录变成 `system_data_file:s0`，导致该 App 读写自身数据失败。修复：`chcon -R u:object_r:app_data_file:s0:cXX,c257,c512,c768 <dir>`。**操作他人的数据前先备份并确认 SELinux 标签一致。**
3. **系统设置必须还原**：截图时临时把 `settings put global animator_duration_scale / transition_animation_scale / window_animation_scale` 设为 0，结束后必须三个都恢复 `1.0`。
4. **组合期不要做重活**：主线程读盘、Keystore 解密、遍历 cache 目录都会造成掉帧。已有做法：`SecurePrefs` 缓存、Controller 读盘放 `Dispatchers.IO`、设置页缓存大小异步计算、主页快照进程级缓存。
5. **Miuix `OverlayDialog` 真机不显示**：XMillet 风格确认弹层优先用 `GlassBottomSheet` / `MiuixConfirmDialog`；旧页面仍可按需保留页内遮罩 + 居中确认卡（参考 `WaterCodeScreen`）并加注释。
6. **`MiuixScrollBehavior` 不能跨主 Tab 共用**：每个 Tab 独立一份，否则折叠状态错乱。
7. **预测性返回切换需重建 Activity**：`OnBackInvokedCallback` 注册时机与系统返回通道相关，`ThemeSettingsScreen` 中切换「预测性返回」后调用 `Activity.recreate()`，否则通道不会即时生效。
8. **默认底栏样式与旧默认值迁移**：默认底栏为 Miuix 玻璃（`floatingBottomBarStyle = 1`）；XMillet 升级用户的默认值是 2（iOS 液态玻璃），不要照搬；旧版本已把错误默认值落盘的用一次性迁移标记（`AppearanceUpgradeRules.KEY_FLOATING_BAR_STYLE_MIGRATED`）回收。
9. **宽屏侧栏默认值**：全新安装默认开启；旧版本升级用户仅 `smallestScreenWidthDp >= 600` 的设备开启，解析后落盘一次。
10. **新增依赖后** 首次构建需联网，`--offline` 会缺缓存报错。
11. **`git commit` 不要带上 `*NOTES.md`**（已忽略）；不要在仓库写明文签名盐值 / 固定口令 / 账号 Cookie / token。
12. **HyperOS「其他权限」页不能由第三方 App 直达**：`com.miui.securitycenter/com.miui.permcenter.settings.OtherPermissionsActivity` 声明了 signature 级权限 `com.miui.securitycenter.permission.SYSTEM_PERMISSION_DECLARE`，第三方 `startActivity` 会被拒。统一走 `miui.intent.action.APP_PERM_EDITOR`（`PermissionsEditorActivity`）打开应用权限页，由用户点「其他权限」再开「桌面快捷方式」；该开关对应 AppOps 10017，`ShortcutPermission.isGranted` 以其模式为准。
13. **玻璃弹出菜单 / 下拉必须提升到 `TopLayerHost`**：不能在 `layerBackdrop`（`popupBackdrop`）捕获层内渲染，否则玻璃会自采样，面板整体透明／消失。所有玻璃弹层都要经 `TopLayer` 提升到根层 `TopLayerHost`，位于捕获层之外。设置项下拉已统一走 `MilletGlassDropdownPreference`（`ui/util/PopupMenus.kt`，内部为 `GlassDropdownPopup` + `TopLayer`），不要在各页面手写 `DropdownPopup`。

14. **生活用水码字段语义（官方 H5 已核实）**：UWC `data` 中 `ranValidTime` 是每个用水码的有效时间（分钟，实测 10080 = 7 天），`ranValidTimes` 是当前用水码的可用次数（实测 30），`ranGetTimes` 是今日剩余获取次数（实测 10，为 0 时不能再获取），`ranIntervalTime` 是两次获取的最小间隔（秒）。不要按 `/workspace/njnu-app-api` 旧文档把 `ranValidTimes` 当“今日剩余可获取次数”。
15. **课程详情底部面板不要用 GlassBottomSheet**：`GlassBottomSheet` 在真机虚拟屏上会透明（与设置项玻璃下拉同类自采样问题）；现用不透明 Miuix `Card` 底部面板 + `AnimatedVisibility` 滑入/淡出动画（遵守减弱动效），底部内边距取 `bottomContentPadding` 避开悬浮底栏；地点为空不显示。

16. **课表会话 Cookie 回写 / 静默 SSO 续期 / 网络错误与真正过期区分**：
    - 直连请求使用 `DirectHttpClient.requestFollowing`（手动跟随 3xx、只累积目标 host 的 `Set-Cookie`），每次响应都会在分类前把 `Set-Cookie` 按名合并进 `AuthSessionStore`（加密键 `campusphere_cookies`，保留 `name=value; ...` 旧格式）；后台 `ScheduleWebViewFetcher` 结束前也会从 `CookieManager` 读回完整 serviceUrl 与根路径 Cookie 合并，并 `flush()`。登录弹窗完成时同样按完整 serviceUrl + 根路径合并读取。
    - 会话分类用 `ScheduleParser.classifyResponse`：只有跳转到认证服务器/CAS 登录页、HTTP 401/403、或明确的登录页标记/认证关键词才判 `AUTH_EXPIRED`；空响应、网关 5xx HTML、非 JSON 文本归为 `TRANSIENT`，JSON code 非 0/1 归 `API_ERROR`。失败时先 WebView 同源 fetch 兜底（认证页不注入 fetch，等待 CAS 自动 SSO 回跳，取数后回写新 Cookie），只有直连或 WebView 明确确认过期才把首页/课表页置为“会话已过期”。
    - 刷新失败为普通网络/接口错误时保留原 `sessionExpired` 状态，避免一次断网抹掉真实过期提示；日志只记录接口文件名、HTTP code、host、body 长度、分类结果与 Cookie 条数，禁止输出 Cookie 值或响应 body。
    - 前台会话保活：ehallapp 会话空闲约 20–30 分钟即过期。`ScheduleController.ensureFresh()` 在课表缓存仍新鲜、已登录且距上次成功/探测超过 `SESSION_KEEPALIVE_INTERVAL_MS`（10 分钟）时，异步 GET `weekByDatePath`（空则退回 `currentTermPath`/`timetablePath`，10 秒超时）静默续期；同一时间只允许一个探测请求，不改缓存、不显示刷新动画；成功只更新探测时间（若此前 `sessionExpired` 则重新 `refresh()`），明确 `AUTH_EXPIRED` 才置 `sessionExpired=true` 并记日志 `会话保活失败 sessionExpired=true`，普通网络/接口错误仅记日志；已处于过期态时跳过自动保活，等待用户手动刷新/重新登录。保活仅在 App 进程活跃时有效，后台深度休眠后仍依赖重新登录/CAS SSO。

## 8. 验证方法（真机）

**先在后台虚拟屏操作，不打扰主屏。**

```sh
# 安装后启动（虚拟屏由工具 launch_app(display="virtual") 完成）
am force-stop io.github.xinya28.Nh
# 崩溃与异常
logcat -d -b crash | tail -30
logcat -d | grep -E "FATAL|AndroidRuntime" | tail
# 帧率
dumpsys gfxinfo io.github.xinya28.Nh | grep -E "Janky|Missed|Slow"
# 应用数据目录（验证持久化）
ls /data_mirror/data_ce/null/0/io.github.xinya28.Nh/shared_prefs/
```

- 虚拟屏截图 / UI 树：`observe_screen(include_screenshot=true)`；界面操作优先 `tap_element`，坐标看截图用 normalized 坐标。
- 若虚拟屏动画卡住取不到干净帧：可临时把三个动画 scale 置 0，**结束前恢复 1.0**。
- 当前虚拟屏为宽屏（横屏 1156×2510 的旋转），UI 需同时适配窄屏与宽屏侧栏 / 设置双栏。
- 关键路径回归：启动动画 → 主页 → 4 Tab 切换 → 设置页各入口 → 主题设置页（底栏 / 模糊 / 取色 / 返回）→ 账号信息页 → 通知 / 隐私与权限 / 其他 / 调试 → 关于及其三个子页 → 电费选宿舍下拉 → 课表 / 校园卡 / 用水码 → OOBE。
- 性能基线：冷启动约 615–676 ms；Miuix 样式切 Tab 主线程帧 avg 5.4 ms / max 17.5 ms（Janky <1%，Missed Vsync 0）。

## 9. 安全设计（已实现，改动时勿破坏）

- `SecurePrefs` Keystore AES/GCM 加密敏感 SharedPreferences；`android:allowBackup="false"`。
- `network_security_config.xml` 默认禁明文；仅对校园域名与 `202.119.107.126` 放行。
- `SecureScreen`（`FLAG_SECURE`）用于用水码页与校园卡页；离开页面移除。
- 复制用水码 / 接口配置时给 `ClipData` 打 `EXTRA_IS_SENSITIVE`。
- 日志脱敏：`debug/LogRedactor.kt` 在 `AppLogger` 写缓冲 / 文件 / 导出前统一脱敏（学号、姓名、手机号、身份证、邮箱、密码、token、Cookie、Authorization、URL 敏感查询参数等）；`AuthWebViewDialog` 输出 URL 前去掉 query / fragment。调试页（`DebugScreen`）顶部有安全提示卡，导出 / 分享日志前有确认弹层。**以后新增日志入口必须走 `AppLogger`，不得绕过脱敏。**
- 小组件：移除外部可广播触发的刷新 action。
- 签名盐值与 UWC 固定口令只存在于本地 `secrets.properties` 与构建产物 `BuildConfig`，**不要写回源码或文档**。

## 10. 外部参考

- [njnu-app-api](https://github.com/xinya28/njnu-app-api)：南师大 App 接口调研与电费小组件（GPL-3.0 脱敏归档）。
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)：HyperOS 风格 Compose 组件库（Apache-2.0）。
- [univers629/XMillet](https://github.com/univers629/XMillet)：UI 框架与交互逻辑来源（GPL-3.0，主题系统、底栏、侧栏、玻璃顶栏、设置 / 关于页、OOBE 与返回动画已整体移植）。
- [tiann/KernelSU](https://github.com/tiann/KernelSU)：底栏、主页卡片与滚动折叠参考（GPL-3.0）。
- [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule)：课表页样式参考。
- [ClassIsland/ClassIsland](https://github.com/ClassIsland/ClassIsland)：README 版式参考。
- [ReChronoRain/HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)：OS3 OOBE 光效背景与设备信息读取逻辑参考。
- [wxxsfxyzm/InstallerX-Revived](https://github.com/wxxsfxyzm/InstallerX-Revived)：关于页滚动折叠规范参考。

## 11. 发布规范

- 工作流：`.github/workflows/release.yml`（push tag `v*` 或手动触发）；更新内容生成脚本 `.github/scripts/release-notes.sh`（取上一 tag..HEAD 的提交，无上一 tag 时回退最近 20 条）。
- Release 正文保持简洁明了：简洁「更新内容」+ 每个 APK 的 SHA-256 校验值 + 简短安装提示。
- 正式 Release 同时包含 release 与 debug 包（debug 标注测试包）；不稳定开发分支构建（手动触发时非 `main` 分支或勾选 `prerelease`）发 `prerelease: true` 的 prerelease（tag `<TAG>-pre` 或 `<TAG>-pre-<分支名>`）。
- 资产命名：`Nh-<versionName>-<commit短号7>-release.apk` / `Nh-<versionName>-<commit短号7>-debug.apk`。

## 12. 协作约定

- 提交信息统一使用中文（如 `修复：...`、`文档：...`、`界面：...`）。
- `*NOTES.md` 是开发过程笔记，已被 `.gitignore` 排除；对外长期有效的内容请写入本文件或 `TASKS.md`。
- 不要把 token / 密码 / 凭据提交到仓库、remote URL、文档或记忆；推送时不要将 token 写进 `.git/config`。
- 许可：项目以 **GPL-3.0-only** 发布（见 `LICENSE`）。新增代码需保持 GPL-3.0 兼容，不要引入不兼容许可证的代码或资源。
- 文档只写与校园助手核心功能相关的内容，保持简洁、脱敏。
- 改动涉及界面时，浅色与深色、窄屏与宽屏都要看一遍；改动涉及性能时用 `dumpsys gfxinfo` 或 atrace 对比。


## 13. 对照 XMillet 设计修正（本轮 UI 对齐）

- 首页状态卡：三态（成功 / 警告 / 异常）+ 动态色，补齐状态图标与 Miuix `showIndication`（水波纹）行为；首页状态卡图标采用 KernelSU 式右下角大号裁切（110dp、offset 27/31，由 Card 裁剪）。
- 深色判断统一收口到 `isInDarkTheme`（跟随系统 / 始终浅色 / 始终深色三档），不再各处直接读系统配置。
- 返回图标统一为 Miuix `Symbol.Back`，覆盖设置页与各二级页顶栏。
- 设置页与全部二级页统一加入底部手势条安全区（navigationBars padding），滚动到底部最后一张卡片不被手势条遮挡。
- 账号页「退出登录」确认弹层改用重写后的 `MiuixConfirmDialog`：页内遮罩 + Card 实现（替代真机不显示的 miuix `OverlayDialog`），弹层移入页面根 `Box`，取消与 BACK 均可关闭。
- 通知设置：阈值选项改为 Miuix 下拉菜单选择。
- 隐私与权限页：权限项统一为 `BasicComponent` 行样式。
- OOBE：权限页返回箭头与权限图标对齐参考；启动页标题 46sp，返回箭头样式统一。
- 关于页：系统信息使用 `AndroidHead` 图标；顶栏渐进模糊按滚动采样条件触发（滚动后出现模糊、返回按钮浮起，回到顶部恢复透明与流光）。
- Miuix `OverlayDialog` 真机不显示，确认弹层继续使用 `GlassBottomSheet` / `MiuixConfirmDialog` 或页内遮罩。
