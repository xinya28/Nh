# 给 AI 智能体 / 新协作者的入口

进入仓库先读：

1. **[HANDOFF.md](HANDOFF.md)** —— 交接手册：项目概览、代码地图、架构、构建安装、验证、踩坑。
2. **[TASKS.md](TASKS.md)** —— 任务清单：未完成工作、优先级与已知问题。

## 硬性约定

- 应用名 **NNU Helper**，包名 `io.github.xinya28.Nh`，Kotlin + Jetpack Compose，UI 统一使用 compose-miuix-ui + XMillet 移植框架；当前版本 `1.1.0`（versionCode 2）。
- 构建：`./gradlew --no-daemon :app:assembleDebug`（JDK 21、compileSdk 37）。
- **密钥不入库**：签名盐值与 UWC 协议固定口令通过本地 `secrets.properties`（已 `.gitignore`）或同名环境变量在构建期注入 `BuildConfig`，不要写入源码、文档或提交。
- **UI 统一使用 Miuix + XMillet**：
  - 主题入口 `CampusHelperTheme(themeState = ...)`（`ui/theme/XMilletTheme.kt`），颜色取 `MiuixTheme.colorScheme`，文字取 `MiuixTheme.textStyles`；模糊档位读 `LocalBlurMode`，弹出菜单材质读 `LocalPopupMaterial`。
  - 控件直接用 Miuix 原生组件；通用能力用 `ui/util` 与 `ui/component`。禁止恢复已删除的 `ui/components/` 与 `Style*` 薄封装；不要引入 Material 3 UI 控件（`material3` 仅保留 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 取壁纸主色）。
  - 仅当 Miuix 无对应组件时才允许最小封装 Foundation 原语，并在注释写明 “miuix 无对应组件” 及原因。
  - 新页面遵循：`BlurredBar + MilletTopAppBar + contentScrolledSignal`，弹出层走 `TopLayerHost` / `LocalPopupMenuBackdrop`；每个主 Tab 独立 `MiuixScrollBehavior`。
- **外观设置持久化**：统一通过 `UiThemeState`（`ui/theme/UiPrefsKeys.kt` 的 `ui_*` 键，存于 `campus_helper_prefs`），不要另起旧 `appearance` / 布尔外观键；迁移规则在 `AppearanceUpgradeRules.kt`。主题设置页在 `ui/screen/ThemeSettingsScreen.kt`。
- **设置页结构**（`ui/screens/SettingsScreen.kt`）：外观分组（折叠的「外观与主题」含深色模式下拉 +「个性化与主题」入口）+ 通用分组（账号信息、通知、隐私与权限）+ 更多分组（其他、调试、关于）；账号信息使用独立页面，不要复用 OOBE。
- **只适配普通手机布局**，不测试平板 / 折叠屏 / 阔屏，不新增相关适配承诺。
- **遵守 HANDOFF「踩过的坑」**：模糊顶栏不得进入 `layerBackdrop` / `popupBackdrop` 录制范围（RenderThread 递归崩溃）；切换预测性返回需 `Activity.recreate()`；默认底栏为 Miuix 玻璃（1），注意旧默认值一次性迁移；宽屏侧栏默认值区分新装与升级；`MiuixScrollBehavior` 每 Tab 独立；`OverlayDialog` 真机不显示，确认弹层用 `GlassBottomSheet` / `MiuixConfirmDialog` 或页内遮罩。
- 不要提交 `*NOTES.md`、`local.properties`、`toolchain.env`、`secrets.properties`、任何 token / 密钥 / 账号信息；不要在 remote URL 带 token。
- **发布规范**：标题统一为 `版本号-versionCode`（如 `0.4.0-5`）；预发布资产命名 `Nh_android_arm64_<versionCode>_release.apk` 与 `Nh_android_arm64_<versionCode>_debug.apk`，正式 Release 资产命名 `Nh_android_arm64_<versionCode>.apk`（**正式 Release 不放 debug 包**）；不稳定开发分支产物走 `prerelease`，同一 tag 每次构建先删除旧 prerelease/tag，只保留本次的 release+debug 两个 APK。正文格式参照 ClassIsland releases：预发布顶部 `> [!caution]` 警告块，更新内容使用 `## 🚀 新增功能与优化`、`## 🐛 Bug 修复`、`## ⚠️ 破坏性更改`、`## 🧹 改进`、`## 🗑️ 移除` 等 Emoji 子标题，条目以 `- 【模块】...` 开头；文末自动生成 `## 校验和与下载链接`（文件名 + SHA-256 表格）与 `## 已通过测试平台`（自动取自 README「测试环境」，更新设备时同步维护）。发版前在 `RELEASE_NOTES.md` 按上述格式写面向用户的更新内容，以功能性更新（用户可感知的功能/改进/修复）为主、不限条数、简洁表述；性能类归入改进/优化；界面/交互类只写“界面改进”或“交互改进”；为空时脚本自动过滤文档/内部工程类提交兜底。流程见 `.github/workflows/release.yml` 与 `.github/scripts/release-notes.sh`。
- **日志**：保留 `LogRedactor` 脱敏与调试页导出/分享前安全提示；新增日志必须走 `AppLogger`，不得绕过脱敏。
- 改动后至少构建一次；界面改动在设备验证并看 `logcat -b crash` 与 `dumpsys gfxinfo`。
- 不要删除或修改其它应用数据目录；不要改系统级设置而不恢复（见 HANDOFF 踩坑）。
- 许可 **GPL-3.0-only**（见 `LICENSE`）；新增代码/资源须 GPL-3.0 兼容，移植第三方代码确认许可证并保留署名。
- 文档保持简洁、脱敏，只写校园助手核心功能；新结论写进 HANDOFF / TASKS，不要只留在 `*NOTES.md`。不要写入真实账号、姓名、Cookie、token、设备型号等个人信息。
- **分支工作流**：所有改动先在 `dev` 分支开发、验证，再合并/快进到 `main`（正式分支）；不要直接在 `main` 开发。
- **提交信息统一使用中文**（`git commit -m "中文说明"`）。
