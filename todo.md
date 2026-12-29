# 待办清单（todo.md）

> 跨 Agent 协作共用清单。所有 Agent 开始工作前先读取本文件；需要做的工作先写到这里，再在 `dev` 分支实现、验证、推送并构建 pre，完成后勾选并补充简短进展。
> 详细背景与代码地图见 [HANDOFF.md](HANDOFF.md)，硬性约定见 [AGENTS.md](AGENTS.md)。

## 协作流程（所有 Agent 必须遵守）

- 只在 `dev` 分支上修改、提交、推送（`git push origin dev`）；不要直接改 `main`，稳定后再合并到 `main`。
- 所有待办先写入本文件 `todo.md`，再开始实现；跨文件/跨 Agent 的任务在条目下写清负责范围与状态，避免重复或冲突。
- 推送 `dev` 后构建 pre：在 `dev` 分支触发 `Build Release APK` 工作流（workflow_dispatch，tag 用当前版本号），自动发布下一版 `vX.Y.Z-pre-dev` prerelease；不要手工创建 `main` 正式 Release。
- 提交信息统一使用中文；不要把密钥、Token、账号、Cookie 写入仓库。

## 本轮反馈（已完成）

- [x] **修复切换 Tab 过程中底栏变透明**
  - 根因：主壳根 backdrop 只在 `page == pagerState.settledPage` 的页面内容上挂 `layerBackdrop` 录制；`PagerState.settledPage` 在滚动中返回出发页（停稳页状态），切页动画/手势拖动全程只有出发页在录制；出发页滑走后底栏按偏移坐标采样其已移出的录制内容，采不到有效像素导致玻璃背景透明、只剩图标与选中指示器。
  - 修复：新增 `LocalBackdropActive`，按 `page == pagerState.currentPage`（当前最近可见页）驱动 `ActiveBackdropHost` 录制（Dashboard/Settings/Schedule/Components 同步接入）；`LocalScreenActive` 仍按停稳页驱动副作用/语义/滚动复位。切页过半时录制源切到目标页，两侧页面各有完整录制，底栏采样连续不透明。
  - 验证：debug 构建安装；虚拟屏执行 Tab 切换并抓取动画中间帧，底栏毛玻璃胶囊与选中指示器均正常显示、不再透明；停稳后各 Tab 页面显示正常。

- [x] **修复 OOBE 顶部与底部模糊消失**
  - 根因：`dbb5de0` 把 `BgEffectBackground` 提升到步骤切换外常驻后，`guideBackdrop` 的 `layerBackdrop` 只挂在背景绘制层（不含页面内容）上；顶栏渐进模糊与底部 `OobeBottomBar` 只能采样到平滑渐变，文字/卡片内容不再被模糊。
  - 修复：引导页每页在内容区（顶部标题 Column + LazyColumn，不含顶栏和底部操作区）挂本地 `rememberLayerBackdrop`，不透明预填底色取引导背景平均色调 `guideTint`（防双影并统一色调）；顶栏与 `OobeBottomBar` 保持在录制范围之外正常采样；`BgEffectBackground` 光效继续跨步骤常驻。
  - 验证：debug 构建安装；虚拟屏从开发者选项重放引导进入隐私/免责步骤并滚动，截图确认顶部渐进模糊与底部操作区模糊均恢复，滚动内容在顶栏/底栏下呈磨砂模糊、按钮与文字可读。

- [x] **主页「当前课程」卡片与上下课倒计时**
  - 标题「今日课程」改为「当前课程」；副标题按当前时间显示倒计时：正在上课显示「距下课xx时xx分xx秒」，否则有当天下一门课时显示该课程并显示「距上课xx时xx分xx秒」；当天无后续课程时显示「当前无课」且不显示倒计时。
  - 按课程起止节次覆盖区间判断（课内跨节次间休仍算上课）；倒计时在卡片叶子按秒刷新，Dashboard 根 ticker 改为 1 秒，不触发整页重组；中英文文案同步更新。
  - 验证：debug 构建并安装到真机；首页截图与 uiautomator 确认标题「当前课程」、高数上「距下课00时09分12秒」，随后再次读取为「距下课00时09分02秒」，倒计时每秒递减正常。

- [x] **主页「用水码」副标题改版（此前暂停未做）**
  - 有码时副标题改为 `剩xx次·xxhxxmxxs`（次数取 `usableTimes`，含 0；剩余时间按 `expireAtMillis` 向上取整到秒并每秒刷新，过期显示「已过期」，无次数信息时仅显示时间/已过期）；移除不再使用的 `home_water_valid_until` 资源。
  - 验证：首页截图/ uiautomator 显示「剩28次·80h04m57s」，3 秒后递减正常。

- [x] **主页信息行图标与版本文案调整**
  - 设备型号改用手机图标（`MyDevice`），副标题追加架构与安卓版本：`设备名 (arm64-v8a · Android 17)`。
  - 接口配置改用小芯片图标（`Processor`）。
  - 主页「关于 Nh」小字与关于页 Logo 下小字统一显示 `版本号-versionCode-debug/rc`（debug 包 `-debug`、release 包 `-rc`，当前 `0.4.0-5-debug`）。
  - 验证：虚拟屏首页与关于页截图确认图标、设备副标题、版本小字均正确。

- [x] **主页右滑校园码卡片体验优化**
  - 触发阈值从 110dp 降到 72dp（有效距离），并使用橡皮筋阻尼（起步 1:1 跟手、越往后阻力渐增、渐近 184dp 上限）替代固定 0.6 阻尼，手感更跟手不干涩；约 126dp 手指右滑即可触发。
  - 拉出卡片时增加背景模糊层：随拖动进度渐显的 `milletMiuixBlurEffect`（无 backdrop/关闭模糊时退化为半透明遮罩）；预览层移到根 backdrop 录制范围外避免自采样。
  - 验证：虚拟屏拖动中途截图可见背景模糊与半透明卡片预览；较短拖动不误触发，较长拖动松开后正常弹出校园码弹层。

- [x] **组件二级页退出后不保留上次滚动位置**
  - 组件子页访问后常驻组合导致列表滚动位置与顶栏折叠状态保留；新增 `ui/util/ScrollReset.kt`（`ResetScrollOnInactive` / `ScrollBehavior.resetToTop`），在页面失活时记下待复位标记、重新进入时滚回顶部并复位顶栏状态。
  - 接入校园卡（LazyColumn + 未配置列表）、宿舍电表（主滚动）、用水码（LazyListState）、校园 VPN（LazyListState）四个组件子页；退出再进入均从顶部开始且顶栏恢复展开。
  - 验证：debug 构建安装，虚拟屏 VPN 页下滑后返回组件分类再进入，页面回到顶部、顶栏大标题展开正常。

- [x] **旧 Release 按新规则重做 + 规则推送仓库**
  - 将新 release 规则（workflow / release-notes.sh / AGENTS / BUILD / HANDOFF / TASKS）同步推送到 `main` 分支；`dev` 同步修正发布规范中旧描述。
  - 旧正式 Release 全部按新规则重做标题、资产名与正文：`v1.1.0` → 标题 `1.1.0-2`、`v1.1.0+build.3` → `1.1.0+build.3-2`、`v1.1.0+build.4` → `1.1.0+build.4-2`；资产统一为 `Nh_android_arm64_2.apk`，并删除 build.4 的 debug 包；正文改为 ClassIsland 风格（Emoji 子标题、校验和与下载链接表、已通过测试平台）。

- [x] **Release 标题、资产命名与正文格式调整**
  - 标题统一 `版本号-versionCode`（当前 `0.4.0-5`）；预发布资产 `Nh_android_arm64_<versionCode>_release.apk` / `Nh_android_arm64_<versionCode>_debug.apk`，正式 Release 仅 `Nh_android_arm64_<versionCode>.apk` 且不放 debug 包。
  - 正文格式参照 ClassIsland releases：预发布 `> [!caution]` 警告块、Emoji 子标题（`## 🚀 新增功能与优化` / `## 🐛 Bug 修复` 等）、条目 `- 【模块】...`、文末 `## 校验和与下载链接`（文件名 + SHA-256 表格）与 `## 已通过测试平台`；RELEASE_NOTES.md 已按新格式重写。

- [x] **预发布 Release 不累积历史文件**
  - 问题：`-pre-dev` 预发布每次构建追加新 APK，`v0.3.1-pre-dev` 累积 12 个资产。
  - 修复：workflow 发布前的 prerelease 步骤先删除同 tag 旧 release 与旧 tag 再上传，只保留本次 release+debug 两个 APK；清理旧的 `v0.3.1-pre-dev` prerelease；文档同步说明。

- [x] **版本号推进并发布 pre**：版本号按功能更新升次版本：`0.3.1` → `0.4.0`（versionCode 5，误发 0.3.2 已撤销），更新 AGENTS/HANDOFF/TASKS/BUILD/工作流示例与 RELEASE_NOTES，推送 `dev` 并触发 `v0.4.0-pre-dev` prerelease 构建。

- [x] **组件二级页不能触发外层主 Tab 切换**
  - 根因：组件子页内左右滑动时内层页面不消费横向手势，外层 MainPage `HorizontalPager` 会把手势当成主 Tab 切换（如 VPN 页左滑切到课表、右滑切到主页）。
  - 修复：`MainPage` 在组件二级页/选宿舍全屏页（`hideBottomBar`）时设置 `HorizontalPager(userScrollEnabled = false)`；分类列表根页仍可左右滑动切主 Tab，主页卡片跳转组件子页等程序化跳页不受影响。
  - 验证：虚拟屏 VPN、用水码子页左右滑动均停留在原页；返回分类列表后底栏恢复、左右滑动可正常切换主 Tab；主页点击用水码卡片仍能正确进入组件-用水码子页。
- [x] **校园 VPN 页面无法下滑**
  - 根因：VpnScreen 嵌入组件 Tab 时自行新建了孤儿 `MiuixScrollBehavior`，其嵌套滚动在顶栏未绑定高度的情况下持续消费上滑手势，导致 LazyColumn 无法滚动且顶栏不折叠。
  - 修复：`VpnScreen` 新增 `scrollBehavior` 参数，嵌入时复用 `ComponentsScreen` 的 `vpnScrollBehavior`（独立页保留本地 fallback）；已验证上下滑动与顶栏折叠正常。

- [x] **VPN 无法登录 + 密码输入安全**
  - 根因：`auth_psw.js` 非 MITM（Android）路径提交原始图形验证码作为 `svpn_rand_code`，旧代码错误提交 md5；已改为提交原始验证码并补齐 Referer、Accept-Language 与 psw_config 响应头 TWFID 更新，密码 RSA 加密流程保持。
  - 门户密码与二次认证密码改用 Compose `BasicSecureTextField`（`KeyboardType.Password`、关闭自动纠错、系统密码遮蔽/禁止复制剪切，圆角卡片外观与 Miuix 一致）；保留保存密码/自动登录；独立 VPN 页启用防截屏。
  - 验证：debug 构建安装虚拟屏，VPN 页面截图确认安全密码框样式、保存密码/自动登录与页面顺序正常。
- [x] **安全全面检查与修复**
  - release 关闭 WebView 调试；统一安全 WebSettings（禁用文件/内容/跨源访问、收紧混合内容为兼容模式、启用 Safe Browsing）；弹窗 WebView 同步安全设置；删除含 token/账号/页面正文的诊断日志并脱敏 console/错误日志。
  - AppLogger 先脱敏再输出 logcat，release 仅 WARN+；LogRedactor 扩展 njnu.edu.cn/202.119.107.126 URL 整段打码；FileProvider 仅暴露 cache/exports；新增 `data_extraction_rules.xml` 禁用云备份与设备迁移。
  - 生物验证真正生效：新增 `security/BiometricGate.kt`，冷启动与后台回前台验证（BiometricPrompt 或锁屏凭据），未通过时遮挡内容、拦截触摸/返回、隐藏底层无障碍语义并防截屏；首次组合已处理 ON_RESUME 晚到场景。
  - 验证：debug 构建安装启动正常，logcat crash 无新增；既有明文域名策略与临时文件共享路径经核对保留。
- [x] **性能与图形性能检查与优化**
  - `AboutScreen` 去掉根作用域逐像素滚动状态读取，阈值读取收窄到顶栏绘制层并 remember 静态列表，解决滚动时整页重组。
  - `AppStrings` 缓存本地化 Context 并在 Activity 重建/配置变化时失效，避免高频系统 LocaleManager 查询。
  - `AppLogger` 无订阅时不复制 600 条快照；文件写入改单线程批量队列；`DebugScreen` 首次进入同步缓冲；Dashboard 60 秒检查跟随 STARTED 生命周期；主 Tab/组件子页活跃态读取收窄到 `ActiveBackdropHost` 薄壳，避免切页停稳整页重组。
  - 验证：合并后 debug 构建成功，冷启动/虚拟屏首页正常，`logcat -b crash` 无异常。
- [x] **背景模糊设计回退**
  - 回到 `f13fb46^` 时的模糊实现：`BlurredBar` 恢复简单 `Box + textureBlur` 均匀毛玻璃（删除 32dp smootherstep 渐隐尾部和 UniformBarBlur）；`GlassTopAppBar` 恢复默认 `BandOverhang`（移除 ProgressiveBandOverhang 32dp），保留 `LocalRootBackdrop` 等既有性能优化与 OOBE 底部遮罩。
  - 验证：构建成功；设置页等顶栏/页面显示正常。
- [x] **弹出菜单玻璃材质透明度调整**
  - `PopupMenus` 新增共享玻璃 visuals：保留 60dp 模糊、描边与阴影，着色层 alpha 缩放到 0.45、动态取色蒙层 SrcOver alpha 降至 0.42，顶栏弹出菜单与设置下拉统一更透更朦胧；纯色档不变。
  - 验证：虚拟屏设置页语言下拉截图确认面板半透明、背景朦胧透出且文字可读。
- [x] **仓库文档与应用内免责/隐私内容校对**
  - 修正通知权限/提醒描述（当前仅校园 VPN 运行状态通知；课程/电费提醒为预留仅保存偏好）、补充 VPN 保存密码与退出登录范围、补齐明文域名/系统 CA/VPN TOFU 证书说明、补全隐私数据处理范围与校园卡明文快照说明；统一「账号」口径。
  - 更新 HANDOFF/AGENTS/TASKS/README/BUILD 到当前四组设置、隐私/权限分级、通知折叠卡片、组件动画/隐藏底栏、下拉刷新+右滑二维码、VPN 保存密码、生物验证门禁、安全加固与性能优化现状；修正 HANDOFF 生物验证门禁描述。
  - 验证：debug 构建资源解析通过；虚拟屏设置页/组件页显示正常。

## 进行中

- [ ] **冷启动刚加载完时，组件二级页返回上一级未回到来源入口**
  - 现象：应用刚加载完（首次启动/冷启动）从组件二级页面返回上一级时，不能正确返回到来源入口（如从主页卡片跳转进入的组件子页，返回应回主页），而是回退到组件分类页面。
  - 排查方向：检查 `MainPage` 中 `componentSelection` 的保存/恢复（`rememberSaveable`）与来源追踪逻辑，冷启动首帧/恢复状态时来源入口未记录或 `page` 初始化导致按默认路径返回组件页；需要区分直接进入组件 Tab 与从主页卡片跳转进入的场景，返回时按来源入口退回。

- [ ] **用水码页面增加「重新申请用水码」按钮**
  - 需求：用水码页添加一个按钮，允许用户重新申请（重新获取/领取）用水码，替代或补充现有的获取入口；文案与二次确认流程待确认，中英文文案同步。

- [ ] **校园 VPN 无法连接：排查接口并取消文档中的已完成勾选**
  - 现象：门户登录已登录，但「连接校园 VPN」出错，提示 `连接失败：Read timed out`。
  - 文档：在相关文档（README、HANDOFF、TASKS 等，含所有分支）中把校园 VPN 这一项的勾去掉，标记为未完成/未做。
  - 排查：逆向 `com.sangfor.vpn.client.phone` 或查找桑怀 VPN（Sangfor EasyConnect）相关资料，核对学校 VPN 地址 `https://vpn.nnu.edu.cn` 的连接流程与接口，检查现有实现是否存在接口/隧道协议问题并修复。

- [ ] **主页用水码倒计时改为时分秒格式**
  - 需求：主页用水码卡片副标题当前显示 `剩28次·79h54m13s`（h/m/s 英文缩写），改为中文时分秒格式，与当前课程倒计时一致：`剩28次·79时54分13秒`（`xx时xx分xx秒`，两位补零，小时超 99 自然三位）；修改 `formatWaterCountdown` 的格式串并同步中英文资源/说明。

- [ ] **主页右划校园码手势与弹层体验修复**
  - 阻尼太松：当前右划跟手阻尼偏轻、手感不实，需要调紧阻尼（更沉的手感、合适的最大位移与回弹曲线）。
  - 卡片背景模糊缺失：右划拉出预览卡片时卡片/背景没有正确的背景模糊效果，需要确认 `HomeSwipeQrPreview` 的 backdrop 模糊生效（与根 backdrop 录制范围、采样源匹配）。
  - 拉出与弹层位置割裂：预览卡片从左侧拉出，弹层直接居中弹出导致位置对不上；弹层应直接从左侧滑出/展开到中间，与拉出位置连续衔接。
  - 未拉出时预览不要实时二维码：没有拉出来弹窗时不应显示实时二维码，只显示二维码图标占位。
  - 触发阈值提前：卡片拉出一半时就触发弹出（调整当前 72dp 阈值/判定逻辑）。

- [ ] **压缩主页当前课程与用水码卡片高度**
  - 需求：主页并排的「当前课程」「用水码」两张 `DataSummaryCard` 当前固定高 128dp，下方空白偏多，需要压缩卡片高度（如降低 `SummaryCardHeight` / 调整内部间距与字号），同时保持两卡等高且内容完整可读。

- [ ] **修复组件二级页返回上一级时滚动回顶过快问题**
  - 需求：从组件二级页返回分类列表时，滚动恢复/回顶部（`ResetScrollOnInactive` 相关）显得过快、生硬；需要改为在返回过渡完成后再复位或采用更平滑的复位时机/方式，避免返回过程中内容位置突兀跳动；具体表现需结合返回预测手势一起验证。

- [ ] **检查并修复所有界面的返回预测手势适配**
  - 需求：当前组件二级页（`ComponentsScreen` 的 `ComponentBackHandler`）使用旧 `androidx.activity.compose.BackHandler`，未接入预测性返回进度动画；需全面检查所有使用 `BackHandler` / 返回处理的位置（组件二级页 ↔ 分类列表、主 Tab 返回主页、选宿舍 Picker、独立与嵌入子页、设置二级页、通知与确认弹窗、OOBE 步骤返回、生物验证拦截等），统一适配 Android 14+ 预测性返回手势（跟手进度预览、松手提交/取消回弹），并验证 `ui_predictive_back=true` 时各界面返回行为正常。

- [ ] **通知类型弹窗改为语言选择式可选弹窗**
  - 需求：通知设置里的「通知类型」不再使用当前的自定义单选+取消/确定弹窗，改为选语言那种 `MilletDropdownPreference` 可选列表弹窗（普通 / 安卓原生实时通知），选中即保存偏好并更新摘要。

- [ ] **电量低提醒阈值改为滑条并改用「度电」单位**
  - 需求：阈值从原来的百分比下拉改为 Miuix `SliderPreference` 滑条；滑条右上角显示数字（单位「度」），点击数字弹出输入界面输入准确整数（限制合理范围，如 0–100 度）；阈值含义改为多少度电提醒（`剩余 xx 度时提醒`），不再使用百分比；中英文文案同步。

- [ ] **debug 与 release 使用不同包名**
  - 需求：debug 包的包名与 release 包名不同，避免两个版本互相覆盖安装；计划在 `app/build.gradle.kts` 为 debug buildType 设置 `applicationIdSuffix = ".debug"`（release 保持 `io.github.xinya28.Nh`），并核对 FileProvider authority、权限/快捷方式、Manifest 组件与代码中硬编码包名等引用；后续确认方案后再实施。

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
