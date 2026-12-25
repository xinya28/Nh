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
- [ ] **电费选宿舍逐级查询真实接口验证**：校区 → 园区 → 片区 → 楼栋 → 楼层 → 房间 的接口级联与保存（需能访问校园网接口的网络环境）。
- [ ] **release 构建**：配置签名（`signingConfigs`）、开启 R8/混淆（保留反射与序列化类）、关闭 `DEBUGGABLE` 与调试日志、递增 `versionCode` / `versionName`。目前只产出 debug 自签名包。

### 中

- [ ] **Baseline Profile**：生成 `assets/dexopt/baseline.prof`，缩短冷启动与首屏。
- [ ] **`WaterCodeController` 轮询节拍**：已放宽到 5 秒并缓存配置（不再每秒 resolve）；`WaterCodeScreen` 关闭时会 `stop()` 循环、主页卡片展示时自动刷新循环被停——需确认是否在主页也保持刷新。
- [ ] **二级页 `LayerBackdrop` 共用采样源**：设置 / 关于 / 用水码等二级页各自录制一份整屏 backdrop，如低端机滚动掉帧，可共用全应用一份（需处理 NavDisplay 转场重录时机）。
- [ ] **Miuix 样式切 Tab 首帧**：仍有 miuix glass 库内部 ~20 ms 重组（Material 样式已降到 max 17.5 ms、Janky <1%）。
- [ ] **浅色 / Material 样式复核**：新改的关于页、启动动画、设置二级页与选宿舍下拉，需在浅色与 Material 样式下各走一遍。

### 低 / 可选

- [ ] `ElectricEndpoint.projects()` 每次解析 `projectsJson`，可加一次性缓存。
- [ ] `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 当前是本机路径 `file:/opt/downloads/gradle-9.9.4-bin.zip`；换机器 / CI 需要官方 https 地址。
- [ ] README / HANDOFF 随代码改动同步更新。
- [ ] 小组件旧结论（小米云端 allowlist 与本地 provider 不合并）已过时，若再遇到“列表不显示”请以当前实现为准重新排查并补文档。

## 已完成（近期关键里程碑）

- [x] 双样式 UI：Miuix（玻璃顶底栏）与 Material 3（纯 M3 组件，无玻璃 / 模糊开销）
- [x] 切页动画优化：Material 样式切 Tab Janky <1%、Missed Vsync 0；Miuix 每 Tab 独立顶栏跟随 Pager
- [x] 主页 / 校园卡 / 电费 / 课表 / 设置 / 外观 / 用水码 / OOBE 页面精修与 millet 风格照搬
- [x] 课表页照 Nexio 课程表风格重做（周视图 7 列网格、节次时间、课程卡片、周次切换）
- [x] 校园卡登录改走统一认证 SSO，修复统一认证 WebView 无法加载
- [x] 安全加固：Keystore 加密存储、禁备份、明文域名白名单、防截屏、剪贴板敏感标记
- [x] 电费小组件、电费选宿舍层级页面、用水码查询修复
- [x] 改名 NNU Helper、周期表 Nh 图标、GPL-3.0 开源许可、README（ClassIsland 风格，含 DeepSeek 徽章）、交接文档
- [x] 设置页二级化：仅保留 账号信息 / 个性化 / 通知 / 隐私与权限 / 其他 / 关于 六个入口；新增独立账号信息页（不复用 OOBE）
- [x] 关于页直接照搬 XMillet AboutScreenMiuix：BGEffect 动态背景 + Logo Blend + 折叠头部 + GlassCard + 系统与环境 / 开源代码许可 / 开源地址 / 隐私说明子页
- [x] 电费选宿舍改为 Miuix 下拉逐级选择（校区 → 园区 → 片区 → 楼栋 → 楼层 → 房间，拼音排序）
- [x] 启动动画：Nh 元素方块展开为 NNU Helper 字标
- [x] 仓库脱敏：签名盐值与 UWC 协议固定口令移出源码，改由本地 `secrets.properties` 构建期注入 `BuildConfig`
- [x] OOBE 重构：首次启动不播 Splash、隐私/统一认证 5 秒阅读倒计时、平滑步骤转场、统一认证页内登录/跳过；去掉左上角返回箭头，底部改「上一步｜下一步」同一行、跳过独占上一行；OOBE 不提供界面样式选择
- [x] 个性化/外观页仿 KernelSU 重做：浅/深色预览卡 + 跟随系统/Monet 开关 + 界面风格下拉栏（Miuix/Material）；右上角 ? 说明弹层与行内小问号展开
- [x] Miuix Switch 修复：未开启轨道用 Miuix 原生 secondary（浅灰 #E6E6E6 / 深灰 #505050），开启才用 primary 蓝色
- [x] 用水码修复：`secrets.properties` 改 UTF-8 读取（原 ISO-8859-1 把中文 merchantKey 读成乱码导致「签名不匹配」）；用水码按 8 位分两组显示（前 4 + 后 4）
- [x] 全局动画巡检与性能：OOBE 转场进度延迟到 graphicsLayer 绘制阶段（不再逐帧整页重组）、动画缩放监听实时生效、课表刷新旋转响应减弱动效、刷新文案改纯淡入淡出、电费列表高度动画走统一 token、BGEffect 流光降至 30fps；`WaterCodeController` 轮询 5s + 配置缓存

## 2026-12-26 追加
- [x] 调试页：设置新增「调试」入口（日志等级 关闭/错误/警告/信息/调试/详细、导出日志到 下载/NNUHelper、分享日志、清空日志、最近日志与系统信息）；AppLogger 环形缓冲 + 滚动文件 + 崩溃捕获；关键日志接入（MainActivity / WaterCode / 网络诊断 / WebView 认证）
- [x] 启动首屏底色跟随设置（按 appearance 选择 Light/Dark/System 窗口主题，不再固定白屏）
- [x] 从设置重新进入的 OOBE 可随时退出（「退出引导」按钮 / 返回键），退出后保持已引导状态
- [x] Miuix 浅色可读性：Miuix 样式直接使用 Miuix 默认浅色/深色色板（照 XMillet），不再覆盖自定义色板；次要按钮与标签改用 secondaryVariant/onSecondaryVariant
- [x] GitHub Release：`.github/workflows/release.yml`（tag v* 或手动触发，JDK 21 + Android SDK + Gradle 官方分发，读取仓库 Secrets 注入固定口令，发布签名为 debug 签名）

- [x] 仓库说明：提交信息统一使用中文（AGENTS.md / HANDOFF.md / README.md）；README 新增「引用」表（XMillet / KernelSU / Miuix / Nexio 课程表 / ClassIsland / HyperCeiler / InstallerX-Revived / njnu-app-api），「致谢」仅保留仓库名与贡献；关于页「参考项目」同步补充
- [x] 修复 README 顶部 language 徽章（原 Jetpack_Compose 写法被 shields.io 判为 404），改为 `Kotlin & Compose`
- [x] 关于页动画：主界面 Logo / 标题 / 卡片 / 页脚错峰淡入上移，关于子页切换改为方向感知滑动 + 淡入淡出（遵守减弱动效）
- [x] 移除「网络模式」与「网络诊断」功能（设置「其他」页、主页信息行、调试入口与相关代码）；删除旧校园 VPN 引导页，将「自建校园 VPN」更名「校园 VPN」并按 Miuix 范式重排界面；修复门户 HTTPS 自签证书 TrustAnchor 报错（与隧道共用 TOFU 证书固定）、L3IP 帧 ipRev 偏移、登录失败提示被验证码刷新覆盖与密码明文显示
- [x] UI 统一 compose-miuix-ui：移除 Material 3 第二套样式（Material3Theme、M3 控件分支、material3 依赖与外观页界面风格选择），`Style*` 薄封装全部直通 Miuix 组件；列表信息行/交易行/调试信息行/电费已存房间行改为 `BasicComponent`，主页电费与用水码卡改用 `StyledCard(onClick)`，课表周切换与顶栏圆按钮改为 Miuix `IconButton`，OOBE 退出按钮改为 Miuix `Button`，删去手写 pressFeedbackClickable；仅在 miuix 无对应组件处保留最小 Foundation 封装并注释说明；AGENTS/HANDOFF 写入 Miuix 硬性规范
- [x] 关于页二级页面（开源代码许可 / 开源地址 / 隐私说明）改为 HomeRoute 独立路由，使用与设置二级页相同的 NavDisplay 转场与侧滑返回动画（原页内 AnimatedContent 无系统导航动画）
- [x] 首页自动刷新 + UI 按 Miuix 规范重做：`CardController` / `ScheduleController` 改为进程级共享单例（首页与对应 Tab 状态实时同步），新增 `ensureFresh`（校园卡 10 分钟 TTL、课表 12 小时 TTL、15 秒最小间隔）；首页首次进入 / 回到前台 / 每 60 秒检查 `refreshHomeData`（含电费 `refreshIfStale`、用水码循环），并接入 Miuix `PullToRefresh` 下拉刷新；用电/课表缓存写入后经 SharedPreferences 监听即时刷新首页与电费页。首页改用标准 Miuix 卡片：StatusHeroCard + DataSummaryCard×2 + Card/ArrowPreference（电费、用水码）+ Card/BasicComponent（统一认证、接口配置、今日课程、版本），移除手写的电费/用水码大卡片与信息分组卡
