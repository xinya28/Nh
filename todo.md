# 待办清单（todo.md）

> 跨 Agent 协作共用清单。所有 Agent 开始工作前先读取本文件；需要做的工作先写到这里，再在 `dev` 分支实现、验证、推送并构建 pre，完成后勾选并补充简短进展。
> 详细背景与代码地图见 [HANDOFF.md](HANDOFF.md)，硬性约定见 [AGENTS.md](AGENTS.md)。

## 协作流程（所有 Agent 必须遵守）

- 只在 `dev` 分支上修改、提交、推送（`git push origin dev`）；不要直接改 `main`，稳定后再合并到 `main`。
- 所有待办先写入本文件 `todo.md`，再开始实现；跨文件/跨 Agent 的任务在条目下写清负责范围与状态，避免重复或冲突。
- 推送 `dev` 后构建 pre：在 `dev` 分支触发 `Build Release APK` 工作流（workflow_dispatch，tag 用当前版本号），自动发布下一版 `vX.Y.Z-pre-dev` prerelease；不要手工创建 `main` 正式 Release。
- 提交信息统一使用中文；不要把密钥、Token、账号、Cookie 写入仓库。

## 待完成（本轮反馈）

- [ ] **VPN 无法登录 + 密码输入安全**
  - 修复 VPN 门户登录失败（对照 auth_psw.js 非 MITM 路径核对 `svpn_rand_code` 等参数与流程）。
  - VPN 密码与二次认证密码输入框改为真正面向密码的安全输入（禁止输入法学习/联想/复制粘贴），保留「保存密码 / 自动登录」。
- [ ] **安全全面检查与修复**
  - 审计并修复 WebView 调试开关、FileProvider 暴露范围、明文流量域名范围、备份策略、日志脱敏、证书校验/固定、组件导出、生物验证是否真正生效等安全问题。
- [ ] **性能与图形性能检查与优化**
  - 审计当前主线程/组合/绘制/模糊与离屏录制开销，落地安全的图形性能与处理器性能优化。
- [ ] **背景模糊设计回退**
  - 回退到此前用户反馈「边缘感强、过渡不自然」时的模糊设计（更早于 f5558a9 的回滚），移除后续加的顶栏 32dp 渐隐尾部/自绘渐变模糊，恢复 Miuix 默认渐进模糊与均匀毛玻璃；保留既有性能优化。
- [ ] **弹出菜单玻璃材质透明度调整**
  - 「弹出菜单材质 → 玻璃」进一步调透并保持朦胧模糊玻璃感（顶栏菜单与设置下拉统一），纯色档不变。
- [ ] **仓库文档与应用内免责/隐私内容校对**
  - 检查仓库文档（AGENTS/HANDOFF/TASKS/README/BUILD 等）与 README 功能描述是否过时。
  - 检查并修正应用内免责声明、隐私与协议、隐私说明、权限说明、设置摘要等与实际实现不符或错误之处；统一「账号」口径（禁止「学号」）。

## 进行中

- 暂无。

## 已完成（上一轮截图需求）

- [x] **性能：启动速度与首启切页卡顿**
  - `ApiConfigStore.bind` 改为句柄同步 + 后台线程加载/迁移/Keystore 解密（StateFlow 驱动 UI，`NhApp.onCreate` 提前启动）；`AppLogger` 等级读取与 `LogRedactor` 降开销；`ScheduleController` 首轮保活延后 2.5s；`WaterCodeController` 配置同步移入 IO；Dashboard `casUser` 异步读取。
  - `MainPage` 预热改为空闲感知（600ms 起始、切页暂停、帧耗时检测、每页 450ms 间隔）；移除 `showRail=false` 时的无效侧栏状态机与 prefs 写回。
  - 新增 `LocalRootBackdrop` 复用主壳 backdrop，主 Tab 页活跃时才录制，消除页内整屏重复 `layerBackdrop`；`ComponentsScreen` 子页按需懒组合 + 访问后常驻，降低首次切入与预热组合耗时。
  - 验证：debug 构建安装虚拟屏，冷启动 `am start -W` 约 0.95–1.02s；首启后切换主 Tab 前几次长帧/掉帧下降（gfxinfo 初测 p99 450–500ms → 约 93–200ms，janky 5–12% → 0–1.2%），`logcat -b crash` 无异常。
- [x] **统一身份登录后自动获取校园卡信息**
  - 修复 `CardController.loginWithWebToken` 并发标志/accNum 回退导致未刷新问题：登录会话建立后重置 loading/refreshing 并强制 `refresh(force = true)` 等待校园卡快照拉取；`AccountScreen` 成功反馈基于刷新结果，保持返回来源页逻辑。
- [x] **校园卡余额缓存与更新时间**
  - `CardStore` 增加明文缓存快照（`campus_card_cache_prefs`）与 `has_session` 标记，`CardController` 启动首帧从缓存 hydrate 再后台刷新；退出/过期清理。首页余额显示 `¥xx · 截至 MM-dd HH:mm`，校园卡页时间格式同步含日期。
  - 验证：冷启动首页直接显示缓存余额与「截至 12-29 02:39」，不等待服务端响应。
- [x] **用水码页面改进**
  - 水码数字更大加粗（自适应最多 56sp），数字与信息拆分两张卡片；修复 embedded 子页倒计时每秒实时走动；新增「剩余有效时长」「剩余可用次数」两条 Miuix `LinearProgressIndicator` 进度条；按钮按 Miuix 规范对齐（主按钮全宽、次级两列等宽 48dp/16dp 圆角）。中英文文案同步。
  - 验证：截图比对倒计时每秒递减（15:23:24 → 15:23:21），进度条与按钮布局正常。
- [x] **校园 VPN 页面改进**
  - 页面顺序改为第一项 VPN 手动开关、第二项门户登录；新增「保存密码」「自动登录」开关（密码 SecurePrefs 加密保存；自动登录仅自动提交门户登录，不自动连接 VPN；图形验证码仍需手动输入）。补充服务器证书/指纹说明文案，修正内网 IP 字符串转义。保留指纹展示/重置、Radius、真实连接流程。
  - 验证：页面截图确认顺序与开关/说明正常；构建通过。
- [x] **隐私与权限页面分级**
  - 顶栏加入「隐私 / 权限」分段切换，默认「隐私」；隐私声明移入隐私分级，权限分级展示已声明权限与系统设置组；保留权限申请、系统设置跳转与 ON_RESUME 刷新。
  - 验证：默认隐私页与切换权限页截图正常。
- [x] **设置页重排与生物验证**
  - 分组改为 账号 → 通用 → 数据与隐私 → 高级；「其他」改名「高级」；数据与隐私包含生物验证、隐私与权限、清除缓存。新增 `BiometricSettingsScreen`（系统生物/锁屏验证后启用，持久化 biometric_enabled）并接入 MainPage 路由。
  - 图标更新：生物验证=指纹、个性化=刷子、语言=地球、清除缓存=垃圾桶、开发者选项=扳手/工具；新增 `AppSymbol.Biometric/Brush/Language/ClearCache/Developer` 与 `XMilletIcons.Brush/Globe`。
  - 验证：设置页与生物验证页截图正常，构建通过。
- [x] **通知设置改进**
  - 顶部新增「通知类型」行与居中弹窗（普通 / 安卓原生实时通知），持久化 `settings_extras_prefs.notification_type` 并即时更新 summary；组件通知改为可折叠 `FoldablePreferenceCard`（宿舍电表、课程表），保留原开关/阈值持久化。
  - 验证：通知类型弹窗与折叠卡片截图正常。
- [x] **电表图标改为小闪电**
  - `AppSymbol.Electricity` 改为 `XMilletIcons.ProcessBolt` 小闪电；`ElectricitySettings` 改为绿色超椭圆 + 白色小闪电 `HyperosSettingsElectricity`；首页/通知/组件入口图标统一。
  - 验证：主页与组件页截图确认闪电图标生效。
- [x] **组件页二级页面交互**
  - `ComponentsScreen` 增加分类列表 ↔ 二级页 spring 转场（列表左移淡出、二级页右侧滑入；支持返回反向动画、reduceMotion 降级）；进入组件二级页隐藏 BottomBar/NavigationRail 并调整底部安全区 padding，返回恢复；4 个子页按需懒组合 + 访问后常驻。
  - 验证：组件二级页截图无底栏；代码动画与返回链路检查通过。
- [x] **主页手势调整**
  - 移除向下拉显示二维码，恢复 Miuix `PullToRefresh` 下拉刷新（`refreshHomeData(force=true)`）；二维码改为右滑水平手势（识别后在 Initial pass 消费，不依赖列表顶部），拖动滑出卡片预览，超过 110dp 阈值提示松手并打开校园码弹层，未达阈值回弹。
  - 验证：虚拟屏 `input swipe` 右滑成功弹出校园码卡片；下拉刷新代码路径与构建通过。

## 已完成（协作与基础）

- [x] 建立仓库接管与协作说明（本文件、AGENTS.md、HANDOFF.md、TASKS.md、README）
- [x] 推送 `dev` 并在 `dev` 触发 pre 构建（prerelease `v0.3.1-pre-dev`）
