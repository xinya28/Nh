# 任务清单（TASKS）

> 状态截至当前提交。`[ ]` 未完成，`[x]` 已完成。完成后请勾选并更新本文件。
> 背景与代码位置见 [HANDOFF.md](HANDOFF.md)。

## 待完成（按优先级）

### 高

- [ ] **真机端到端验证（需要真实账号，目前未全验）**
  - [ ] 课表：WebView 统一认证登录 → 拉取本学期课表 → 周次切换 / 缓存 / 退出登录
  - [ ] 校园卡：统一认证 SSO 登录 → 余额、卡片信息、最近交易
  - [ ] 用水码：查询与水码倒计时；`createRanCode` 会扣当日次数，只在手动触发时验证一次
  - 说明：代码已完成并通过虚拟屏验证，但真实账号链路未端到端跑通。
- [ ] **电费桌面小组件实际添加到桌面验证**：桌面长按 → 小部件 → NNU Helper → 电费。
- [ ] **电费选宿舍逐级查询真实接口验证**：公寓 → 区（仙林：东区/西区/南区/北区/新北区/博士楼区/青教公寓）/ 宿舍楼（随园）→ 宿舍楼 → 层（部分楼栋为单元）→ 宿舍号 的接口级联与保存（需能访问校园网接口的网络环境）。
- [ ] **release 构建**（已部分完成）
  - [x] 开启 R8 代码压缩与资源缩减（`isMinifyEnabled = true`、`isShrinkResources = true`，规则见 `app/proguard-rules.pro`），关闭 `DEBUGGABLE`；release APK 体积 18.5MB → 2.2MB，虚拟屏核心功能验证通过
  - [ ] 配置正式发布签名（`signingConfigs`，目前仍沿用 debug keystore 签名）
  - [ ] 版本号策略（递增 `versionCode` / `versionName`）与关闭调试日志

### 中

- [x] **玻璃交互真机复核**：设置页「深色模式」下拉、主题页「悬浮底栏样式」下拉和课表顶栏「更多」玻璃菜单已在浅色 / 深色下真机复核通过（玻璃底板／模糊正常，选项切换与恢复跟随系统生效）；宽屏设置双栏、横屏旋转后的返回栈与双栏布局已真机验证通过，宽屏／旋转设置已恢复默认。补充竖屏虚拟屏（1156×2510）复核（2026-12-26）：干净启动停在主页，「校园卡」「电费」两 Tab 浅色渲染正常（无错位／空白／崩溃）；返回栈正常——设置 → 关于 → BACK 回到设置页，再 BACK 回到进入设置前的来源 Tab（从主页进入回主页，从电费进入回电费，未直接退出或白屏）；`logcat -d -b crash` 为空、无 `FATAL EXCEPTION`。
- [ ] **Baseline Profile**：生成 `assets/dexopt/baseline.prof`，缩短冷启动与首屏。
- [x] **`WaterCodeController` 轮询节拍**：已放宽到 5 秒并缓存配置（不再每秒 resolve）；轮询跟随 App 前后台——`MainActivity.onStart()` 调 `start()`、`onStop()` 调 `stop()`，页面内调用保持幂等，主页前台继续自动刷新，后台停止轮询但保留状态缓存。
- [x] **切 Tab 首帧性能**：已用 `dumpsys gfxinfo` 复测（虚拟屏，浅/深色切 4 Tab 两轮）：Janky frames 0.05%、Missed Vsync 0、P50 9ms / P90 14ms / P95 16ms / P99 36ms，对比基线（Janky <1%、Missed Vsync 0）未退化。
- [ ] **浅色 / 深色与宽屏全面复核**：新设置页、主题设置页、关于页、OOBE、电费选宿舍下拉在浅色 / 深色、窄屏 / 宽屏各走一遍。

### 低 / 可选

- [ ] 可选：抽出 `ui/page/MainPage.kt`（主壳逻辑目前在 `ui/HomeScreen.kt`，`ui/page/` 为空）。
- [ ] `ElectricEndpoint.projects()` 每次解析 `projectsJson`，可加一次性缓存。
- [ ] `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 当前是本机路径 `file:/opt/downloads/gradle-9.9.4-bin.zip`；换机器 / CI 需要官方 https 地址。
- [ ] 小组件旧结论（小米云端 allowlist 与本地 provider 不合并）已过时，若再遇到“列表不显示”请以当前实现为准重新排查并补文档。

## 已完成（关键里程碑）

### 课表换课与自定义（2026-12-26）

- [x] 换课/停课/补课：新增 `xsdkkc.do`（`wdkbxq` 模块「我的调课」）解析 `ScheduleChange`（TKLXDM 01 换课 / 02 停课 / 03 补课），`ScheduleAdjuster.adjustCourses()` 自动从原周次移除并添加新安排、合并同课程周次；顶部「换课通知（8）」可展开查看，课程卡片按调整后周次显示
- [x] 未排节次课程：新增 `xswpkc.do` 解析 `ScheduleUnscheduled`，课表顶部「未排节次课程（2）」可展开显示（`4-18周 1005009115 提高英语(1)导学 -- 刘华`）
- [x] 整学期课表拉取修复：`xscxkb.do` 改为不传 SKZC 拉整学期（为空再回退带当前周），避免只返回当前周课程导致换周/换课匹配缺课
- [x] 课程名称自定义与还原：`ScheduleNameStore`（`schedule_name_prefs`，按 `term|stableKey` 存）支持重命名/还原默认名，重启后保留、不随登出清除；颜色改用 stableKey 不随改名变化
- [x] 课程详情改用 Miuix 底部面板 + 滑入/淡入与展开动画，字段含时间/地点/教师/周次/课程编号，空地点不再显示「地点：null」；验证浅色真机通过
- [x] 解析清洗：`JASMC`/`SKJS` 的 `"null"` 清洗为空、完全重复行去重、教师字段去掉 `/工号` 后缀；`ScheduleEndpoint` 新增 `changePath`/`unscheduledPath` 并加入一次性迁移

### 发布与日志脱敏（2026-12-26）

- [x] 发布工作流改造（`.github/workflows/release.yml`）：新资产命名 `Nh-<versionName>-<commit短号7>-release.apk` / `Nh-<versionName>-<commit短号7>-debug.apk`，Release 正文由 `.github/scripts/release-notes.sh` 生成（上一 tag..HEAD 提交，简洁更新内容 + SHA-256 + 简短安装提示）；正式 Release 同时含 release 与 debug 包，不稳定开发分支构建走 prerelease（tag `<TAG>-pre`，`prerelease: true`）
- [x] 日志脱敏与安全提示：新增 `debug/LogRedactor.kt`（`AppLogger` 写缓冲 / 文件 / 导出前统一脱敏），调试页顶部安全提示卡 + 导出 / 分享前确认弹层，真机验证通过

### 权限引导真机复核（2026-12-26）

- [x] 真机走通 OOBE「系统权限」步骤：通知运行时权限弹窗（POST_NOTIFICATIONS）授权；桌面快捷方式走 MIUI 权限编辑页 →「其他权限」→「桌面快捷方式」→「始终允许」（AppOps 10017 = allow）。从系统页返回后 OOBE 行状态、完成摘要与设置页「待授权项 0 项」均随 ON_RESUME 刷新，`logcat -b crash` 无输出
- [x] 去掉「直达 OtherPermissionsActivity」的无效尝试：该 Activity 受 signature 级 `SYSTEM_PERMISSION_DECLARE` 保护，第三方 App 只能经 `miui.intent.action.APP_PERM_EDITOR` 进入应用权限页再由用户点「其他权限」

### XMillet UI 与交互移植（2026-12-26）

- [x] 整体移植 XMillet UI 框架与交互逻辑：主题系统（`XMilletTheme.kt` / `UiThemeState` / `ui_*` 键 / 旧 appearance 迁移）、三档悬浮底栏（经典 / Miuix 玻璃 / iOS 液态玻璃）、液态玻璃组件（`ui/component/liquid/`）、宽屏侧栏（≥600dp）、设置 master-detail 双栏、模糊三档（关闭 / 高斯 / 渐进）、弹出菜单材质两档（玻璃 / 纯色）、取色定制（Monet + 16 预设色 + HSV 色盘 + 10 调色板风格 + Spec2021/2025 + AMOLED 纯黑）、返回动画三档与退出方向、预测性返回/横移返回、玻璃顶栏与 `TopLayerHost`/`popupBackdrop`、OOBE 与关于页光效背景（GlowBackground / BgEffectBackground）
- [x] 主题设置页按 XMillet `ThemeSettingsScreenMiuix` 适配为 `ui/screen/ThemeSettingsScreen.kt`，`AppearanceScreen` 作为旧入口转发
- [x] 全部屏幕迁移到新组件包 `ui/component` / `ui/util` / `ui/theme`，删除整个旧 `ui/components/` 与 `ui/theme/{StyledCard,UiStyle,UiStyleTokens,StyleBackdrop,StyledBars}.kt`；`Style*` 薄封装全部改为直接调用 Miuix 控件，`StyledCard` → Miuix `Card`
- [x] 默认底栏修正为 Miuix 玻璃（1），并加一次性迁移回收旧错误默认落盘值；宽屏侧栏默认值按新装 / 旧升级分别解析
- [x] 设置页按 `SettingsScreenMiuix` 重写（外观分组折叠 + 深色模式下拉 + 个性化与主题入口；通用 / 更多分组保留账号信息、通知、隐私与权限、其他、调试、关于）
- [x] 宽屏设置双栏（master-detail）、主 Tab 顶栏 / 侧栏让位与 `popupBackdrop` 采样层接线
- [x] 预测性返回切换后重建 Activity，清理过时注释
- [x] 文档同步：README / HANDOFF / TASKS / AGENTS 更新到 XMillet 重构后的现状

### 早期里程碑

- [x] 主页 / 校园卡 / 电费 / 课表 / 设置 / 外观 / 用水码 / OOBE 页面精修与 millet 风格照搬
- [x] 课表页照 Nexio 课程表风格重做（周视图 7 列网格、节次时间、课程卡片、周次切换）
- [x] 校园卡登录改走统一认证 SSO，修复统一认证 WebView 无法加载
- [x] 安全加固：Keystore 加密存储、禁备份、明文域名白名单、防截屏、剪贴板敏感标记
- [x] 电费小组件、电费选宿舍层级页面、用水码查询修复
- [x] 改名 NNU Helper、周期表 Nh 图标、GPL-3.0 开源许可、README（ClassIsland 风格，含 DeepSeek 徽章）、交接文档
- [x] 设置页二级化：账号信息 / 个性化 / 通知 / 隐私与权限 / 其他 / 关于；独立账号信息页（不复用 OOBE）
- [x] 关于页照搬 XMillet AboutScreenMiuix：BGEffect 动态背景 + Logo Blend + 折叠头部 + GlassCard + 子页
- [x] 电费选宿舍改为 Miuix 下拉逐级选择（公寓 → 区/宿舍楼 → 宿舍楼 → 层 → 宿舍号，拼音排序）
- [x] 启动动画：Nh 元素方块展开为 NNU Helper 字标
- [x] 仓库脱敏：签名盐值与 UWC 协议固定口令移出源码，改由本地 `secrets.properties` 构建期注入 `BuildConfig`
- [x] OOBE 重构：首次启动不播 Splash、隐私/统一认证 5 秒阅读倒计时、平滑步骤转场、统一认证页内登录/跳过、可退出引导
- [x] 个性化/外观页仿 KernelSU 重做：浅/深色预览卡 + 跟随系统/Monet 开关 + 右上角说明弹层与行内小问号展开
- [x] Miuix Switch 修复：未开启轨道用 Miuix 原生 secondary，开启才用 primary 蓝色
- [x] 用水码修复：`secrets.properties` 改 UTF-8 读取；用水码按 8 位分两组显示
- [x] 全局动画巡检与性能：OOBE 转场进度延迟到 graphicsLayer 绘制阶段、减弱动效、BGEffect 流光降至 30fps；`WaterCodeController` 轮询 5s + 配置缓存
- [x] 调试页：日志等级、导出 / 分享 / 清空日志、最近日志与系统信息；AppLogger 环形缓冲 + 滚动文件 + 崩溃捕获
- [x] 启动首屏底色跟随设置（按 appearance 选择窗口主题）
- [x] 从设置重新进入的 OOBE 可随时退出，退出后保持已引导状态
- [x] 浅色可读性：Miuix 样式直接使用 Miuix 默认浅色 / 深色色板
- [x] GitHub Release：`.github/workflows/release.yml`（tag v* 或手动触发，通过 Secrets 注入固定口令，debug 签名）
- [x] 仓库说明：提交信息统一中文；README「引用」表与「致谢」；修复 language 徽章
- [x] 关于页动画：错峰淡入上移、子页方向感知滑动 + 淡入淡出（遵守减弱动效）
- [x] 移除「网络模式」与「网络诊断」；新增校园 VPN 页并修复门户 HTTPS 自签证书、L3IP 帧偏移、登录失败提示与密码显示问题
- [x] UI 统一 compose-miuix-ui（已由 XMillet 移植进一步演进为当前组件体系）；关于页子页改为独立路由
- [x] 首页自动刷新 + 卡片重做：共享 Controller 单例、`ensureFresh`、前台定时刷新、Miuix `PullToRefresh`、标准卡片布局
