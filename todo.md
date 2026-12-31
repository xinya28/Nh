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

- [ ] **32 位（armeabi-v7a）版本无法正常运行：检查并适配**
  - 现象（用户补充）：32 位版本**启动后无画面、黑屏**（能装能启动但屏幕全黑，没有 UI 渲染）；目前仓库已按 ABI 拆 `productFlavor`：`arm64`（arm64-v8a）与 `arm32`（armeabi-v7a），CI 已产出 `Nh_<versionCode>_android_armeabi-v7a_{release,debug}.apk`，但实际 32 位设备/环境尚未端到端验证过）。
  - 排查方向：① 确认 32 位设备/环境的具体表现（无法安装、启动即崩溃还是功能异常）；② 检查依赖是否带 32 位原生库（当前 `app/src/main/jniLibs` 为空、依赖里 hiddenapibypass / zxing / miuix 系列是否有只含 arm64 的 .so，可用 `unzip -l` 查 APK 里 `lib/` 目录），必要时排除或替换；③ 检查 `hiddenapibypass`、`miuix-blur`、`RenderEffect`、`navigationevent`、`BiometricPrompt` 等在 32 位 / 较低 Android 版本的兼容性；④ 检查 32 位独立图标 flavor（`src/icon/arm32*` 资源引用、Manifest 组件、`applicationIdSuffix` 是否一致）；⑤ 检查 `AboutPhoneUtils` 等对 ABI 的展示（`SUPPORTED_ABIS` 在运行设备取实际值，硬编码回退 `arm64-v8a` 可改为按 Build 判断）；⑥ 检查 32 位下内存限制（Compress/大图/列表）与 `L3IP`/加密代码是否有 `Long`/指针宽度相关问题；⑦ CI 确认 arm32 构建签名与体积正常，并做 32 位真机/模拟器验证（启动、切页、模糊、二维码、VPN 等）。
  - 黑屏补充排查：优先看 32 位设备 `adb logcat`（崩溃/异常栈、Surface/RenderThread 错误、Skia/GPU 兼容、`miuix-blur`/`RenderEffect`/`graphicsLayer` 的兼容性）；检查 `MainActivity` 冷启动路径（OOBE/Splash/主题初始化、`BiometricGate`/`SecureScreen`/防截屏 FLAG_SECURE 是否在 32 位/低版本上导致黑屏、`NavigationEvent`/预测性返回隐藏 API 兼容、Compose 版本在 32 位下的渲染）；对照 64 位同设备正常、32 位黑屏差异定位。
  - 需求：32 位版本能正常安装、启动并完整使用各功能；中英文/资源/图标正确。
  - 初步排查（2027-01-01）：解包比对 arm32Release 与 arm64Release，除 `lib/armeabi-v7a|arm64-v8a/libandroidx.graphics.path.so` 与图标资源外全部一致（classes.dex、resources.arsc、AndroidManifest 均相同，功能无 ABI 分支）；当前设备 abilist 仅 arm64-v8a，`pm install` arm32 包报 `INSTALL_FAILED_NO_MATCHING_ABIS` 无法复现；Lint NewApi 检查除已按 SDK 判断的 GlowPainter/BgEffectPainter 外无未保护的 API 调用；待用户提供 32 位设备机型/Android 版本/所用 APK 与 logcat。

## 已完成（2027-01-01 第十四轮：应用内更新通道，待用户验证）

- [x] **应用内更新通道（稳定版 / 预发布、GitHub Releases + 多镜像、自动下载安装 / 仅提示 / 禁用）**
  - 需求（用户确认）：更新源用 GitHub Releases 并准备多个镜像链接；通道分稳定版（仅正式 Release）与预发布（含 prerelease）；发现新版本弹窗提示，更新方式可设自动下载安装 / 仅提示 / 禁用；关于页加「检查更新」入口并同步设置页，启动静默检查；版本升 0.7.0 / versionCode 19。
  - 实现：新增 `feature/update`（`UpdateChecker` / `UpdateController` / `UpdateInstaller` / `UpdatePrefs`）、`ui/screens/UpdateScreen.kt`、`ui/component/UpdateDialog.kt`；`AboutScreen` 加「更新」卡片（检查更新 + 更新设置入口），`SettingsScreen` 高级分组在关于前加「更新设置」入口，`MainPage` 新增 `HomeRoute.Update`，`CampusHelperApp` 启动 1.2s 后静默检查并挂载 `UpdateDialogHost()`；Manifest 加 `REQUEST_INSTALL_PACKAGES`，`file_paths.xml` 加 `updates` 缓存路径，新增中英文 `strings_update.xml`（`upd_` 前缀）。
  - 关键设计：更新源为 GitHub Releases 公开 API，直连失败依次回退 gh-proxy.org / gh-proxy.com / ghfast.top / ghproxy.net（下载地址同样支持镜像前缀）；stable 仅收正式 Release（prerelease=false 且 tag 不含 `-`），beta 含 prerelease 取 versionCode 最高；按 `BuildConfig.FLAVOR` 选 arm64-v8a / armeabi-v7a、按 `BuildConfig.DEBUG` 选 `_debug.apk` / `_release.apk` 或正式无后缀资产；下载到 `cacheDir/updates/nh-update.apk`，完成后校验包名、versionCode、签名证书 SHA-256 与当前应用一致再调起系统安装器（未授权跳「安装未知应用」授权页）；启动静默检查 6 小时节流、禁用不查、自动检查失败静默、已跳过版本仅自动检查不再提示；偏好存 `update_prefs`（channel / mode / last_auto_check_at / ignored_version_code）。
  - 验证：用真实 GitHub API 数据核对解析逻辑（stable 无正式 Release → 已是最新；beta 解出 v0.6.6-pre-dev 0.6.6/18，4 种 ABI×构建类型资产选择正确；更新说明清理掉 `> [!caution]` 警告块与校验和大表格）；本机实测 API 直连与 gh-proxy.org / gh-proxy.com 返回 200、资产直连与 gh-proxy.org / gh-proxy.com 返回 206；`./gradlew --no-daemon --offline :app:assembleArm64Release :app:assembleArm32Release :app:assembleArm64Debug :app:assembleArm32Debug` BUILD SUCCESSFUL；aapt2 确认 4 个 APK versionCode=19 / versionName=0.7.0、均含 `REQUEST_INSTALL_PACKAGES`、arm64 含 `lib/arm64-v8a`、arm32 含 `lib/armeabi-v7a`，`upd_*` 字符串资源已打包；主代理复核 `:app:assembleArm64Release :app:assembleArm32Release :app:assembleArm64Debug :app:assembleArm32Debug` BUILD SUCCESSFUL、四个 APK versionCode=19 / versionName=0.7.0、均含 `REQUEST_INSTALL_PACKAGES`、release 仍为正式证书签名、`upd_*` 资源 52 项；已安装 arm64-v8a release（0.7.0 / 19）到设备。当前 GitHub 最新为 0.6.6（18）< 当前 19，暂不会出现「发现新版本」弹窗，等后续版本发布后可验证提示/下载/安装；待用户真机验证关于页/设置页入口、更新设置页与请求流程。

## 已完成（2027-01-01 第十三轮：桌面图标字形左移居中与版本标记微调，待用户验证）

- [x] **桌面应用图标文字整体左移并居中（修正重心偏右）**
  - 原因：上一轮按「全部字形（含左上角 113）包围盒中心」缩放到 (54,54)，包含 113 导致 Nh/Nihonium/286 主文字整体偏右（Nh 中心 x≈55.85，偏右 1.85）。
  - 修改：四个 flavor 的 `ic_launcher_foreground.xml` / `ic_launcher_monochrome.xml` 全部 21 个字形子路径统一左移 1.85（只平移字形，圆角方块与版本标记不变）；平移后 Nh / Nihonium / 286 三行包围盒中心均为 x=54.00（字形整体 y 28.30–79.70、中心 54.00），113 仍按元素周期表样式居左上；pathData 数字改为空格分隔（不影响渲染）。
  - 验证：`assembleArm64Release` / `assembleArm32Release` / `assembleArm64Debug` / `assembleArm32Debug` 全部 BUILD SUCCESSFUL；aapt2 解包确认 4 个 APK 的 foreground `#ff0078d7`、`ic_launcher_background=#ffffffff`（白字）；本地预览确认字形居中、无偏右。

- [x] **桌面图标标记微调：debug 扳手靠右上角；32 位右下角斜线改为贯穿边界的长斜线并更靠右下角**
  - 扳手：debug 变体（arm64Debug / arm32Debug）子路径整体平移 (+9.5, -6)，bbox 由 x 58.15–72.57 / y 22.22–36.52 变为 x 67.65–82.07 / y 16.22–30.52，更靠右上角，仍完全位于圆角方块内（右上角圆心 (78,30)、r=18，逐点校验 0 越界）。
  - 斜线：32 位变体（arm32Release / arm32Debug）改为贯穿边界的长斜线——外缘线 x+y=176.2 与右下角弧线相交于 (95.84,80.36)–(80.36,95.84)，内缘线 x+y=172 两端交于右侧边 (96,76) 与下侧边 (76,96)，两端贴边、垂直厚度 ≈3（原短线段 x+y≈150.9–155.1 已弃用）；顶点全部落在圆角方块内，不因 evenOdd 填充产生杂色。
  - 四个 flavor 与 monochrome 同步（arm64Release 无标记；arm64Debug 扳手；arm32Release 斜线；arm32Debug 两者）。
  - 验证：aapt2 dump 确认 4 个 APK 路径长度依次 arm64Release 6648 / arm32Release 6758 / arm64Debug 6973 / arm32Debug 7083（对应标记组合），arm32 含新斜线坐标 (95.84 80.36)、debug 含新扳手坐标 (81.82 27.92)；release 签名仍为正式证书 `72fdd5f2…`；arm64-v8a release 已安装到设备（0.6.6 / 18）；本地预览确认蓝底白字、字形居中、扳手靠右上角、斜线贯穿右下角；CI run `53020175373` 已成功并更新预发布 `v0.6.6-pre-dev`（`0.6.6-18`，commit `5019367`，4 个资产）；待用户真机确认桌面图标。

- [x] **桌面图标修正：恢复 32 位右下角斜线（原贴角弧带被桌面遮罩裁掉）并向右下微移；debug 扳手向正下方微移**
  - 原因（用户反馈）：上一轮把 32 位斜线改为贴角弧带（bbox 76..96、x+y≈172–176.2），超出自适应图标桌面可见区域（约 18..90 圆角蒙版）被完全裁掉；扳手移到 y 16.22 起也被顶部遮罩轻微裁切。
  - 修改：斜线恢复为可见区域内的 45° 长斜条平行四边形（右缘 x=87.5、y=68.9/73.1，下缘 y=87.5、x=68.9/73.1，x+y≈156.4–160.6、中心 158.5），比旧可见位置（中心 153）向右下移约 2.75 且两端连到可见边界；debug 扳手整体竖直下移 +3（bbox y 16.22–30.52 → 19.22–33.52，x 不变 67.65–82.07），不再被顶部裁切、不压字形。
  - 验证：本地预览确认圆角蒙版内斜线可见且贴右下边界、扳手下移后完整；`:app:assembleArm64Release` / `:app:assembleArm32Release` / `:app:assembleArm64Debug` / `:app:assembleArm32Debug` 全部 BUILD SUCCESSFUL；aapt2 dump 确认 4 个 APK 路径长度 6648 / 6698 / 6973 / 7023（依次 arm64Release / arm32Release / arm64Debug / arm32Debug），arm32 含新斜线 `87.5 68.9`、debug 含下移后扳手坐标；release 签名仍为正式证书；arm64-v8a release 已安装到设备（0.6.6 / 18）。

## 已完成（2026-12-31 第十二轮：桌面图标改用 OOBE Logo 与版本标记，待用户验证）

- [x] **桌面应用图标改用 OOBE Logo 换色铺满，并按版本加标记（只改 launcher 图标，不动 OOBE/关于页 Logo）**
  - 图标主体直接用 OOBE 的 `ic_oobe_logo.xml`（113/Nh/Nihonium/286 镂空圆角方块路径），按 108 视口原尺寸铺满自适应图标（不再 0.62 缩放留边，避免桌面图标出现外圈边框）；圆角方块前景为蓝色 `#FF0078D7`（用户指定 rgb 0,120,215），镂空字体与版本标记透出白色背景层 `#FFFFFFFF`（用户指定字体用白色）；曾经用过的混合色 `#FF8799E9`、浅紫 `#FFB78CE5`/深紫 `#FF3B2254` 已按用户要求替换；字形（113/Nh/Nihonium/286）整体缩小到 0.85 倍并居中到 (54,54)（原包围盒中心 51.88,54.39），版本标记位置不变；
  - debug 变体图标右上角加小扳手（Material build 扳手路径，镂空显示白色字体色，14×14）；32 位 armeabi-v7a 变体图标右下角加 45° 右斜线（与字体同色 = 白色，长 20、宽 3）；标记位置略向内收（扳手 -2.5,+1.5、斜线 -2.5,-2.5），避免全尺寸铺满后被启动器圆角蒙版裁切；
  - 打包方式从 `splits.abi` 改为 productFlavor（`flavorDimensions += "abi"`：`arm64` / `arm32`，各自 `ndk.abiFilters`），通过 `androidComponents.onVariants` 为每个变体挂载 `src/icon/<variant>/res` 的 `ic_launcher_foreground.xml` / `ic_launcher_monochrome.xml`；4 个变体：`arm64Release`（基础）、`arm64Debug`（+扳手）、`arm32Release`（+斜线）、`arm32Debug`（+扳手+斜线）；`main/res` 移除 foreground/monochrome（由变体提供），`ic_oobe_logo.xml` 未改；
  - 产物路径随 flavor 变为 `app/build/outputs/apk/{arm64,arm32}/{debug,release}/app-{arm64,arm32}-{debug,release}.apk`，workflow 收集路径同步；版本 0.6.5 → 0.6.6（versionCode 17 → 18）；
  - 验证：本地 `:app:assembleArm64Release`、`:app:assembleArm32Release`、`:app:assembleDebug` 均通过（arm64Debug 含 `lib/arm64-v8a`、arm32Debug 含 `lib/armeabi-v7a`，versionCode 18 / 0.6.6）；四个 APK 的 aapt2 解包确认 foreground `#ff0078d7`、无 scale group（按 108 视口原尺寸）、`ic_launcher_background=#ffffffff`（字体白色）、monochrome 白色，路径长度区别对应各变体标记（arm64Release < arm32Release < arm64Debug < arm32Debug）；release 包 arm64/arm32 均用正式发布证书签名（`72fdd5f2…`）；字形包围盒实测缩至 x31.89..76.11 / y28.30..79.70、中心 (54.00,54.00)；本地预览 `/data/local/tmp/preview_new3.png` 确认蓝底白字、字号缩小居中；已安装 arm64-v8a release 到设备（0.6.6 / 18）；待用户确认桌面图标。

## 已完成（2026-12-30 第十一轮：修复掉登录与 CAS SSO 续期，待用户验证）

> 本轮构建：版本 `0.6.5`（versionCode 17），dev `ffb48f8`，CI run `52759368664` 成功，已更新预发布 `v0.6.5-pre-dev`（`Nh_17_android_arm64-v8a_{release,debug}.apk` / `Nh_17_android_armeabi-v7a_{release,debug}.apk` 共 4 个资产）；已覆盖安装 arm64-v8a release 包到设备（0.6.5），待用户验证。

- [x] **修复掉登录：会话过期后无法自动静默续期（CAS SSO Cookie 抓取始终为 0）**
  - 现象：用户设备应用日志显示课表会话多次 `AUTH_EXPIRED`，过期后自动静默续期走 `viaCas=true` 打开 authserver 登录页，但每次都停在认证登录页，反复出现 `ScheduleWebView: cas sso restore count=0`、`AuthWebView: cas sso cookies restored count=0` / `cas sso cookies captured count=0`；设备 `unified_auth_prefs.xml` 中根本没有 `cas_sso_cookies` 键，从未成功保存过 CAS SSO Cookie。
  - 根因 A（代码 bug）：`AuthConfig.hostOf(url)` 使用 `java.net.URI(url).host`，而配置的 `authLoginUrl` 模板含未替换的 `{service}` 花括号，`new URI(...)` 抛 `URISyntaxException: Illegal character in query` → `hostOf` 返回空串 → `CasSsoCookies.cookieUrls` 返回空列表 → `capture()`/`restore()` 恒为 0。
  - 根因 B（学校定制登录页）：设备 WebView Cookie DB 显示 authserver 域根路径的 `happyVoyage`（TGT 类 cookie）是 session cookie；学校登录页 HTML 删掉了「记住我」复选框（页面仍有 `rememberMeTip = '开启后7天内无需再次登录…'` 残留），登录 POST 不带 `rememberMe=true`，TGT 无法持久化，进程结束/过期后只能重新登录。
  - 修复：重写 `AuthConfig.hostOf` 手工解析 URL authority（不受 query 花括号影响）；`CasSsoCookies` 按根路径（`cas_sso_cookies`，如 `happyVoyage`）与 `/authserver` 子路径（新增 `cas_sso_auth_cookies`，如 `JSESSIONID`/`route`）分别加密保存与回灌，`capture` 从根 URL 与 `/authserver/login` 抓取并去重拆分，`restore` 只按对应路径补缺失 cookie；`AuthWebViewDialog` 在 auth 页 `onPageFinished` 注入隐藏字段 `rememberMe=true` 与 `rmShown=1`（幂等、仅针对密码登录表单）；`finishScheduleIfReady`、`runProbe`（combinedStage→1）、`ScheduleApi` 的 capture 均记录数量日志。
  - 验证：本地 `:app:assembleDebug` 通过；CI 构建成功并已安装 0.6.5/17；待用户真机验证——重新登录后（登录页 POST 自动带 `rememberMe=true`）`unified_auth_prefs` 应出现加密的 `cas_sso_cookies`/`cas_sso_auth_cookies`，课表会话过期时应自动静默续期、不再要求重新登录。

## 已完成（2026-12-30 第十轮：32 位适配与关于页架构显示，待用户验证）

> 本轮构建：版本 `0.6.4`（versionCode 16），dev `34248d1`，CI run `52737419222` 成功，已更新预发布 `v0.6.4-pre-dev`（`Nh_16_android_arm64-v8a_{release,debug}.apk` / `Nh_16_android_armeabi-v7a_{release,debug}.apk` 共 4 个资产）；已覆盖安装 arm64-v8a release 包到设备（0.6.4），待用户验证。

- [x] **为 32 位（armeabi-v7a）做适配**
  - 构建按 ABI 分流：`app/build.gradle.kts` 启用 `splits.abi`（`arm64-v8a`、`armeabi-v7a`，不额外生成 universal 包），每个 APK 只包含对应架构的原生库（`libandroidx.graphics.path.so` 两种架构都有）；APK 的 versionCode 仍为 16。
  - 发布工作流 `.github/workflows/release.yml` 同时收集两种架构：预发布上传 4 个资产 `Nh_<versionCode>_android_arm64-v8a_{release,debug}.apk`、`Nh_<versionCode>_android_armeabi-v7a_{release,debug}.apk`；正式 Release 上传 2 个资产 `Nh_<versionCode>_android_arm64-v8a.apk`、`Nh_<versionCode>_android_armeabi-v7a.apk`。
  - 版本 0.6.3 → 0.6.4（versionCode 15 → 16），同步 AGENTS/BUILD/HANDOFF/TASKS 文档。
  - 验证：本地 `:app:assembleDebug` 产出 `app-arm64-v8a-debug.apk`（仅 `lib/arm64-v8a`）与 `app-armeabi-v7a-debug.apk`（仅 `lib/armeabi-v7a`），两者 versionCode=16；CI 构建成功并发布 4 个预发布资产，release 包均使用正式发布证书签名、SHA-256 与正文一致；已安装 arm64-v8a release 包（primaryCpuAbi=arm64-v8a，0.6.4/16），待用户验证（含 32 位设备实机验证）。
- [x] **关于页「设备型号」显示架构**
  - `AboutScreen` 设备型号行改为显示 `设备型号 (主架构)`（新增 `stg_device_model_summary` 中英文文案，架构取 `AboutPhoneUtils.getAbi()`，与主页设备信息一致），如 `REDMI K90 (arm64-v8a)`。

## 已完成（2026-12-30 发布资产命名调整）

- [x] **Release 资产命名调整**：预发布资产为 `Nh_<versionCode>_android_arm64-v8a_release.apk` / `Nh_<versionCode>_android_arm64-v8a_debug.apk`，正式 Release 为 `Nh_<versionCode>_android_arm64-v8a.apk`（仍不放 debug 包）；架构名按 Android ABI 标准写法 `arm64-v8a` 规范化（此前为 `arm64`）。
  - 更新 `.github/workflows/release.yml` 的资产命名逻辑，以及 `AGENTS.md`、`HANDOFF.md`、`TASKS.md`、`BUILD.md` 中的发布规范。
  - 既有预发布（v0.4.0-pre-dev ～ v0.6.3-pre-dev）的资产与正文链接/校验和表已按新命名同步重命名（SHA-256 不变）。

## 已完成（2026-12-30 第九轮修复，待用户验证）

> 本轮构建：版本 `0.6.3`（versionCode 15），dev `e634d8c`，CI run `52729054119` 成功，已更新预发布 `v0.6.3-pre-dev`（资产已按新命名重命名为 `Nh_15_android_arm64-v8a_release.apk` / `Nh_15_android_arm64-v8a_debug.apk`）；已覆盖安装到设备（0.6.3），待用户验证。

- [x] **VPN 不应本地硬编码分流规则：参考 EasyConnect（深信服 SSL VPN）的做法重新设计路由与 DNS**
  - 背景（0.6.2 之后用户反馈）：本地硬编码「校内网段分流 + 域名后缀白名单」在新增域名/网段时容易遗漏；参考官方 EasyConnect 7.6.9.2103 Android 做法，改为登录后从服务端读取配置。
  - 实现：新增 `feature/vpn/VpnServerConfig.kt`（`VpnServerConfig`、`Ipv4Cidr`、`VpnServerConfigParser`、`matchesDnsFilter`）。`VpnLoginClient.fetchServerConfig()` 用普通 TLS 连接（Cookie TWFID）请求 `/por/conf.csp?type=cs` 与 `/por/rclist.csp?type=cs` 并完整读取 HTTP 正文（支持 Content-Length / chunked / Connection: close，总超时约 8s，失败返回 null 不阻塞连接）；解析器兼容元素格式（`<Rc><ips><host_from>/<host_to>`、`<Dns><dnsserver>/<filter>/<data>`）与属性格式（`<Rc host="a~b;a/24;域名;URL"/>`、`<Dns dnsserver=".." data=".."/>`），IP 范围转最小 CIDR 并排除 127.0.0.0/8，`conf.csp` 的 `iptunDns`/`iptunDnsBak` 作为 DNS 兜底。
  - `CampusVpnService` 删除 `routeAll` 分支与硬编码 `10.0.0.0/8、172.16.0.0/12、192.168.0.0/16、202.119.0.0/16、210.29.0.0/16`：改为读取 `EXTRA_ROUTES`/`EXTRA_DNS_SERVERS`/`EXTRA_DNS_FILTER`/`EXTRA_DNS_HOSTS`，按服务端 CIDR 调用 `addRoute` 并为服务端 DNS 补 `/32` 路由；未获取到服务端路由时回退全量隧道 `0.0.0.0/0` 并写日志。
  - `DnsForwarder` 删除 `CAMPUS_SUFFIXES`/`isCampusName` 硬编码白名单：改用服务端 `<Dns><filter>` 域名通配规则（`*`/`?`，空或 `*` 匹配全部）与 `<Dns><data>` 静态 hosts（A 查询本地构造应答）；命中规则走服务端下发 DNS，其余走公网 DNS，上游全失败返回 SERVFAIL。
  - `VpnScreen.connect()` 在取 ECAgent token 后调用 `fetchServerConfig()`（`runCatching` 不阻塞连接）并传入 `startIntent(config)`；版本 0.6.2 → 0.6.3（versionCode 14 → 15）。
  - 验证：`:app:assembleDebug` 构建通过；range→CIDR 算法已用官方 rclist 实际范围（1.0.1.1–223.255.255.254 等）验证覆盖精确且最小、排除 127/8；代码中已无校内网段与域名后缀硬编码残留；待用户真机验证。

## 已完成（2026-12-30 第八轮修复，待用户验证）

> 本轮构建：版本 `0.6.2`（versionCode 14），dev `a8ad568`，CI run `52716385301` 成功，已更新预发布 `v0.6.2-pre-dev`（`Nh_android_arm64_14_release.apk` / `Nh_android_arm64_14_debug.apk`）；已覆盖安装到设备（0.6.2），待用户验证。

- [x] **校园 VPN 下校内网站正常，但校外网站无法加载（疑似默认路由全量入隧道，网关不转发外网流量）**
  - 现象（0.6.1-13，用户日志 `Download/NNUHelper/nnuhelper-log-20261230-164238.txt`，16:41:50 会话）：VPN 连接成功（tun 建立 `路由=0.0.0.0/0`、tx/rx 流已建立），校内网站访问与解析正常，但校外网站无法加载；日志 16:41:52 出现「隧道 DNS 无回包，改用直连 TCP DNS 回退」。
  - 根因线索：`CampusVpnService.startTunnel` 默认 `routeAll = true` 且 `VpnScreen.connect()` 不传该参数，tun 加了默认路由 `0.0.0.0/0`——所有外网流量都进 L3IP 隧道；L3IP 网关（校园内网网关）应只路由校内网段、不 NAT 外网流量，故校外网站 TCP 无响应卡住。DNS 已通过直连回退解析（校外域名走公网 DNS、校内域名走校内 DNS），所以「解析得到但连不上」是路由问题而非 DNS 问题。
  - 修复方向：改为分流（split tunnel）——只把校内网段路由进 VPN，其余（校外）流量走物理网络默认路由。现有 `routeAll=false` 分支路由不完整：已有 10.0.0.0/8、172.16.0.0/12、192.168.0.0/16、210.29.0.0/16，**缺 202.119.0.0/16**（vpn.nnu.edu.cn 202.119.106.164、校内 DNS 202.119.104.10/12 都在此段），需补上并核对学校其它网段（如 202.112.0.0/13 等）；同时确认分流后 DNS 逻辑（校内域名走校内 DNS/隧道、校外域名走公网 DNS + 物理网络）正常工作，避免把物理网卡的 DNS 请求误送进 tunnel；也可考虑保留全量路由但把校外流量（非校内网段）用 `addDisallowedApplication` 之类方式排除。修好后验证：VPN 连上后校内网站、校外网站都能打开，DNS 正常。
  - 修复：① 默认改为分流（split tunnel）：`onStartCommand` 的 `EXTRA_ROUTE_ALL` 与 `startIntent(routeAll)` 默认均改为 `false`；`routeAll=false` 路由补齐 `202.119.0.0/16`（保留 10.0.0.0/8、172.16.0.0/12、192.168.0.0/16、210.29.0.0/16 及 DNS /32 路由，不加 202.112.0.0/13），只把校内网段路由进隧道、其余走物理网络默认路由。② DNS 不再走隧道也不等待 1.5 秒超时：L3IP 网关转发 UDP DNS 一直无回包，`txLoop` 遇到 UDP/53 查询不再写入 tx 流，改为立即派发到 DNS 线程池经非 VPN 直连网络走直连 TCP DNS（`dispatchDnsQuery` → `DnsForwarder.queryDirect`），保留按域名分流（校内域名只查校内 DNS，失败返回 SERVFAIL；校外域名只查公网 DNS）；删除隧道 DNS 等待相关死代码（`TunnelPending`、`registerTunnelQuery`、`cancelPending`、`onTunnelResponse`、`vpn_log_dns_tunnel_timeout` 等）。③ 版本号 0.6.1 → 0.6.2（versionCode 14）。
  - 验证：待用户真机验证（VPN 连上后校内网站、校外网站均可打开，DNS 解析正常、无 1.5 秒等待）。

## 已完成（2026-12-30 第七轮修复，用户反馈校外网站无法加载）

> 本轮构建：版本 `0.6.1`（versionCode 13），dev `b8389a2`，CI run `52711388795` 成功，已更新预发布 `v0.6.1-pre-dev`（`Nh_android_arm64_13_release.apk` / `Nh_android_arm64_13_debug.apk`）；已覆盖安装到设备（0.6.1）。用户反馈：校内网站访问与解析正常，校外网站无法加载。

- [x] **校园 VPN 的 DNS 走的是校外/直连网络而非校内解析，导致校内域名无法解析**
  - 根因：`txLoop` 拦截 DNS 后只走非 VPN 直连网络，`DnsForwarder` 把校内 DNS 与公网 DNS（223.5.5.5、114.114.114.114）**并发竞速**；蜂窝网络下校内 DNS 不可达，公网 DNS 先回包（校内域名得到 NXDOMAIN/错误结果），校内域名解析失败。
  - 修复：DNS 改为**优先走 VPN 隧道**——`txLoop` 把 UDP/53 查询原样写入 L3IP tx 流并在 `DnsForwarder.registerTunnelQuery` 登记，`rxLoop` 收到隧道回包先 `onTunnelResponse`（按 DNS 事务 ID + 客户端端口匹配）完成等待再照常写回 tun；仅当隧道 1.5 秒无回包才走直连 TCP DNS 回退（`dispatchDnsFallback` → `DnsForwarder.queryDirect`）：
    - 校内域名（`nnu.edu.cn` / `njnu.edu.cn` 及 `119.202.in-addr.arpa`、`29.210.in-addr.arpa` 反向域）**只允许校内 DNS 解析**，全部失败返回 SERVFAIL，**绝不发给公网 DNS**；
    - 非校内域名只查公网 `223.5.5.5` / `114.114.114.114`（顺序重试，不并发）；
    - 新增 `vpn_log_dns_tunnel_timeout` 中英文日志（每次连接只记一次）；DNS 线程池 2→4；`DnsPacket` 增加 `transactionId`/`responseKey`/`queryName`/`buildServfail`。
  - 验证：待用户真机验证（VPN 下校内域名与校外域名解析、校内网站访问）。

## 已完成（2026-12-30 第六轮检查与修复，待用户验证）

> 本轮构建：版本 `0.6.0`（versionCode 12），CI run `52645977742` 成功，已更新预发布 `v0.6.0-pre-dev`（`Nh_android_arm64_12_release.apk` / `Nh_android_arm64_12_debug.apk`）；已覆盖安装到设备（0.6.0 启动正常、无崩溃）。

- [x] **全面检查页面动画衔接并改进**
  - `DashboardScreen`：统一预览与弹层的卡片几何（同一内边距、`cardWidth=min(300.dp,maxWidth)`、同位移/缩放/透明度公式、模糊按 `maxPx` 归一化），修复松手交接跳变；弹层入退场改用 `motion.contentSpring`/`motion.hideSpring` 并尊重 `reduceMotion`。
  - `ComponentsScreen` / `MainPage` / `CampusCardScreen` / `ScheduleScreen` / `OobeScreen` / `CampusHelperApp`：检查并对齐入退场时长与曲线、scroll 复位时机；修复 Schedule 周切换程序化动画被打断后 `programmaticTarget` 残留；OOBE 步骤切换加 350ms 防连点并提前 `snapTo(0)`。
- [x] **全面检查页面跳转逻辑并改进**
  - `MainPage`：`componentSelection` 越界恢复（`not in -1..4` 回到列表页），`componentSelection` 判定全部扩到 `0..4`；`ComponentsScreen` 新索引 4 同步 `composedMask`/`lastSubPage`/标题/滚动行为/`hideBottomBar`。
  - `DashboardScreen`：弹层 `onLogin`/`onOpenApi` 判空、`closing` 防重复关闭；返回改页内统一 `PredictiveBackHandler`。
  - 其余页面检查未发现明显导航缺陷（返回来源、重复点击均已处理）。
- [x] **检查动画曲线是否符合 Miuix 规范并统一**
  - `MotionTokens.kt` 新增 `tweenMs`、`MIUIX_FADE_MS`、`miuixFadeTween`、`pageShowSpec`（folmeSpring 1/0.35）、`hideSpec`（1/0.15）、`pressSpec`（0.8/0.25）；保留 `LocalReduceMotion` 降级。
  - 清理 `MainPage`/`DashboardScreen`/`ScheduleScreen`/`OobeScreen`/`AboutScreen`/`CampusHelperApp`/`CampusCardScreen` 的自定义 spring/tween/CubicBezier 曲线。
- [x] **全面检查安全问题与性能问题并改进**
  - 安全：`VpnPrefs.account` 改 Keystore 加密（兼容旧明文）；`VpnCertPinning` 在 `CampusVpnService.onCreate` 与 `VpnLoginClient.init` 幂等绑定持久化 TOFU 指纹；`L3ipTlsClient` 握手调试 `println` 加 `BuildConfig.DEBUG` 条件；`LogRedactor` 补充 `twfid/epid/ecagent/eagent/agenttoken/svpn_*/randcode/csrf/sessid/phpsessid` 等敏感键；`WebSessionCleaner` 清会话时调用 `SecureStrings.clearCache()`；复核备份规则、FileProvider、明文白名单、proguard、剪贴板标记等。
  - 性能：`DirectNetwork.awaitDirectNetwork` 修复 `selectDirectNetwork()!!` 竞态 NPE 与 `sawAnyNonVpn` 数据竞争（AtomicBoolean）；`AppLogger.writeShareFile` 只保留最近 2 份日志副本。
  - 待办建议（未改）：`ScheduleApi` 后台 WebView 安全设置收紧（mixed content / file access / safeBrowsing / host 限制）；`AuthWebViewDialog` 日志改走 `AppLogger`；补 Baseline Profile。
- [x] **校园码弹层弹出后：主页背景与弹层卡片背景都应有模糊效果**
  - `HomeCampusCodeOverlay` 由平台 `Dialog` 改为页内根 Box 图层（可采样 `rootBackdrop`）：背景随 `progress` 渐显实时模糊（`blurRadius=30*p`、`blendAlpha=0.32*p`），`LocalBlurMode` 关闭/不支持时降级为轻量 surface 遮罩；卡片改为半透明模糊玻璃（`milletMiuixBlurEffect` `blendAlpha=0.82`，无 backdrop 回退不透明）；遮罩点击、`PredictiveBackHandler` 返回、`SecureScreen`、60s 刷新与加载态保留。
- [x] **主页右划校园码预览卡片的占位图标改为二维码图标**
  - `AppSymbol.QrCode` 新增内联矢量 QR 图标（Miuix 无 QR symbol）；`HomeSwipeQrPreview` 占位图标由 `AppSymbol.CampusCard` 改为 `AppSymbol.QrCode`。
- [x] **「生物识别」功能暂时隐藏**
  - `SettingsScreen`：新增 `SHOW_BIOMETRIC_SETTINGS = false`，生物验证入口不再显示（数据与隐私卡片仍有隐私与清缓存两项）；`CampusHelperApp`：`ENABLE_BIOMETRIC_GATE = false`，不再包裹 `BiometricGate`，旧用户 `biometric_enabled=true` 也不触发验证；代码与路由保留。
- [x] **组件页新增独立分类「桌面小部件」**
  - `ComponentsScreen` 分类列表拆为「功能组件」与「桌面扩展」两个独立分类卡片，新增索引 4 子页 `WidgetsScreen`：展示电费小组件预览与「添加到桌面」（`AppWidgetManager.requestPinAppWidget`，不支持/失败回退手动添加说明）；`MainPage` 传递 `widgetScrollBehavior` 并支持索引 4；中英文文案补齐。
- [x] **每天 0:00–6:00 校园卡服务关闭：余额与登录状态都直接读缓存，不刷新不报掉登录**
  - `CardController` 新增 `isServiceClosed()`（本地 `LocalTime` 0–6 点）与 `CardUiState.serviceClosed`；休市时 `ensureFresh`/`refresh`/`start` 只读 `CardStore.cachedSnapshot()`（含新增缓存 `deals`），视为已登录、不报错、不置过期、不调用 `expireSession`；`refreshQr` 及二维码轮询不受限；跨 6:00 恢复刷新；`CampusCardScreen` 显示中性提示「校园卡服务暂未开放（每日 0:00–6:00），当前显示缓存数据」并每 30 秒检测恢复。
- [x] **统一身份认证会话隔一段时间就过期：需要像南师 App 那样持久化保持登录**
  - `UnifiedAuth` 新增 `cas_sso_cookies`（SecurePrefs 加密）保存 CAS 域 SSO Cookie（如 CASTGC），并提供回灌/抓取与合并 header；`AuthWebViewDialog` 登录/合并登录前后回灌与抓取；`ScheduleApi` 静默续期前回灌 CAS SSO Cookie，仅明确停在认证页才判 `AUTH_EXPIRED`，WebView 不可用/超时按临时失败；`ScheduleController` 过期后前台每 5 分钟自动尝试静默续期，成功自动清 `sessionExpired`；新增中英文提示文案。「南师 App」即设备内已安装的官方「南京师范大学」App（包名 `com.wisedu.cpdaily.njnu`，v10.1.2），如需可反查其登录持久化与 CAS SSO 续期做法作为参考。

## 已完成（2026-12-30 第五轮修复，待用户验证）

- [x] **校园 VPN 修 DNS 后反而完全不可用：什么都连不上**
  - 现象（用户截图）：0.5.3 连接 VPN 后浏览器打开 IP 地址报 `ERR_PROXY_CONNECTION_FAILED`，什么都连不上。真机日志确认 tun 与 tx/rx 流均建立成功（`tun 已建立（MTU=1400, DNS=202.119.104.10, 202.119.104.12, 210.29.128.2, 路由=0.0.0.0/0）`）。
  - 根因分析：① L3IP 网关转发 UDP DNS 一直无回包（0.5.2 用 114 与 0.5.3 用校内 DNS 同样解析失败），仅改 DNS 地址不能解决域名解析；② 代理错误 `ERR_PROXY_CONNECTION_FAILED` 与系统代理/此前其他 VPN（yumebox 含 `HttpProxy 127.0.0.1:7890`）切换有关，本应用未设置 HTTP 代理。
  - 修复：新增 `feature/vpn/DnsForwarder.kt`，在 `CampusVpnService.txLoop` 中拦截 tun 的 IPv4 UDP/53 DNS 查询，不再写入 L3IP tx 流，而是经非 VPN 直连网络（`DirectNetwork.selectDirectNetwork()`）以 TCP DNS 并发发往全部上游（校内 DNS 202.119.104.10 / 202.119.104.12 / 210.29.128.2 + 公网 223.5.5.5 / 114.114.114.114），取最先成功响应构造 IPv4+UDP 包写回 tun（`tunWriteLock` 与 rxLoop 互斥）；无直连网络时退回原 tx 行为；没有直连网络或上游全失败时丢弃查询由客户端重试；新增 `vpn_log_dns_forward_failed` 中英文字符串（只记服务器与异常类型）；`stopTunnel` 关闭转发线程池。
  - 验证：待用户真机验证（重点确认 VPN 下域名解析、校内外网站可访问，以及是否仍出现 `ERR_PROXY_CONNECTION_FAILED`——若仍出现代理错误，可能是 yumebox 等第三方 VPN 的代理残留，请反馈）。

- [x] **主页「当前无课」与用水码数值字体要更大更粗**
  - 修复：`DataSummaryCard` 新增 `valueFontWeight` 参数（默认 `ExtraBold`），多行数值行高系数 1.15→1.1；`TodayCourseCard` 与 `WaterCodeCard` 的 `valueFontSize` 均改为 24sp 且显式 `FontWeight.ExtraBold`（原先 18sp/20sp），中英文一致。
  - 验证：待用户真机验证。

- [x] **再次压缩主页「当前课程」「用水码」两张卡片高度**
  - 修复：移除固定 `SummaryCardHeight = 112.dp`，主页并排 Row 改为 `.height(IntrinsicSize.Min)`，两卡 `weight(1f).fillMaxHeight()` 保持等高；`DataSummaryCard` 内边距 vertical 10→9dp、标题 13sp→12sp（lineHeight 15sp），单行时卡片约 76–80dp，两行课程名等长内容自动等高撑开不裁切。
  - 验证：待用户真机验证。

- [x] **切换 Tab 时底栏仍会出现变透明 bug（组件 Tab 截图中底栏透明透出页面文字）**
  - 根因：Miuix `LayerBackdrop` 只有一份录制 GraphicsLayer 与 layerCoordinates，且录制节点 `onDetach()` 会无条件 `setLayerCoordinates(null)`；原实现所有主 Tab 共用同一 backdrop 并按 `currentPage` 挂载/卸载录制节点，切页过半时旧页 detach 可能在新页写坐标之后清空坐标，导致 backdrop 长期不可采样 → 底栏玻璃透明。同时 Pager 滑动时屏幕横跨两页，单页录制只覆盖一半。
  - 修复：`MainPage` 为每个主 Tab 页创建独立 `LayerBackdrop`，经 `LocalRootBackdrop` 下发；页面在 Pager 视口内可见即录制（转场期间滑动中的两页各自录制）；新增包住 Pager 视口的 `pagerBackdrop` 仅在转场期间录制，底栏转场中采样它、停稳后切到当前页 backdrop，二者由同一转场状态派生原子切换；`ActiveBackdrop.kt` / `ScreenActive.kt` 注释同步更新。
  - 验证：待用户真机验证。

- [x] **主页右划拉出校园码的触发阈值过高、手感不顺手，需调低**
  - 修复：`HOME_SWIPE_QR_THRESHOLD` 56dp→40dp、`HOME_SWIPE_QR_MAX` 116dp→96dp、`HOME_SWIPE_QR_DAMPING` 1.5→0.45（公式 `max*d/(max+0.45d)`，达到 40dp 折算距离约需实际拖动 49dp，加 touchSlop 约 57dp）；保留阻尼回弹与触摸阈值，预览卡片/弹层进度衔接逻辑不变。
  - 验证：待用户真机验证。

> 本轮构建：版本 `0.5.4`（versionCode 11），dev `53b2eb5`，CI run `52585043053` 成功，已更新预发布 `v0.5.4-pre-dev`（`Nh_android_arm64_11_release.apk` / `Nh_android_arm64_11_debug.apk`）；以上均待用户真机验证。

## 已完成（2026-12-30 第四轮修复，待用户验证）

- [x] **校园 VPN 下域名完全不解析（校外网站也打不开），改用校内 DNS 解析**
  - 根因：`CampusVpnService` 默认只给 tun 配置公网 DNS `114.114.114.114`，VPN 下经隧道无法完成解析；同时 `routeAll=false` 时校内 DNS 没有对应路由。真机日志确认 query-ip / tun / tx / rx 建立与保持均正常，问题在 DNS 解析。
  - 修复：默认 DNS 改为校内 `202.119.104.10`、`202.119.104.12`、`210.29.128.2`（nnu.edu.cn 权威递归 DNS 及校内备用 DNS）；`startIntent` / `onStartCommand` 支持 `dnsServers` 列表并兼容旧 `EXTRA_DNS` 单值（逗号拆分）；建 tun 时逐个 `addDnsServer`；`routeAll=false` 时为每个合法 IPv4 DNS 添加 `/32` 路由；日志展示全部 DNS 地址。未新增 VPN 页自定义 DNS 项，默认列表即可满足校内外域名解析。
  - 验证：按用户要求改由用户真机验证（本代理不做设备验证、不开启 VPN）。已推送 dev `efa102a`，CI run `52571390881` 成功，预发布 `v0.5.3-pre-dev` 已更新 `Nh_android_arm64_9_{release,debug}.apk`。

- [x] **主页右滑校园码预览：卡片图标裁切 + 拖动时主页消失，需改真模糊**
  - 根因：`HomeSwipeQrPreview` 在模糊层之上叠了一层随进度淡出的不透明 `scheme.surface` 遮罩（暗色下为黑色），把主页内容与模糊层整体盖黑；卡片 `width(300.dp)` 配固定 `-332dp` 位移与左原点缩放，progress 较小时大半滑出屏幕左侧被裁切。
  - 修复：`BlurExt.milletMiuixBlurEffect` 新增 `blendAlpha` 参数（默认 0.8 保持其它调用点不变）；`DashboardScreen` 新增 `SwipePreviewBackdropBlur`，直接采样 `rootBackdrop` 的当前主页内容，按拖动进度插值 `blurRadius = 30f * p`、`blendAlpha = 0.32f * p`，移除不透明 surface 遮罩（`backdrop == null` 时降级为轻量暗化、不遮黑主页）；预览卡片改用 `BoxWithConstraints` 计算滑动距离，宽度 `minOf(300.dp, maxWidth)`，起始左缘贴屏、随进度滑至居中，全程不裁切，图标与提示文案完整可见。
  - 验证：待用户真机验证；同上包含在 `v0.5.3-pre-dev` 构建中。

## 已完成（2026-12-29 固定 debug 签名）

- [x] **固定 debug 签名**
  - 仓库根目录新增标准公开 `debug.keystore`（alias `androiddebugkey`，storepass/keypass `android`，RSA 2048，10000 天，证书 SHA-256 `5D:5D:38:B7:35:2F:29:F6:34:A5:AC:5C:81:1E:E7:C4:9F:61:A7:3D:04:C0:F4:58:A7:47:6E:11:0B:97:E2:7C`），`.gitignore` 增加 `!debug.keystore` 例外；`app/build.gradle.kts` 的 `signingConfigs.debug` 显式指向该文件，release 签名逻辑不变。
  - 验证：本地 `assembleDebug` / `assembleRelease` 通过，apksigner 核对 debug APK 证书 SHA-256 与 `debug.keystore` 一致，release APK 证书仍为 `72:FD:D5:F2:E2:DB:D1:D1:92:D0:CB:1C:30:9E:BA:B4:EB:54:4F:F8:11:42:64:7F:5E:08:6B:77:9E:F0:50:0F`。
  - CI 验证：触发 `Build Release APK`（run 52538281802，dev `8172e0f`）成功并更新 `v0.5.2-pre-dev`（资产 `Nh_android_arm64_8_{release,debug}.apk`）；下载产物 apksigner 核对：debug APK 证书 SHA-256 `5d5d38b7352f29f634a5ac5c811ee7c49f61a73d04c0f458a7476e110b97e27c` 与仓库 `debug.keystore` 完全一致，release APK 证书 SHA-256 `72fdd5f2e2dbd1d192d0cb1c309ebab4eb544ff81142647f5e086b779ef0500f` 为正式发布密钥；两包 SHA-256（debug `4fa0df257397ee4b66c9a0bb60297a798629545bdf0ff4c5cfaa067315284b84`，release `f20d40293f1e2793a31f9d2b5209ee2b9ec773daa4a509daf0d627f53113e38a`）与 Release 正文表格一致。

## 已完成（2026-12-29 第三轮修复）

- [x] **配置 GitHub Actions 发布签名 Secrets**
  - 在 GitHub 仓库写入 `RELEASE_KEYSTORE_BASE64`、`RELEASE_KEYSTORE_PASSWORD`、`RELEASE_KEY_ALIAS`、`RELEASE_KEY_PASSWORD`（使用本地 `release.keystore`，通过 API 加密写入，密钥不入库）；`release`（rc）包使用正式发布密钥签名（证书 SHA-256 `72:FD:D5:F2:E2:DB:D1:D1:92:D0:CB:1C:30:9E:BA:B4:EB:54:4F:F8:11:42:64:7F:5E:08:6B:77:9E:F0:50:0F`），`debug` 包保持 debug 签名。
  - 验证：重新触发 `Build Release APK`（run 52535804112，dev `718f06c`）成功并更新 `v0.5.2-pre-dev`；下载产物用 `apksigner` 核对：release APK 证书 DN `CN=NNU Helper, OU=Dev, ...`、SHA-256 `72fdd5f2...ef0500f`（与本地 release.keystore 一致），debug APK 为 `CN=Android Debug` 签名；两包 SHA-256 与 Release 正文一致。

- [x] **校园 VPN tx 流 Broken pipe（补充修复）**
  - 现象补充：0.5.1 修复 DNS 死锁后，真机仍很快出现 `tx 流断开：SocketException: Broken pipe` 并重试超限。
  - 根因：日志抓到 Android tun 发出的前几个包是 IPv6 链路本地/MLD 包（`ver=6`，目的 `ff02::16`），以及 VPN 刚建立瞬间源地址仍是底层蜂窝网卡 `10.171.136.163` 的 IPv4 包；L3IP 网关只接受客户端隧道 IPv4 包，收到杂包后立即关闭 tx 连接，客户端下一次写包报 Broken pipe。用真实账号直接 TCP/TLS1.1 L3IP 测试时，仅发送合法 IPv4 包不会断开且能收到网关 SYN-ACK，对照确认。
  - 修复：`CampusVpnService.txLoop` 仅转发 `version == 4` 且源 IP 等于本次 query-ip 分配 IP 的包，丢弃 tun 自动产生的 IPv6 与源地址不匹配的杂包。
  - 验证：debug 包真实账号连接实测（过滤后）tx/rx 流保持约 1.5 分钟且无 Broken pipe，直到收到手动断开请求；协议层 Python 实测网关对合法 IPv4 TCP SYN 返回 SYN-ACK。

## 已完成（2026-12-29 第二轮修复）

- [x] **校园 VPN 真机连接失败：tx 流重试次数超限**
  - 根因：`startTunnel` 先完成 query-ip 并建立 tun（默认路由 `0.0.0.0/0`），之后 tx/rx 线程才在 `L3ipTlsClient` 构造时解析 `vpn.nnu.edu.cn`；此时 DNS 包进入 tun，而唯一消费 tun 的 tx 线程正阻塞在域名解析上，形成死锁/超时 → 五次重试全部失败报「tx 流重试次数超限」。query-ip 因建 tun 前完成所以成功。
  - 修复：建 tun 前通过非 VPN 网络解析服务器地址（优先 IPv4），三条 L3IP 连接统一使用预解析地址不再触发 DNS；rx/tx 握手阶段使用 12 秒读超时，握手成功后切回阻塞读；回包与异常日志补充长度、hex、异常类型并同步写入 AppLogger（tag `CampusVpn`，经 `LogRedactor` 脱敏，不记录 token/密码）；新增中英文字符串 `vpn_resolve_failed`、`vpn_log_resolved`、`vpn_log_bind_failed`、`vpn_log_stream_connecting`。
  - 验证：匿名 Python 复跑 L3IP TLS1.1 RC4-SHA 握手（server Finished 校验通过，伪 token query-ip 收到 `0x08` 错误帧，记录层与帧格式正常）；`:app:assembleDebug` 构建通过。真实账号端到端隧道仍待真机验证（连接会顶掉 yumebox）；若仍失败可在诊断日志按 `CampusVpn` 查看解析、流连接和断开详情。

- [x] **统一认证登录完成后一卡通不会自动登录 / 校园码报「签名不匹配」**
  - 根因：用现有有效 SSO token 实测 `/getH5QRCode`（及 GetAccInfo/GetWalletMoney/GetDealRec）均返回 `code=1`，签名算法、字段过滤、接口配置与 BuildConfig 密钥均无误；问题来自客户端状态链：① `AccountScreen` 在页面级 `rememberCoroutineScope` 中调用 `loginWithWebToken`，登录弹窗关闭或页面返回/销毁时协程被取消，出现 token 已落盘但快照和二维码未刷新（release 证据：16:05 保存卡会话，缓存快照到 16:55 冷启动才更新）；② WebView 抓取的 etToken/AccNum/Epid 未经 URL decode、去引号、trim，Cookie 正则兜底与 localStorage 路径可能带入污染值；③ Combined 模式课表阶段可能丢失 etToken，回调对空 etToken 静默跳过；④ `refreshQr` 在 token 为空时静默返回，冷启动打开校园码弹层可能空白或留旧错误。
  - 修复：`CardController` 新增应用级作用域与 `loginWithWebTokenAsync()`，页面销毁不取消会话保存与刷新；`sessionMutex`/`qrMutex`/`sessionGeneration` 串行化并丢弃旧会话的并发二维码结果；`refreshQr` 自动从已存 token/自动登录恢复会话，无会话时给出明确未登录错误；`AuthWebViewDialog` 新增 `sanitizeWebValue()` 统一 URL decode、去成对引号与 trim，Combined 课表阶段保留已拿到的 card 结果、已配置校园卡却未拿到 etToken 时明确提示；`AccountScreen` 回调不再依赖页面作用域，页面已离开时只保存会话不误触发返回；主页校园码弹层恢复会话期间显示加载态；新增中英文字符串 `card_qr_login_required`、`auth_status_card_token_missing`。
  - 验证：旧 debug 包注入有效 token 后虚拟屏主页右滑校园码弹层实测正常生成二维码（确认服务端签名链路正常）；新 debug 构建通过并启动校园码弹层无崩溃；未在真机重新走完统一认证 WebView 完整登录流程，待真机复核。

## 已完成（2026-12-29 本轮待办）

- [x] **冷启动刚加载完时，组件二级页返回上一级未回到来源入口**
  - `MainPage` 新增可保存的来源状态 `componentSource`（组件分类列表 / 主页卡片）并与 `componentSelection` 一起持久化；组件分类列表 `onSelect` 记录来源=列表，主页卡片入口记录来源=主页；新增 `exitComponentSubPage` 按来源退回（主页进入回主页并清理子页状态，列表进入回分类列表），顶栏返回与系统返回到统一走它；Pager 停稳后校正失配的选中项，冷启动首帧/恢复状态不再残留错误来源。
  - 验证：debug（`.debug` 包）冷启动后从主页卡片进入用水码子页，顶栏返回和系统返回键均回到主页；组件分类列表进入后返回分类列表；预测性返回开启时同样正常。

- [x] **用水码页面增加「重新申请用水码」按钮**
  - 有有效用水码时获取按钮显示「重新申请用水码」，无码/过期时保留「获取用水码」；确认遮罩按场景切换标题「重新申请用水码？」、说明（会替换当前用水码并消耗 1 次今日获取次数）与确认按钮「确认重新申请」，今日配额用完仍直接提示；中英文文案同步（`water_action_reapply`、`water_reapply_confirm_title`、`water_reapply_confirm_desc`、`water_confirm_reapply`）。
  - 验证：debug 构建通过；未登录无有效码场景页面显示正常，新文案已加入双语资源。

- [x] **校园 VPN 无法连接：排查接口并取消文档中的已完成勾选**
  - 根因：原 `L3ipTlsClient` 用 31 字节 SessionId + TLS1.2 0xC02F，被服务端当作普通 HTTPS 前端，query-ip 二进制帧无回复导致 `Read timed out`；正确 L3IP 通道要求 32 字节 SessionId（`L3IP`+28×0）+ TLS1.1 + TLS_RSA_WITH_RC4_128_SHA(0x0005)（SCSV 0x00FF）。
  - 修复：`L3ipTlsClient` 新增 L3IP TLS1.1 RSA+RC4-SHA 握手与记录层（TLS1.0/1.1 PRF 半拆 MD5 XOR SHA1、MD5||SHA1 Finished、纯 Kotlin ARC4 连续流、HMAC-SHA1 记录 MAC），普通 HTTPS 取 ECAgent SessionId 保留 TLS1.2 GCM；`VpnLoginClient` 校验 ECAgent HTTP 响应、SessionId、TWFID=16 与 token=48 字节并加固 XML TwfID 覆盖逻辑；新增中英双语文案。
  - 验证：匿名 Python 脚本完成 32B+RC4-SHA 握手并校验 server Finished 与加密记录（`/workspace/vpn_recon/rc4_fixed.py`，无 `bad_record_mac`）；debug/release 构建通过；真实账号端到端隧道连接待真机验证。README/HANDOFF/TASKS 已取消校园 VPN 已完成勾选；main 分支文档同步处理。
  - 备注：本机未进行真实账号登录与隧道连通实测，待用户真机复核。

- [x] **主页用水码倒计时改为时分秒格式**
  - `DashboardScreen.formatWaterCountdown` 改为 `%02d时%02d分%02d秒`，与当前课程倒计时格式一致，小时超 99 自然显示三位。
  - 验证：debug 构建通过（未登录无用水码时未截到倒计时文本）。

- [x] **主页右划校园码手势与弹层体验修复**
  - 阻尼改为 `max*d/(max+1.5d)`（初始斜率约 0.67），最大拉出 116dp，统一回弹 spring(0.86, 600)；触发阈值 56dp（约卡片拉出一半）；预览卡片进度按 max 归一化，松手进度传给弹层。
  - 预览层背景改用全屏 `milletMiuixBlurEffect` + 随进度淡出的不透明 surface 覆盖层 + 暗色遮罩，避免被父层 alpha=0 跳过；预览阶段不再显示实时二维码，仅显示校园卡图标占位；真实校园码仅松手打开弹层后展示（并保留打开时强刷/60 秒刷新）。
  - 弹层接收起始进度，卡片从左侧沿用 332dp 行程/0.88→1 缩放连续滑入居中，关闭时平滑退回；尊重减少动态效果；移除预览阶段无用的二维码节流刷新逻辑。
  - 验证：虚拟屏实测拖动中背景模糊与半透明预览卡片随进度出现，超过阈值松手打开弹层并从左侧滑入；未达阈值回弹；点遮罩/返回键关闭正常。

- [x] **压缩主页当前课程与用水码卡片高度**
  - `SummaryCardHeight` 128dp→112dp；`DataSummaryCard` 内边距 16→12×10dp、标题 13sp/16sp、单位 11sp、summary 11sp/14sp、行距收紧；当前课程数值 20→18sp、用水码数值 22→20sp，仍保持两卡等高。
  - 验证：虚拟屏首页截图确认两卡紧凑且文字完整显示。

- [x] **修复组件二级页返回上一级时滚动回顶过快问题**
  - `ScrollReset` 新增 `LocalComponentReveal` 下发组件转场 `reveal` 动画；`ResetScrollOnInactive` 在失活后等待退场动画结束（`!isRunning && value <= 0.01`）再复位列表/顶栏，页面已透明隐藏时执行，避免返回过程跳动；带 1200ms 超时兜底，重新进入时立即复用已复位状态，减少动态效果立即复位。
  - 验证：debug 构建通过；虚拟屏返回组件分类列表动画正常，未再出现突兀跳顶。

- [x] **检查并修复所有界面的返回预测手势适配**
  - 新增 `ui/util/PredictiveBack.kt`（`PredictiveBackHandler`、`PredictiveBackState`、`rememberPredictiveDismissState`、`PredictiveBackDialogOverlay`），统一接入 navigationevent 1.2；清理全部旧 `androidx.activity.compose.BackHandler`。
  - 接入范围：组件二级页↔分类列表跟手转场与取消回弹、主 Tab 回主页跟手缩放/位移预览、选宿舍 Picker 逐级返回预览、独立/嵌入子页（ApiSettings 交给 NavDisplay；Vpn/WaterCode 独立态跟手预览）、MiuixConfirmDialog/ThresholdInputDialog/DebugScreen/ScheduleScreen/WaterCode 确认遮罩跟手缩放、OOBE 步骤返回、BiometricGate 吞返回；平台 Dialog（校园码弹层、Auth 相关）用 `DialogBackHandler` 兜底 + 可组合层关闭动画；`BiometricGate` 移入 `CampusHelperTheme` 内共享 navigationevent 分发器。
  - 验证：`ui_predictive_back=true` 下虚拟屏实测主 Tab 返回、组件子页返回（主页/列表来源）、设置二级页返回、阈值输入弹窗与确认遮罩返回均正常；`ui_predictive_back=false` legacy 路径同样回归通过；虚拟屏无系统边缘返回手势，跟手进度动画仅完成代码/现象走查，待真机手势复核。

- [x] **通知类型弹窗改为语言选择式可选弹窗**
  - 移除自定义单选确认弹窗，改用 `MilletDropdownPreference`（普通 / 安卓原生实时通知），选中即写入 `settings_extras_prefs.notification_type` 并更新摘要；清理旧弹窗代码与废弃中英文字符串。
  - 验证：虚拟屏打开下拉列表并选择「安卓原生实时通知」，摘要即时变为「当前：安卓原生实时通知」，重启后保持。

- [x] **电量低提醒阈值改为滑条并改用「度电」单位**
  - 阈值改为 Miuix `SliderPreference`（0–100 度整数步进，范围/摘要「当前：剩余 %d 度时提醒」），右侧显示可点击的「%d 度」，点击打开页内输入弹窗输入精确整数并校验 0–100；改用新键 `low_battery_threshold_kwh`（默认 20 度），清理旧百分比键；中英双语同步。
  - 验证：虚拟屏通知设置页折叠卡片内滑条与「20 度」显示正常，点击数字弹出输入界面，返回键关闭正常。

- [x] **debug 与 release 使用不同包名**
  - `app/build.gradle.kts` debug 增加 `applicationIdSuffix = ".debug"`，release 保持 `io.github.xinya28.Nh`，namespace 不变；`CampusVpnService` 的 ACTION 常量改由 `BuildConfig.APPLICATION_ID` 派生；核对 FileProvider authority、Manifest 相对组件、快捷方式/小组件/权限页/通知设置/Keystore 等引用均随运行时包名正确隔离；`BUILD.md` 补充说明。
  - 验证：debug 包安装为 `io.github.xinya28.Nh.debug`，与已安装 release 包（`io.github.xinya28.Nh`）并存互不覆盖。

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
