# 给 AI 智能体 / 新协作者的入口

进入仓库先读：

1. **[todo.md](todo.md)** —— 跨 Agent 协作待办清单：**所有需要做的工作先写入 `todo.md` 再开始做**，完成后勾选并更新状态。
2. **[HANDOFF.md](HANDOFF.md)** —— 交接手册：项目概览、代码地图、架构、构建安装、验证、踩坑。
3. **[TASKS.md](TASKS.md)** —— 历史任务清单：未完成工作、优先级与已知问题。

## 跨 Agent 协作流程（所有 Agent 必须遵守）

- **只在 `dev` 分支更改、推送和构建 pre**，不要直接修改 `main`；稳定后再合并到 `main`。
- 开始工作前先读 [todo.md](todo.md)；新增待办、拆分范围、阻塞与完成状态都先更新 `todo.md`，再动代码，方便跨 Agent 协作与避免重复修改同一项。
- 改动完成并至少本地构建验证后，提交到 `dev` 并推送：`git add ... && git commit -m "中文说明" && git push origin dev`。
- 推送后在 `dev` 分支构建 pre：
  - GitHub CLI：`gh workflow run release.yml --ref dev -f tag=v0.7.0`
  - 或 GitHub API：`POST /repos/xinya28/Nh/actions/workflows/release.yml/dispatches`，body `{"ref":"dev","inputs":{"tag":"v0.7.0"}}`
  - 或网页 Actions → `Build Release APK` → Run workflow，分支选 `dev`，tag 填当前版本号。
  - 非 `main` 分支会自动生成 prerelease：`vX.Y.Z-pre-dev`，不要手工建正式 Release；同一 tag 的 prerelease 每次构建会先删除旧 release 再上传，只保留本次的 release+debug 两个 APK（不累积历史文件）。
- 同一任务涉及多个 Agent 时，在 `todo.md` 条目下注明负责范围/文件，避免同时改共享文件；完成后注明验证结果。

## 硬性约定

- 应用名 **NNU Helper**，包名 `io.github.xinya28.Nh`，Kotlin + Jetpack Compose，UI 统一使用 compose-miuix-ui + XMillet 移植框架；当前版本 `0.7.0`（versionCode 19）。
- 构建：`./gradlew --no-daemon :app:assembleDebug`（JDK 21、compileSdk 37）。
- **密钥不入库**：签名盐值与 UWC 协议固定口令通过本地 `secrets.properties`（已 `.gitignore`）或同名环境变量在构建期注入 `BuildConfig`，不要写入源码、文档或提交。发布签名密钥库与配置 `keystore.properties`、`*.keystore`、`*.jks` 同样不入库（模板 `keystore.properties.example` 可入库）；CI 通过 GitHub Secrets 注入发布签名，未配置时回退 debug 签名。
- **UI 统一使用 Miuix + XMillet**：
  - 主题入口 `CampusHelperTheme(themeState = ...)`（`ui/theme/XMilletTheme.kt`），颜色取 `MiuixTheme.colorScheme`，文字取 `MiuixTheme.textStyles`；模糊档位读 `LocalBlurMode`，弹出菜单材质读 `LocalPopupMaterial`。
  - 控件直接用 Miuix 原生组件；通用能力用 `ui/util` 与 `ui/component`。禁止恢复已删除的 `ui/components/` 与 `Style*` 薄封装；不要引入 Material 3 UI 控件（`material3` 仅保留 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 取壁纸主色）。
  - 仅当 Miuix 无对应组件时才允许最小封装 Foundation 原语，并在注释写明 “miuix 无对应组件” 及原因。
  - 新页面遵循：`BlurredBar + MilletTopAppBar + contentScrolledSignal`，弹出层走 `TopLayerHost` / `LocalPopupMenuBackdrop`；每个主 Tab 独立 `MiuixScrollBehavior`。
- **外观设置持久化**：统一通过 `UiThemeState`（`ui/theme/UiPrefsKeys.kt` 的 `ui_*` 键，存于 `campus_helper_prefs`），不要另起旧 `appearance` / 布尔外观键；迁移规则在 `AppearanceUpgradeRules.kt`。主题设置页在 `ui/screen/ThemeSettingsScreen.kt`。
- **底栏与页面层级**：底栏 4 Tab = 主页 / 组件 / 课程表 / 设置。组件 Tab（`ui/screens/ComponentsScreen.kt`）为小米设置风格「分类入口页 → 子页」：根页是大标题「组件」+ 单张 20dp 圆角卡片四行入口（校园卡 / 宿舍电表 / 用水码 / 校园 VPN；行 minHeight 56dp、17sp Medium 标题、34dp 图标位居中 28dp HyperOS 3 设置自包含超椭圆彩色图标、10×16dp chevron、无分隔线，来源 com.android.settings `ic_battery_settings.xml` / `ic_settings_nfc_payment.xml` / `ic_vpn.xml` / `miuix_preference_settings_main_layout.xml`），点击经 spring 转场进入对应子页（4 个子页按需懒组合、访问后常驻 embedded 嵌入，顶栏带返回按钮、返回键先回分类入口页；防截屏由组件 Tab 统一控制；组件二级页隐藏底栏，返回分类列表恢复）。首页卡片：账号状态→账号信息、今日课程→课程表 Tab、用水码/宿舍电表/校园卡→组件对应子页、接口配置→接口设置、设备型号（只读）、关于 Nh→直接 push 关于页（不切 Tab，返回回来源 Tab）。首页恢复 Miuix `PullToRefresh` 下拉刷新；一卡通二维码改为向右滑动超过阈值后拉出卡片预览并松手打开校园码弹层（数据自动刷新）。电表相关图标统一使用小闪电（`AppSymbol.Electricity` / `ElectricitySettings`）。
- **唯一统一认证登录入口**：全应用只在设置 → 账号 → 账号信息（`ui/screens/AccountScreen.kt`）的「统一认证登录」行提供登录/重新登录，`UnifiedAuthWebViewDialog(mode = AuthWebMode.Combined)` 一次登录同时获取校园卡与课表会话；课表、校园卡、用水码等其它页面仅显示未登录提示并跳转账号信息，不要各自调用 `UnifiedAuthWebViewDialog`；OOBE 不含登录步骤/登录入口，首次登录说明由 `AuthLoginNoticeDialog` 在实际登录时展示。
- **设置页结构**（`ui/screens/SettingsScreen.kt`）：底栏「设置」Tab 根页（无返回箭头）——账号（账号信息）→ 通用（个性化、语言、通知）→ 数据与隐私（生物验证→二级页 `BiometricSettingsScreen`、隐私与权限、清除缓存）→ 高级（开发者选项→二级页 `DeveloperOptionsScreen`（接口配置 / 调试与诊断 / 重新体验启动引导，不含 VPN）、更新设置→二级页 `UpdateScreen`（当前版本/更新通道/更新方式/检查更新/打开发布页）、关于）；账号信息使用独立页面，不要复用 OOBE，也不放重播引导入口（重新体验启动引导只在开发者选项二级页）；隐私与权限页顶栏分「隐私 / 权限」两分级，默认隐私（隐私声明在隐私分级；权限分级点击权限项主动向系统申请）。设置图标：生物验证=指纹、个性化=刷子、语言=地球、清除缓存=垃圾桶、开发者选项=工具/扳手。通知设置页分「通知」（通知权限、全局通知开关、通知类型弹窗：普通/安卓原生实时通知）与「组件通知」（宿舍电表、课程表各自可折叠卡片，内含开关+提醒阈值/提前时长；当前课程与电费提醒仅保存偏好，尚未实现推送）。生物验证开启后由 `security/BiometricGate.kt` 在应用前台上锁（冷启动/后台回前台需系统生物识别或锁屏凭据，未通过遮挡内容并防截屏）。debug 显示「调试」，release 显示「诊断日志」（同一页，release 隐藏日志等级与最近日志列表，保留导出/分享日志）。旧 OtherSettingsScreen 已移除。
- **校园卡缓存与自动刷新**：`CardStore` 在 `campus_card_cache_prefs` 明文缓存最近余额快照与 `has_session` 标记，`CardController` 启动首帧从缓存 hydrate 并后台静默刷新（退出/过期清理）；首页余额后显示 `截至 MM-dd HH:mm`。统一认证登录完成后 `CardController.loginWithWebToken` 自动强制拉取一次校园卡快照，无需用户再点刷新。
- **性能约束**：MainPage 预热采用空闲感知（切页期间暂停、帧耗时检测）；主壳每个主 Tab 页各自持有独立 `LayerBackdrop`（不能共用同一 LayerBackdrop：Miuix 只有一个录制层且 onDetach 会清空坐标），经 `LocalRootBackdrop` 下发，页在 Pager 视口内可见即录制（转场期间两页各自录制），恢复页内整屏重复 `layerBackdrop`；底栏转场中采样包住 Pager 视口的 `pagerBackdrop`，停稳后切到当前页 backdrop；`ApiConfigStore.bind` 保持异步加载（首帧后由 StateFlow 更新，勿在启动主线程做 Keystore 解密/迁移）；`ComponentsScreen` 子页保持按需懒组合 + 访问后常驻；`ScheduleController` 前台保活首轮延后 2.5s；`AppLogger` 日志等级异步读取、日志批量落盘并先脱敏。
- **只适配普通手机布局**，不测试平板 / 折叠屏 / 阔屏，不新增相关适配承诺。
- **遵守 HANDOFF「踩过的坑」**：模糊顶栏不得进入 `layerBackdrop` / `popupBackdrop` 录制范围（RenderThread 递归崩溃）；切换预测性返回需 `Activity.recreate()`；默认底栏为 Miuix 玻璃（1），注意旧默认值一次性迁移；宽屏侧栏默认值区分新装与升级；`MiuixScrollBehavior` 每 Tab 独立；`OverlayDialog` 真机不显示，确认弹层用 `GlassBottomSheet` / `MiuixConfirmDialog` 或页内遮罩。
- 不要提交 `*NOTES.md`、`local.properties`、`toolchain.env`、`secrets.properties`、任何 token / 密钥 / 账号信息；不要在 remote URL 带 token。
- **版本号**（用户 2026-12-30 定）：三段 `x.y.z`——重大更新推第一位（`x`），功能性更新（推出实用性新功能，如新组件等）推第二位（`y`），其他更新（修复 / 小改动）只推第三位（`z`）；不要随便推大版本；`versionCode` 每次发版递增。
- **发布规范**：标题统一为 `版本号-versionCode`（如 `0.7.0-19`）；按 ABI 分流打包（`arm64-v8a` 64 位、`armeabi-v7a` 32 位）：预发布资产命名 `Nh_<versionCode>_android_<abi>_release.apk` 与 `Nh_<versionCode>_android_<abi>_debug.apk`（`<abi>` 为 `arm64-v8a` 或 `armeabi-v7a`），正式 Release 资产命名 `Nh_<versionCode>_android_<abi>.apk`（**正式 Release 不放 debug 包**）；不稳定开发分支产物走 `prerelease`，同一 tag 每次构建先删除旧 prerelease/tag，只保留本次构建的 APK（预发布 4 个：两种 ABI 各 release+debug；正式 2 个：两种 ABI 各一个 release 包）。正文格式参照 ClassIsland releases：预发布顶部 `> [!caution]` 警告块，更新内容使用 `## 🚀 新增功能与优化`、`## 🐛 Bug 修复`、`## ⚠️ 破坏性更改`、`## 🧹 改进`、`## 🗑️ 移除` 等 Emoji 子标题，条目以 `- 【模块】...` 开头；文末自动生成 `## 校验和与下载链接`（文件名 + SHA-256 表格）与 `## 已通过测试平台`（自动取自 README「测试环境」，更新设备时同步维护）。发版前在 `RELEASE_NOTES.md` 按上述格式写面向用户的更新内容，以功能性更新（用户可感知的功能/改进/修复）为主、不限条数、简洁表述；性能类归入改进/优化；界面/交互类只写“界面改进”或“交互改进”；为空时脚本自动过滤文档/内部工程类提交兜底。流程见 `.github/workflows/release.yml` 与 `.github/scripts/release-notes.sh`。
- **日志**：保留 `LogRedactor` 脱敏与调试页导出/分享前安全提示；新增日志必须走 `AppLogger`，不得绕过脱敏。
- 改动后至少构建一次；界面改动在设备验证并看 `logcat -b crash` 与 `dumpsys gfxinfo`。
- 不要删除或修改其它应用数据目录；不要改系统级设置而不恢复（见 HANDOFF 踩坑）。
- 许可 **GPL-3.0-only**（见 `LICENSE`）；新增代码/资源须 GPL-3.0 兼容，移植第三方代码确认许可证并保留署名。
- 文档保持简洁、脱敏，只写校园助手核心功能；新结论写进 HANDOFF / TASKS，不要只留在 `*NOTES.md`。不要写入真实账号、姓名、Cookie、token、设备型号等个人信息。
- **提交信息统一使用中文**（`git commit -m "中文说明"`）。
