# 给 AI 智能体 / 新协作者的入口

进入本仓库先读两份文档：

1. **[HANDOFF.md](HANDOFF.md)** —— 交接手册：项目概览、代码地图、架构、构建安装、验证方法、踩过的坑。
2. **[TASKS.md](TASKS.md)** —— 任务清单：尚未完成的工作、优先级与已知问题。

## 硬性约定

- 应用名 **NNU Helper**，包名 `io.github.xinya28.nnuhelper`，Kotlin + Jetpack Compose（Miuix 与 Material 3 双样式）。
- 构建：`./gradlew --no-daemon :app:assembleDebug`（JDK 21、Android SDK compileSdk 37）。
- **密钥不入库**：签名盐值与 UWC 协议固定口令通过本地 `secrets.properties`（已被 `.gitignore` 排除）或同名环境变量在构建期注入 `BuildConfig`，不要写回源码、文档或提交。
- 新界面必须使用样式感知封装（`ui/components/StyledControls.kt` 的 `Style*`、`ui/theme/StyledCard.kt` 的 `StyledCard`），不要直接使用裸 Miuix 组件或裸 M3 组件，否则另一套样式会坏。
- 设置页顶页只保留六个入口：账号信息、个性化、通知、隐私与权限、其他、关于；功能放进各自二级页。账号信息使用独立页面，不要复用 OOBE。
- 不要提交 `*NOTES.md`、`local.properties`、`toolchain.env`、`secrets.properties`、任何 token / 密钥 / 账号信息；不要在 remote URL 里带 token。
- 改动后至少构建一次；界面改动要在设备上验证并看 `logcat -b crash` 与 `dumpsys gfxinfo`。
- 不要删除或修改其它应用的数据目录；不要改系统级设置而不恢复（详见 HANDOFF 的「踩过的坑」）。
- 应用以 **GPL-3.0-only** 发布（见 `LICENSE`）；新增代码/资源须保持 GPL-3.0 兼容，移植第三方代码要确认许可证并保留署名。
- 文档（README / HANDOFF / TASKS 等）保持简洁、脱敏，只描述校园助手核心功能；不要出现与核心功能无关的内容。新结论写进 HANDOFF.md / TASKS.md，不要只留在 `*NOTES.md`。
- 不要在文档或提交信息中写入真实学号、姓名、Cookie、token、设备型号等个人或设备信息。
- **提交信息统一使用中文**（`git commit -m "中文说明"`），不要用英文 commit message。
