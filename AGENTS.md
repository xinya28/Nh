# 给 AI 智能体 / 新协作者的入口

进入本仓库先读两份文档：

1. **[HANDOFF.md](HANDOFF.md)** —— 交接手册：项目概览、代码地图、架构、构建安装、验证方法、踩过的坑。
2. **[TASKS.md](TASKS.md)** —— 任务清单：尚未完成的工作、优先级与已知问题。

## 硬性约定

- 应用名 **NNU Helper**，包名 `io.github.xinya28.Nh`，Kotlin + Jetpack Compose，UI 统一使用 compose-miuix-ui + XMillet 移植框架。
- 构建：`./gradlew --no-daemon :app:assembleDebug`（JDK 21、Android SDK compileSdk 37）。
- **密钥不入库**：签名盐值与 UWC 协议固定口令通过本地 `secrets.properties`（已被 `.gitignore` 排除）或同名环境变量在构建期注入 `BuildConfig`，不要写回源码、文档或提交。
- **全部 UI 统一使用 Miuix + XMillet 框架**：
  - 主题入口为 `CampusHelperTheme(themeState = ...)`（`ui/theme/XMilletTheme.kt`），颜色取 `MiuixTheme.colorScheme`，文字取 `MiuixTheme.textStyles`；模糊档位统一读 `LocalBlurMode`，弹出菜单材质读 `LocalPopupMaterial`。
  - 控件直接用 Miuix 原生组件（`Button` / `TextButton` / `IconButton` / `TextField` / `Switch` / `Checkbox` / `RadioButton` / `Card` / `BasicComponent` / `ArrowPreference` / `SwitchPreference` / `OverlayDropdownPreference` / `SmallTitle` 等）；通用能力用 `ui/util`（`GlassBars`、`BlurExt`、`PopupMenus`、`TopLayer`、`DualPane` 等）与 `ui/component`（`BottomBarMiuix`、`FloatingBottomBar`、`MiuixWidgets`、`MiuixSettings`、`FoldablePreferenceCard`、`ProgressiveDialogLayout`、`ColorPickerSheetMiuix`、`liquid`、`effect` 等）。
  - **禁止恢复**已被删除的 `ui/components/` 目录与 `Style*` 薄封装（`StyledControls`、`StyledCard`、`UiStyle`、`UiStyleTokens`、`StyleBackdrop`、`StyledBars`）；**不要引入 Material 3 UI 控件**（`material3` 依赖仅保留 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 取壁纸主色）。
  - 只有 Miuix 确实无对应组件时才允许 Foundation 原语最小封装，并在代码注释写明 “miuix 无对应组件” 及原因。
  - 新页面遵循同样结构：`BlurredBar + MilletTopAppBar + contentScrolledSignal`，弹出层走 `TopLayerHost` / `LocalPopupMenuBackdrop` 约定；每个主 Tab 独立 `MiuixScrollBehavior`。
- **外观设置持久化**：全部通过 `UiThemeState`（`ui/theme/UiPrefsKeys.kt` 的 `ui_*` 键，存于 `campus_helper_prefs`），不要另起旧的 `appearance` / 布尔外观键；旧键迁移规则在 `AppearanceUpgradeRules.kt`。主题设置页在 `ui/screen/ThemeSettingsScreen.kt`。
- **设置页结构**（`ui/screens/SettingsScreen.kt`，XMillet 风格）：外观分组（折叠的「外观与主题」含深色模式下拉 +「个性化与主题」入口）+ 通用分组（账号信息、通知、隐私与权限）+ 更多分组（其他、调试、关于）。功能放进各自二级页；账号信息使用独立页面，不要复用 OOBE。
- **遵守 HANDOFF「踩过的坑」**：模糊顶栏不得进入 `layerBackdrop` / `popupBackdrop` 录制范围（RenderThread 递归崩溃）；切换预测性返回需 `Activity.recreate()`；默认底栏为 Miuix 玻璃（1），注意旧默认值一次性迁移；宽屏侧栏默认值区分新装与升级；`MiuixScrollBehavior` 每 Tab 独立；`OverlayDialog` 真机不显示，确认弹层用 `GlassBottomSheet` / `MiuixConfirmDialog` 或页内遮罩。
- 不要提交 `*NOTES.md`、`local.properties`、`toolchain.env`、`secrets.properties`、任何 token / 密钥 / 账号信息；不要在 remote URL 里带 token。
- **发布规范**：Release 正文保持简洁明了，必须包含简洁「更新内容」并附每个 APK 的 SHA-256 校验值；正式 Release 可同时包含 release 与 debug 包（debug 标注测试包），不稳定开发分支构建的产物走 `prerelease`；资产命名 `Nh-<versionName>-<commit短号7>-release.apk` / `Nh-<versionName>-<commit短号7>-debug.apk`；流程见 `.github/workflows/release.yml` 与 `.github/scripts/release-notes.sh`。
- **日志**：必须保留 `LogRedactor` 脱敏与调试页导出 / 分享前安全提示；新增日志入口必须走 `AppLogger`，不得绕过脱敏落敏感日志。
- 改动后至少构建一次；界面改动要在设备上验证并看 `logcat -b crash` 与 `dumpsys gfxinfo`。
- 不要删除或修改其它应用的数据目录；不要改系统级设置而不恢复（详见 HANDOFF 的「踩过的坑」）。
- 应用以 **GPL-3.0-only** 发布（见 `LICENSE`）；新增代码/资源须保持 GPL-3.0 兼容，移植第三方代码要确认许可证并保留署名。
- 文档（README / HANDOFF / TASKS 等）保持简洁、脱敏，只描述校园助手核心功能；不要出现与核心功能无关的内容。新结论写进 HANDOFF.md / TASKS.md，不要只留在 `*NOTES.md`。
- 不要在文档或提交信息中写入真实学号、姓名、Cookie、token、设备型号等个人或设备信息。
- **提交信息统一使用中文**（`git commit -m "中文说明"`），不要用英文 commit message。
