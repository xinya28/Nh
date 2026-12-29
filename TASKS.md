# 任务清单（TASKS）

> 状态截至当前提交。`[ ]` 未完成，`[x]` 已完成。完成后请勾选并更新本文件。
> 背景与代码位置见 [HANDOFF.md](HANDOFF.md)。

## 待完成（按优先级）

### 高

- [ ] **真机端到端验证（需真实账号，未全验）**
  - [ ] 课表：WebView 统一认证登录 → 拉取本学期课表 → 周次切换/缓存/退出登录
  - [ ] 校园卡：统一认证 SSO → 余额、卡片信息、最近交易
  - [ ] 用水码：查询与倒计时；`createRanCode` 会扣当日次数，仅在手动触发时验证一次
  - 说明：代码已完成并通过虚拟屏验证，真实账号链路未端到端跑通。
- [ ] **校园 VPN 隧道**：L3IP 隧道连接未完成（`Read timed out`），见下方已完成中的说明；dev 修复待验证。
- [ ] **电费桌面小组件**：桌面长按添加验证。
- [ ] **电费选宿舍逐级查询真实接口验证**：公寓 → 区/宿舍楼 → 宿舍楼 → 层（或单元）→ 宿舍号级联与保存（需校园网环境）。
- [ ] **release 构建**（部分完成）
  - [x] 开启 R8 代码压缩与资源缩减（`proguard-rules.pro`），关闭 `DEBUGGABLE`；体积 18.5MB → 2.2MB，虚拟屏核心功能验证通过
  - [ ] 配置正式发布签名（目前仍为 debug keystore）
  - [ ] 版本号策略（递增 `versionCode` / `versionName`）与关闭调试日志

### 中

- [ ] **Baseline Profile**：生成 `assets/dexopt/baseline.prof`，缩短冷启动与首屏。
- [ ] **浅色/深色全面复核**：普通手机布局下走查新设置页、主题设置页、关于页、OOBE、电费选宿舍下拉（不测试平板/折叠屏/阔屏）。

### 低 / 可选

- [ ] 抽出 `ui/page/MainPage.kt`（主壳逻辑目前在 `ui/HomeScreen.kt`，`ui/page/` 为空）。
- [ ] `ElectricEndpoint.projects()` 每次解析 `projectsJson`，可加一次性缓存。
- [ ] `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 当前为本机路径 `file:/opt/downloads/gradle-9.9.4-bin.zip`；换机器/CI 需官方 https 地址。
- [ ] 小组件「列表不显示」旧结论已过时，若复现请以当前实现重新排查并补文档。

## 已完成（关键里程碑）

- [x] 引导流程：Startup → 免责声明 → 隐私与协议 → 权限获取 → 统一认证登录 → 完成（无读秒）；权限按项点击后申请，桌面快捷方式经 MIUI 权限编辑页（AppOps 10017），ON_RESUME 刷新。
- [x] 课表：换课/停课/补课解析与自动调整、未排节次课程、整学期拉取、课程名自定义与还原、课程详情底部面板；会话 Cookie 回写、静默续保与过期分类。
- [x] 校园卡统一认证 SSO；用水码查询修复与 5s 轮询（跟随前后台、配置缓存）。
- [x] 电费：选宿舍 Miuix 逐级下拉、多宿舍管理、桌面小组件。
- [x] 安全：Keystore 加密存储、禁备份、明文白名单、防截屏、敏感剪贴板标记、日志脱敏（`LogRedactor` + `AppLogger`）。
- [x] 发布：`.github/workflows/release.yml` + `release-notes.sh`，标题 `版本号-versionCode`，预发布资产 `Nh_android_arm64_<versionCode>_{release,debug}.apk`、正式仅 `Nh_android_arm64_<versionCode>.apk`，正文参照 ClassIsland 格式；发布签名（本地/CI 可选，缺失回退 debug）、版本号 0.4.0（versionCode 5）、release 保留诊断日志导出收尾完成。
- [x] UI/交互整体移植 XMillet（主题系统与 `ui_*` 迁移、三档底栏与液态玻璃、模糊/菜单材质、取色定制、返回动画与预测性返回、玻璃顶栏与 `TopLayerHost`、OOBE/关于页光效、设置页重写、主题设置页）；删除旧 `ui/components/` 与 `Style*` 薄封装。
- [x] 仓库脱敏：签名盐值与 UWC 口令移出源码，改由本地 `secrets.properties` 注入 `BuildConfig`；提交信息统一中文。
- [x] 其他：调试页、启动动画（Nh → NNU Helper）、首页卡片与自动刷新、关于页及子页、GPL-3.0 开源许可与 README。
- [ ] **校园 VPN**：主分支当前 L3IP 隧道连接失败（门户登录后连接提示 `Read timed out`，未完成）；dev 分支已修复为 32 字节 SessionId（`L3IP`+28×0）+ TLS 1.1 RC4-SHA，待真机验证后合入。
