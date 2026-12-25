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
- [ ] **`WaterCodeController` 轮询节拍**：现在是每 1 秒 `delay(1000)` 并在循环里调 `ApiConfigStore.resolve()`。放宽到 3–5 秒或用缓存标志减少分配；另外 `WaterCodeScreen` 关闭时会 `stop()` 循环，主页卡片展示时自动刷新循环被停——需确认是否在主页也保持刷新。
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
- [x] 关于页仿 XMillet 重做：渐变背景、系统与环境、开源代码许可、开源地址、隐私说明子页
- [x] 电费选宿舍改为 Miuix 下拉逐级选择（校区 → 园区 → 片区 → 楼栋 → 楼层 → 房间，拼音排序）
- [x] 启动动画：Nh 元素方块展开为 NNU Helper 字标
- [x] 仓库脱敏：签名盐值与 UWC 协议固定口令移出源码，改由本地 `secrets.properties` 构建期注入 `BuildConfig`
- [x] OOBE 重构：首次启动不播 Splash、隐私/统一认证 5 秒阅读倒计时、上一步/下一步、平滑步骤转场、设置完成「开始体验」、统一认证页内登录/跳过；OOBE 不提供界面样式选择
- [x] 个性化/外观页仿 KernelSU 重做：浅/深色预览卡 + 跟随系统/Monet 开关 + 界面样式；右上角 ? 说明弹层与行内小问号展开
