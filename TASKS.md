# 任务清单（TASKS）

> **跨 Agent 协作统一使用 [todo.md](todo.md)**：需要做的工作先写入 `todo.md`，再在 `dev` 分支实现、推送并构建 pre（prerelease）；本文件保留历史里程碑记录。
> 状态截至当前提交。`[ ]` 未完成，`[x]` 已完成。完成后请勾选并更新本文件。
> 背景与代码位置见 [HANDOFF.md](HANDOFF.md)。

## 待完成（按优先级）

### 高

- [x] **电费选宿舍逐级查询真实接口验证**：公寓 → 区/宿舍楼 → 宿舍楼 → 层（或单元）→ 宿舍号级联与保存（真机校园网实测：仙林学生公寓 → 东区 → 1号宿舍楼 → 1层 → 101，查询到 136.06 度并在重启后保留；已删除测试房间恢复原状态）。
- [x] **release 构建**
  - [x] 开启 R8 代码压缩与资源缩减（`proguard-rules.pro`），关闭 `DEBUGGABLE`；体积 18.5MB → 2.2MB，虚拟屏核心功能验证通过
  - [x] 正式发布签名：本地 `keystore.properties` / `NH_RELEASE_*` 环境变量配置与缺失回退 debug 签名完成
  - [x] 在 GitHub 仓库配置签名 Secrets（RELEASE_KEYSTORE_BASE64 / RELEASE_KEYSTORE_PASSWORD / RELEASE_KEY_ALIAS / RELEASE_KEY_PASSWORD）：release 包使用发布密钥 `release.keystore` 签名，debug 包保持 debug 签名
  - [x] 固定 debug 签名：仓库根目录入库标准公开 `debug.keystore`（alias `androiddebugkey`），`signingConfigs.debug` 显式指向它，CI 与本地 debug APK 签名一致（证书 SHA-256 `5D:5D:38:B7:35:2F:29:F6:34:A5:AC:5C:81:1E:E7:C4:9F:61:A7:3D:04:C0:F4:58:A7:47:6E:11:0B:97:E2:7C`），可互相覆盖安装
  - [x] 版本号策略：当前 0.7.0（versionCode 19），发版递增 versionCode 与 versionName
  - [x] release 隐藏调试入口，保留诊断日志导出与日志输出

### 中

- [ ] **Baseline Profile**：生成 `assets/dexopt/baseline.prof`，缩短冷启动与首屏。

## 已完成（关键里程碑）

- [x] 应用内更新通道：稳定版 / 预发布双通道、GitHub Releases 源直连 + 多镜像回退、自动下载安装 / 仅提示 / 禁用三种方式、启动静默检查（6 小时节流）、下载后包名/版本/签名校验与系统安装器调起；入口在关于页与设置页「更新设置」，版本 0.7.0（versionCode 19）。
- [x] 电费桌面小组件：真机桌面添加验证通过。
- [x] 重构：抽出 `ui/page/MainPage.kt` 主壳、`ElectricEndpoint.projects()` 一次解析缓存、wrapper `distributionUrl` 改官方 https。
- [x] 真机端到端验证（真实账号）：课表（统一认证登录 → 整学期课表 → 周次切换/缓存/退出登录）、校园卡（SSO → 余额、卡片信息、最近交易）、用水码（查询与倒计时）。
- [x] 浅色/深色全面复核：普通手机布局下走查各页面，暂未发现问题（不测试平板/折叠屏/阔屏）。
- [x] 引导流程：Startup → 免责声明 → 隐私与协议 → 权限获取 → 完成（无读秒，无登录步骤；统一认证登录统一在「设置 → 账号 → 账号信息」，首次登录时由 `AuthLoginNoticeDialog` 展示登录说明）；权限按项点击后申请，桌面快捷方式经 MIUI 权限编辑页（AppOps 10017），ON_RESUME 刷新。
- [x] 课表：换课/停课/补课解析与自动调整、未排节次课程、整学期拉取、课程名自定义与还原、课程详情底部面板；会话 Cookie 回写、静默续保与过期分类。
- [x] 校园卡统一认证 SSO；用水码查询修复与 5s 轮询（跟随前后台、配置缓存）。
- [x] 电费：选宿舍 Miuix 逐级下拉、多宿舍管理、桌面小组件。
- [x] 安全：Keystore 加密存储、禁备份、明文白名单、防截屏、敏感剪贴板标记、日志脱敏（`LogRedactor` + `AppLogger`）。
- [x] 发布：`.github/workflows/release.yml` + `release-notes.sh`，标题 `版本号-versionCode`，按 ABI 分流（`arm64-v8a`、`armeabi-v7a`），预发布资产 `Nh_<versionCode>_android_<abi>_{release,debug}.apk`、正式仅 `Nh_<versionCode>_android_<abi>.apk`，正文参照 ClassIsland 格式；发布签名（本地/CI 可选，缺失回退 debug）、版本号 0.7.0（versionCode 19）、release 保留诊断日志导出收尾完成。
- [x] UI/交互整体移植 XMillet（主题系统与 `ui_*` 迁移、三档底栏与液态玻璃、模糊/菜单材质、取色定制、返回动画与预测性返回、玻璃顶栏与 `TopLayerHost`、OOBE/关于页光效、设置页重写、主题设置页）；删除旧 `ui/components/` 与 `Style*` 薄封装。
- [x] 仓库脱敏：签名盐值与 UWC 口令移出源码，改由本地 `secrets.properties` 注入 `BuildConfig`；提交信息统一中文。
- [ ] 校园 VPN：门户登录（图形验证码 / Radius 二次认证）、保存密码与自动登录（Keystore 加密）、自签名证书 TOFU 指纹固定与重置已完成；`CampusVpnService` 的 L3IP 隧道已修复为 32 字节 SessionId（`L3IP`+28×0）+ TLS 1.1 TLS_RSA_WITH_RC4_128_SHA，建 tun 前预解析服务器地址避免 DNS 死锁，tx 流仅转发本次分配 IP 的 IPv4 包（过滤 tun 的 IPv6/底层源地址杂包，避免服务端关闭 tx）；tun DNS 为校内 DNS 列表（202.119.104.10 / 202.119.104.12 / 210.29.128.2，支持多 DNS 与分线路由 /32 路由）；默认分流（`routeAll=false`）只把校内网段（含 202.119.0.0/16、210.29.0.0/16）路由进隧道，其余走物理网络；DNS 查询不走隧道，直接经非 VPN 直连网络走 TCP DNS：校内域名只由校内 DNS 解析（失败返回 SERVFAIL，不让公网 DNS 抢答）、校外域名只查公网 DNS（`DnsForwarder.kt`）；真实账号端到端上网体验待用户真机验证。
- [x] 设置与隐私：设置页重排为账号 / 通用 / 数据与隐私 / 高级四组；生物验证功能已暂时隐藏（SettingsScreen 与 CampusHelperApp 开关控制，代码与路由保留可恢复）；隐私与权限页分「隐私 / 权限」两分级（默认隐私）；通知设置页新增通知类型弹窗与可折叠组件通知（课程 / 电费提醒推送待实现）。
- [x] 首页与组件交互：首页恢复 `PullToRefresh` 下拉刷新与右滑拉出校园码；组件分类页与二级页 spring 转场、子页按需懒组合且访问后常驻、二级页隐藏底栏；校园卡余额快照缓存与登录后自动刷新。
- [x] 性能优化：异步配置加载、`LocalRootBackdrop` 复用主壳 backdrop、空闲感知预热与组件子页懒组合等（见 HANDOFF）。
- [x] 其他：校园 VPN 页、调试页、首页卡片与自动刷新、关于页及子页、GPL-3.0 开源许可与 README。
- [x] 多语言：应用内语言切换（跟随系统 \/ 简体中文 \/ English），全应用用户可见文案迁移字符串资源并完成英文翻译（`strings_*.xml`、`raw-en\/api_prompt.txt`）。
