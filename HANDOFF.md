# NNU Helper 交接手册（HANDOFF）

> 面向接手的开发者或 AI 智能体：读完即可编译、定位代码、验证和继续开发。跨 Agent 待办见 [todo.md](todo.md)（先写 todo.md 再在 dev 分支改动/推送/构建 pre），历史里程碑见 [TASKS.md](TASKS.md)。

## 1. 项目概览

- **NNU Helper**（仓库名 `Nh`）——南京师范大学 Android 校园助手：课表、校园卡、宿舍电费、生活用水码与校园 VPN。
- 包名 `io.github.xinya28.Nh`；`versionName 0.7.0` / `versionCode 19`；`minSdk 26`、`targetSdk 37`、`compileSdk 37.2`；JDK 21。
- 图标为元素周期表 113 号元素 **Nh** 方块（矢量）：OOBE/关于页用 `res/drawable/ic_oobe_logo.xml`；桌面启动图标沿用该镂空 Logo（自适应图标：前景 `#FF0078D7` 蓝色圆角方块、背景 `#FFFFFFFF` 白色（镂空字体与版本标记为白色）、字形缩小到 0.85 倍并居中至 (54,54)，按 108 视口原尺寸铺满、不缩小留边），各变体前景/单色资源在 `app/src/icon/<variant>/res/drawable/ic_launcher_foreground.xml`（`arm64Release` 基础、`arm64Debug` 右上角扳手、`arm32Release` 右下角 45° 斜线、`arm32Debug` 两者都有；由 `androidComponents.onVariants` 挂载）。
- 单 Activity + Jetpack Compose，代码在 `app/src/main/kotlin/io/github/xinya28/Nh/`。
- 当前状态：功能已实现、可编译安装；真机端到端验证通过（课表、校园卡、用水码、电费桌面小组件），浅色/深色复核未发现问题；校园 VPN 门户登录可用（保存密码/自动登录 + 证书指纹固定），L3IP 隧道修复为 32 字节 SessionId + TLS 1.1 RC4-SHA，并修复建 tun 后域名解析死锁与 tx 流杂包导致的断开；路由与 DNS 改由服务端下发（参考 EasyConnect，读取 `/por/rclist.csp`、`/por/conf.csp` 转最小 CIDR 与 DNS/filter/data，配置缺失时兜底全量隧道与默认 DNS，待用户真机验证）；DNS 经非 VPN 直连网络走 TCP DNS，按服务端域名规则与静态 hosts 解析；统一认证登录后校园卡会话改由应用级作用域自动建立；通知设置页的通知权限/类型与组件通知布局已实现，但课程与电费提醒目前只保存偏好、尚未实现推送；生物验证开启后通过系统生物识别/锁屏凭据门禁保护应用前台访问（冷启动与回到前台均验证，未通过时遮挡内容并防截屏）；UI/交互框架整体移植 XMillet；release 已开启 R8 与资源缩减，发布签名支持本地 `keystore.properties` / `NH_RELEASE_*` 环境变量与 CI Secrets（GitHub 仓库已配置 4 个 release 签名 Secrets，CI release 包使用正式发布密钥签名、debug 包使用仓库固定 debug.keystore 签名；本地缺失时回退 debug 签名）；无 Baseline Profile（见 TASKS）。仅适配普通手机布局，不测试平板/折叠屏/阔屏。

## 2. 技术栈

| 组件 | 版本 | 说明 |
|---|---|---|
| Kotlin / Compose 编译器插件 | 2.5.0 | AGP 9 内置 Kotlin，无需 `kotlin-android` |
| AGP / Gradle | 9.5.3 / 9.9.4 | 仅 `com.android.application` + `org.jetbrains.kotlin.plugin.compose` |
| Compose Multiplatform | 1.13.0 | 由 Miuix 传递引入 |
| Miuix | 0.9.5-rc06 | `ui / preference / icons-symbol / blur / squircle / nav / glass / material` 8 模块 |
| activity-compose / lifecycle-runtime-compose | 1.13.1 / 2.11.1 | |
| navigationevent(-compose) | 1.2.0 | 预测性返回与返回动画事件 |
| kotlinx-serialization-json | 1.13.0 | 路由 / 状态序列化 |
| material3 | 1.5.0 | 仅 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 取壁纸主色，不用于控件 |
| hiddenapibypass | 6.2 | 预测性返回隐藏 API 访问 |

依赖坐标见 `app/build.gradle.kts`；新增依赖需联网拉取。

## 3. 构建与安装

```sh
cd Nh
. ./toolchain.env                 # 本机才有：JAVA_HOME / ANDROID_HOME / GRADLE_USER_HOME
./gradlew --no-daemon :app:assembleDebug
./gradlew --no-daemon :app:assembleRelease   # 产物：app/build/outputs/apk/{arm64,arm32}/release/app-{arm64,arm32}-release.apk

cp app/build/outputs/apk/arm64/debug/app-arm64-debug.apk /data/local/tmp/nnuhelper-debug.apk
pm install -r /data/local/tmp/nnuhelper-debug.apk
am force-stop io.github.xinya28.Nh
```

- `gradle/wrapper/gradle-wrapper.properties` 已指向官方 https 地址 `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`；本地/离线可直接用已装 Gradle 9.9.4（如 `/opt/gradle/bin/gradle`）。
- aarch64 上 `build-tools/*/aapt2` 为 x86-64 ELF，AGP 会自动拉取 `linux_arm64` 版到缓存。
- `miuix-blur` 声明 minSdk 33，Manifest 已用 `<uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur"/>` 放行。
- **密钥注入**：`app/build.gradle.kts` 从根目录 `secrets.properties`（或同名环境变量）读取 `NNU_SIGN_SECRET`、`NNU_UWC_DES_KEY`、`NNU_UWC_MERCHANT_KEY` 生成 `BuildConfig`；`ApiPresets.kt`、`UwcClient.kt` 仅引用 `BuildConfig`。缺失时对应预设为空，电费/用水码不可用。`secrets.properties`、`local.properties`、`toolchain.env`、`*NOTES.md` 均不入库。
- **发布签名**：优先读取根目录 `keystore.properties`（`storeFile` / `storePassword` / `keyAlias` / `keyPassword`，模板见 `keystore.properties.example`），否则读取 `NH_RELEASE_STORE_FILE` / `NH_RELEASE_STORE_PASSWORD` / `NH_RELEASE_KEY_ALIAS` / `NH_RELEASE_KEY_PASSWORD` 环境变量；四项齐全且密钥库存在时启用 release 签名，否则回退 debug 签名并输出提示。CI 通过 Secrets（`RELEASE_KEYSTORE_BASE64`、`RELEASE_KEYSTORE_PASSWORD`、`RELEASE_KEY_ALIAS`、`RELEASE_KEY_PASSWORD`）注入，GitHub 仓库已配置（release 包使用发布密钥签名，证书 SHA-256 见 BUILD.md；debug 包使用仓库根目录入库的标准公开 `debug.keystore` 签名（alias `androiddebugkey`，`signingConfigs.debug` 显式指向，证书 SHA-256 见 BUILD.md），CI 与本地 debug 签名一致、可互相覆盖安装），未配置时回退 debug。`keystore.properties`、`release.keystore` 等 `*.keystore`（`debug.keystore` 除外）、`*.jks` 不入库。
- 首次构建约 3 分钟，增量约 20–30 秒；建议 `--no-daemon`。

## 4. 代码地图

```text
io/github/xinya28/Nh/
├─ MainActivity.kt / AppState.kt / CampusHelperApp.kt   单 Activity、全局状态（campus_helper_prefs）、根组合（OOBE/Home）
├─ electric/               ElectricRepository / ElectricStore：电费查询与多宿舍存储
├─ feature/
│  ├─ auth/                UnifiedAuth、AuthWebViewDialog、LoopbackCallbackServer、AuthLoginNotice
│  ├─ schedule/            ScheduleApi/Controller/Models/Adjuster/NameStore：拉取、换课调整、周次、缓存、自定义课名
│  ├─ card/                CardController / CardStore / EasytongClient
│  ├─ water/               WaterCodeClient / Controller / Store / UwcClient(3DES)
│  ├─ vpn/                 CampusVpnService、VpnLoginClient、L3ipTlsClient、VpnCertPinning（TOFU）、VpnPrefs（保存密码/自动登录）
│  ├─ config/              ApiConfigStore、ApiPresets
│  └─ update/              UpdateChecker（Releases API + 镜像回退）、UpdateController、UpdateInstaller、UpdatePrefs
├─ net/                    DirectNetwork（直连校园网）、ElectricApi、NnuApiSigner
├─ security/               SecurePrefs（Keystore AES/GCM）、WebSessionCleaner
├─ widget/                 ElectricWidgetProvider（电费小组件）
├─ debug/                  AppLogger（环形缓冲+滚动文件+崩溃捕获）、LogRedactor（统一脱敏）
└─ ui/
   ├─ AppTheme.kt
   ├─ theme/               XMilletTheme（UiThemeState、CampusHelperTheme、LocalBlurMode/PopupMaterial、预测性返回）、
   │                       BlurMode、Colors、PopupMaterial、AppearanceUpgradeRules、UiPrefsKeys、MotionTokens
   ├─ util/                GlassBars、BlurExt、PopupMenus、TopLayer、DualPane、CardClickLock、TextUtil、
   │                       PredictiveBackController、AboutPhoneUtils、Motion、SecureScreen、Ticker、TopAppBarScroll
   ├─ component/           BottomBarMiuix、FloatingBottomBar（+ liquid/）、effect/（Glow/BgEffect）、MiuixWidgets、
   │                       MiuixSettings、FoldablePreferenceCard、ProgressiveDialogLayout、DialogBackHandler、
   │                       ColorPickerSheetMiuix、XMilletIcons、HomeCards
   ├─ navigation/          BackAnimation、Navigator
   ├─ screen/ThemeSettingsScreen.kt
   ├─ screens/             Dashboard/Schedule/CampusCard/Electricity/WaterCode/Settings/Account/NotificationSettings/
   │                       PrivacyPermissions/BiometricSettings/DeveloperOptions/Debug/About/Appearance/ApiSettings/
   │                       Vpn(embedded)；ComponentsScreen 为组件 Tab
   ├─ oobe/OobeScreen.kt   Startup → 免责声明 → 隐私与协议 → 权限获取 → 完成（无读秒；OOBE 内不提供登录按钮、无统一认证登录步骤）
   ├─ page/MainPage.kt     主壳（MainPage）
   └─ icons/AppSymbol.kt
```

旧的 `ui/components/` 与 `ui/theme/{StyledCard,UiStyle,UiStyleTokens,StyleBackdrop,StyledBars}.kt` 已删除，不要恢复。

### 目录结构

| 路径 | 内容 |
|---|---|
| `BUILD.md` | 构建与发布：环境要求、构建命令、密钥配置、发布签名、发布规范 |
| `app/src/main/kotlin/.../` | 根组合（`CampusHelperApp`、`MainActivity`、`AppState`）、主壳 `ui/page/MainPage.kt`、`AppTheme.kt` |
| `ui/theme/` | `XMilletTheme.kt`、`BlurMode`、`Colors`、`PopupMaterial`、`AppearanceUpgradeRules`、`UiPrefsKeys`、`MotionTokens` |
| `ui/util/` | `GlassBars`、`BlurExt`、`PopupMenus`、`TopLayer`、`DualPane`、`CardClickLock`、`TextUtil`、`PredictiveBackController`、`AboutPhoneUtils`、`Motion`、`SecureScreen`、`Ticker`、`TopAppBarScroll`、`ShortcutPermission`、`ClipExt` |
| `ui/component/` | `BottomBarMiuix`、`FloatingBottomBar`（+ `liquid/`）、`MiuixWidgets`、`MiuixSettings`、`FoldablePreferenceCard`、`ProgressiveDialogLayout`、`DialogBackHandler`、`ColorPickerSheetMiuix`、`XMilletIcons`、`HomeCards`、`effect/`（光效） |
| `ui/navigation/`、`ui/screen/` | `BackAnimation`、`Navigator`；`ThemeSettingsScreen.kt` |
| `ui/screens/` | 各功能页与设置子页：首页、课表、校园卡、电费、用水码、设置、账号、通知、隐私与权限、生物验证、开发者选项、调试（release 为诊断日志）、接口设置、VPN（嵌入组件子页）、关于 |
| `ui/oobe/` | `OobeScreen` 引导页 |
| `ui/icons/` | `AppSymbol.kt` |
| `feature/` | 业务逻辑：`schedule`、`card`、`water`、`auth`（含 `AuthLoginNotice`、`AuthWebViewDialog`）、`config`、`vpn`（含 `CampusVpnService`、`VpnPrefs`、`VpnCertPinning`）、`update` |
| `electric/`、`net/`、`security/`、`widget/`、`debug/` | 电费查询与本地存储；直连校园网与接口签名；敏感配置加密与会话清理；电费桌面小组件；日志与脱敏 |
| `app/src/main/res/drawable/` | OOBE 标志与旧启动图标（矢量）；桌面图标各变体在 `app/src/icon/<variant>/res/` |

## 5. 架构要点

- **状态**：`AppState` 管全局配置；各功能用 Controller + Store（SharedPreferences），在 `MainActivity` 创建并随生命周期 `start()/stop()`。`WaterCodeController` 轮询跟随前后台（`onStart/onStop`），页面不各自 `stop()`；后台停轮询但保留状态缓存。`CardController`、`ScheduleController` 为进程级单例（`shared()`）。
- **敏感存储**：`SecurePrefs` 用 Keystore AES/GCM（别名 `nnuhelper_secure_prefs_key`）加密字符串（前缀 `enc1:`），带 SecretKey 缓存与 64 条明文 LRU；校园卡密码使用 `campus_card_pwd_key`。校园 VPN 保存的账号与密码存于 `vpn_portal_prefs`，密码经 SecureStrings 加密，关闭「保存密码」会同时清除账号、密码与自动登录；该数据不会随账号信息页退出登录清除。校园卡余额快照存于明文 `campus_card_cache_prefs`（仅启动首帧展示，不含密码或令牌），退出/过期清理。
- **主壳（ui/page/MainPage.kt）**：底栏 4 Tab `HorizontalPager`（主页 / 组件 / 课程表 / 设置），每 Tab 独立 `MiuixScrollBehavior`；首帧后空闲逐页预热其余 Tab（600ms 起始、每页 450ms 间隔、切页期间暂停并做帧耗时检测，`beyondViewportPageCount` 0→3），仅 `settledPage` 保留语义与活跃副作用，切页/滚动动画期间由 `PagerScrollSemanticsGate` 临时清空 Pager 语义（停稳恢复），避免无障碍服务开启时 Compose 每帧重建语义树造成掉帧。每个主 Tab 页各自持有独立 `LayerBackdrop` 并经 `LocalRootBackdrop` 下发（Miuix LayerBackdrop 只有一份录制 GraphicsLayer 与 layerCoordinates，多页共用在节点挂卸载时会互相清空坐标导致底栏透明）；页在 Pager 视口内可见即录制（转场期间滑动中的两页各自录制），不恢复页内整屏重复 `layerBackdrop`；另有包住 Pager 视口的 `pagerBackdrop` 仅在转场期间录制，底栏转场中采样它、停稳后切到当前页 backdrop。「组件」Tab（`ui/screens/ComponentsScreen.kt`）为小米 HyperOS 设置风格「分类入口页 → 子页」：`componentSelection` = -1 时显示大标题「组件」+ 两个独立分类：「功能组件」卡片（校园卡 / 宿舍电表 / 用水码 / 校园 VPN）与「桌面扩展」独立卡片（桌面小部件）；0/1/2/3/4 时进入对应子页（CampusCardScreen→embedded、ElectricityScreen、WaterCodeScreen→embedded、VpnScreen→embedded、WidgetsScreen 桌面小部件子页：电费小组件预览 + requestPinAppWidget 添加到桌面 + 手动添加说明）并提供返回按钮，系统返回键先回分类列表页再回主页；分类列表与二级页之间使用 spring 转场（列表左移淡出、二级页右侧滑入，支持反向返回动画与减少动态效果降级），子页按需懒组合、访问后常驻（非当前页清语义、吞指针并停加载/轮询）；进入组件二级页隐藏底栏并调整底部安全区 padding，返回列表恢复；停稳在组件 Tab 时统一 `SecureScreenWhenSettled` 防截屏；选宿舍 Picker 打开时隐藏组件顶栏与底栏。底栏样式 `FloatingBottomBarStyle`（0 经典 / 1 Miuix 玻璃默认 / 2 iOS 液态玻璃）；宽屏侧栏代码保留但 `showRail=false`，只适配普通手机布局。设置作为 Tab 根页面（无返回箭头），二级页（账号信息/通知/隐私与权限/生物验证/主题设置/开发者选项/接口配置/调试/关于及子页）用 `NavDisplay` push 覆盖（返回动画三档、横移返回、预测性返回）；`TopLayerHost` 把玻璃弹层提升到根层，`LocalPopupMenuBackdrop` 录制弹出菜单采样源。旧 `OtherSettingsScreen` 已删除（清除缓存/接口/诊断/启动引导已分别并入设置页与开发者选项；校园 VPN 为组件 Tab 子页，不在设置页）。
- **主题系统（ui/theme/XMilletTheme.kt）**：`UiThemeState` 持久化在 `campus_helper_prefs`，键名见 `UiPrefsKeys`（`ui_theme_dark_mode`、`ui_key_color`、`ui_enable_blur`、`ui_floating_bar_style`、`ui_wide_screen_rail`、`ui_predictive_back`、`ui_back_animation` 等）。旧 `appearance` 由 `AppearanceUpgradeRules` 迁移；旧默认底栏落盘值一次性回收。取色支持 Monet + 16 预设色 + HSV 色盘 + 10 调色板风格 + Spec2021/2025 + AMOLED 纯黑。模糊档位统一读 `LocalBlurMode`，菜单材质读 `LocalPopupMaterial`。渐进式模糊沿用 Miuix GlassTopAppBar 内置 progressiveBlur（bandOverhang 32dp）；高斯档顶栏用 32dp tail 的 textureBlur 渐隐；OOBE 底部用 progressiveTextureBlur + scrim（不使用相册首页式自绘渐变）。切换「预测性返回」后 `Activity.recreate()`。
- **设置结构（SettingsScreen）**：底栏「设置」Tab 根页（无返回箭头），分四组——账号（账号信息→二级页，摘要「已登录 · 账号 XXXXXX」/「未登录 · 轻触以登录」）；通用（个性化→主题设置、语言下拉、通知→NotificationSettingsScreen）；数据与隐私（生物验证→二级页 BiometricSettingsScreen、隐私与权限→二级页 PrivacyPermissionsScreen、清除缓存，清除缓存只更新占用摘要、不显示清除结果提示行）；高级（开发者选项→二级页（接口配置 / 调试与诊断 / 重新体验启动引导，不含 VPN）、更新设置→二级页 UpdateScreen（当前版本 / 更新通道 / 更新方式 / 检查更新 / 打开发布页）、关于）。通知设置页分「通知」（通知权限、全局通知开关、通知类型弹窗：普通 / 安卓原生实时通知）与「组件通知」（宿舍电表、课程表各自可折叠 `FoldablePreferenceCard`，内含开关 + 提醒阈值 / 提前时长），prefs 键在 `settings_extras_prefs`；当前课程与电费提醒仅保存偏好，尚未实现推送。debug 显示「调试」，release 显示「诊断日志」（release 隐藏日志等级与最近日志列表）。隐私与权限页顶栏分「隐私 / 权限」两分级、默认隐私（隐私分级展示隐私说明，权限分级展示已声明权限；点击权限项主动向系统申请：通知走运行时权限，桌面快捷方式/小组件走 MIUI 权限编辑页或系统应用设置，已授权项点击打开系统应用设置）；ON_RESUME 刷新。生物验证页开启时要求系统生物识别或锁屏验证，持久化 `biometric_enabled`；`security/BiometricGate.kt` 在 `MainActivity` 根组合外包裹应用，冷启动与从后台回到前台均要求验证，未通过时用不透明遮罩拦截触摸/返回键、隐藏底层无障碍语义并启用防截屏。账号信息页独立，不复用 OOBE、不放重播引导入口（重新体验启动引导仅在开发者选项二级页）。
- **多语言（中 / 英）**：`AppLanguage`（Android 13+ 走 `LocaleManager` 应用内语言，12 及以下 `attachBaseContext` 包装 + `recreate()`）+ `AppStrings`（非 Compose 代码按当前语言取字符串）；界面文案在 `res/values/strings_*.xml`（简中默认）与 `res/values-en/strings_*.xml`（英文），key 按模块加前缀（`stg_`、`home_`、`api_`、`theme_`、`main_`、`color_`、`widget_`、`sched_`、`elec_`、`card_`、`water_`、`oobe_`、`auth_`、`vpn_`、`dbg_`）；AI 提示词在 `res/raw/api_prompt.txt` 与 `res/raw-en/api_prompt.txt`。新增用户可见文案必须同时提供中英文两份，禁止硬编码中文；日志、协议/解析常量、prefs/JSON key 不翻译。
- **主题设置页（ui/screen/ThemeSettingsScreen.kt）**：导航栏与外观 / 颜色与深色模式 / 返回与手势三组；导航栏与外观含悬浮底栏样式（经典 / Miuix 玻璃 / iOS 液态玻璃）、背景模糊（关闭 / 高斯 / 渐进式）与弹出菜单材质（玻璃 / 纯色）；`AppearanceScreen` 仅作旧入口转发。
- **OOBE（OobeScreen）**：Startup → 免责声明 → 隐私与协议 → 权限获取 → 完成，无读秒、不含外观选择，可退出；已移除原「统一认证登录」步骤（OOBE 内不提供登录入口），登录入口统一在「设置 → 账号 → 账号信息」，首次在该页点击「统一认证登录」时由 `AuthLoginNoticeDialog` 展示登录说明并要求勾选同意；使用 `GlowBackground` / `BgEffectBackground` / `GlassCard`。引导阶段（免责声明→完成）的背景 `BgEffectBackground` 提升到步骤切换之外常驻，各步骤共享同一份光效实例与时间轴，切换步骤不重置流光/配色阶段。已移除启动/开屏动画，冷启动直接进入 OOBE 或主界面。根转场（CampusHelperApp）：OOBE 完成/退出→主页时 OOBE 向左滑出并淡出、主页淡入；从主页重播引导时 OOBE 从左侧滑入；减少动态效果时直接切换。权限步骤不自动弹窗，用户点击对应项后才申请：通知权限走 `POST_NOTIFICATIONS`；桌面快捷方式在 MIUI/HyperOS 打开权限编辑页由用户开启（AppOps 10017）；永久拒绝时引导去系统设置；ON_RESUME 刷新状态。
- **关于页**：`BgEffectBackground` / `GlassCard` / `MilletSmallTopAppBar` / `contentScrolledSignal`，含系统与环境、更新（检查更新 / 更新设置入口）、内容与许可、开源地址与隐私说明子页。
- **应用内更新（feature/update + UpdateScreen + UpdateDialog）**：关于页「更新」卡片（检查更新、更新设置入口）与设置页「高级 → 更新设置」进入 `UpdateScreen`；更新源为 GitHub Releases 公开 API（`api.github.com/repos/xinya28/Nh/releases`），按直连 → gh-proxy.org → gh-proxy.com → ghfast.top → ghproxy.net 依次回退；通道 `stable`（仅正式 Release，即 prerelease=false 且 tag 不含 `-`）与 `beta`（含 prerelease，按 versionCode 取最高）；更新方式 `auto`（自动下载并调起安装）/ `prompt`（仅提示，默认）/ `off`（禁用，不检查也不提示）；启动后 1.2s 静默检查一次并做 6 小时节流（禁用时跳过，已跳过版本 `ignored_version_code` 仅自动检查不再提示）；下载按 `BuildConfig.FLAVOR` 选 `arm64-v8a` / `armeabi-v7a` 资产、按 `BuildConfig.DEBUG` 选 `_debug.apk` 或 `_release.apk`（正式 Release 为无后缀 `Nh_<n>_android_<abi>.apk`），下载到 `cacheDir/updates/nh-update.apk`（FileProvider 路径 `updates`），按候选地址（直连 + 镜像前缀）依次尝试；完成后用 `PackageManager.getPackageArchiveInfo` 校验包名、versionCode 与签名证书 SHA-256（与本机当前应用一致，防镜像篡改）；安装需 `REQUEST_INSTALL_PACKAGES` 权限，未授权时跳 `ACTION_MANAGE_UNKNOWN_APP_SOURCES` 授权页，已授权用 FileProvider + `ACTION_VIEW` 调起系统安装器；偏好在 `update_prefs`（`channel`/`mode`/`last_auto_check_at`/`ignored_version_code`）；根组合 `CampusHelperApp` 挂 `UpdateDialogHost()`（基于 `PredictiveBackDialogOverlay`，弹窗关闭不取消后台下载），下载中状态由 `UpdateController` 的 Compose State 驱动。
- **首页（DashboardScreen）**：StatusHeroCard（账号状态→账号信息）→ 两张自适应等高 DataSummaryCard（`Row.height(IntrinsicSize.Min)`，约 76–105dp；当前课程→课程表 Tab / 用水码→组件-用水码，副标题倒计时为中文时分秒；数值 24sp ExtraBold）→ 宿舍电表、校园卡（→组件对应子页）→ 接口配置（→接口设置页）、设备型号（`AboutPhoneUtils.getDeviceModel()`）、关于 Nh（直接 push 关于页，不切 Tab，返回回到来源 Tab）；列表使用 Miuix `PullToRefresh` 下拉刷新（`refreshHomeData(force = true)`），并做前台自动刷新（首次进入/回到前台/每 60 秒检查）；一卡通校园码右滑水平手势（阻尼 `max*d/(max+0.45d)`、最大 96dp、阈值 40dp（实际拖动约 50dp，轻快一划即可）；预览只显示占位图标；背景改为采样根 backdrop 的实时主页内容模糊（blurRadius 与 blendAlpha 随拖动进度渐增，不再使用不透明 surface 遮罩，暗色下不再遮黑），卡片按进度从屏幕左缘完整滑入居中、不被左缘裁切，松手后弹层从当前进度连续滑入居中；未达阈值回弹；拖动识别在 Initial pass 消费，不依赖列表顶部）；弹层为页内根 Box 图层（非 Dialog，可采样 rootBackdrop）：背景随进度渐显实时模糊、卡片半透明模糊玻璃；预览占位图标为 `AppSymbol.QrCode`；弹层显示期间 `SecureScreen` 防截屏、前台每 60 秒刷新二维码；电费经 `ElectricRepository.refreshIfStale`。
- **校园卡缓存**：`CardStore` 在 `campus_card_cache_prefs` 明文缓存最近余额快照（账号、卡片、余额、更新时间、最近交易 deals）与 `has_session` 标记，`CardController` 启动首帧从缓存 hydrate 并后台静默刷新，首页余额显示 `截至 MM-dd HH:mm`；本地时间 0:00–6:00 校园卡服务休市（`CardController.isServiceClosed()`）：只读缓存、视为已登录、不刷新不报错，校园码照常刷新，`CampusCardScreen` 显示中性休市提示并在 6:00 后自动恢复；统一认证登录成功后由应用级作用域 `loginWithWebTokenAsync` 保存 etToken 并强制刷新一次校园卡快照（不随页面销毁取消），`sessionMutex`/`qrMutex`/`sessionGeneration` 保护会话切换与并发二维码刷新；`refreshQr` 在内存 token 为空时自动从已存会话恢复，无会话时展示未登录错误；退出登录/会话过期清除快照。
- **校园 VPN（VpnScreen，组件 Tab 子页 embedded）**：第一项为 VPN 手动总开关（唯一连接/断开入口，申请系统 VPN 授权后由 `CampusVpnService` 启动 specialUse 前台服务并在通知栏显示运行状态），第二项为门户登录；门户登录支持「保存密码 / 自动登录」（`VpnPrefs` 存于 `vpn_portal_prefs`，密码经 SecurePrefs Keystore AES/GCM 加密，关闭「保存密码」同时清除账号、密码与自动登录；自动登录仅自动提交门户登录，不会自动连接 VPN，图形验证码仍需手动输入）；支持 Radius 二次认证、服务器证书指纹展示与重置；门户 HTTPS 与 L3IP TLS 均使用自签名证书，采用 `VpnCertPinning` 的首次信任（TOFU）SHA-256 指纹固定校验。L3IP 隧道（`L3ipTlsClient`，`useL3ipSessionId=true`）使用 32 字节 SessionId（`L3IP`+28×0）+ TLS 1.1 + TLS_RSA_WITH_RC4_128_SHA(0x0005)（RC4-SHA+SCSV，TLS1.0/1.1 PRF 与 MD5\|\|SHA1 Finished）；普通 HTTPS 取 ECAgent SessionId 仍走 TLS 1.2 ECDHE-RSA-AES128-GCM-SHA256。建 tun 前通过非 VPN 网络预先解析服务器地址（优先 IPv4），query/rx/tx 三条连接复用该地址，避免 tun 建立后默认路由把 DNS 包送入隧道、而 tx 线程尚未消费 tun 导致的解析死锁；rx/tx 握手阶段 12s 读超时、握手成功后切回阻塞，错误日志含异常类型与回包 hex，`VpnRuntime` 日志同步写入 AppLogger（tag `CampusVpn`，脱敏，不记录 token/密码）。tx 流只转发源地址为本次分配 IP 的 IPv4 包：tun 接口会自动产生 IPv6 链路本地/MLD 包，且 VPN 刚建立时可能混入残留底层网卡源地址的包，L3IP 网关收到非隧道包会直接关闭 tx 连接（表现为 tx 流 Broken pipe 重试超限）。协议已通过匿名 Python 握手/记录层与真实账号报文验证；debug 包实测过滤后 tx/rx 流可持续保持不再出现 Broken pipe。服务端下发路由/DNS（参考 EasyConnect）：登录后 `VpnLoginClient.fetchServerConfig()` 用普通 TLS 连接（Cookie TWFID）请求 `/por/conf.csp?type=cs` 与 `/por/rclist.csp?type=cs` 并完整读取 HTTP 正文（支持 Content-Length / chunked / Connection: close，总超时约 8s，失败返回 null 不阻塞连接）；`VpnServerConfigParser` 兼容元素格式（`<Rc><ips><host_from>/<host_to>`、`<Dns><dnsserver>/<filter>/<data>`）与属性格式（`<Rc host="a~b;a/24;域名;URL"/>`、`<Dns dnsserver=".." data=".."/>`），IP 范围经 `Ipv4Cidr.rangeToCidrs` 转最小 CIDR（排除 127.0.0.0/8），conf.csp 的 `iptunDns`/`iptunDnsBak` 作为 DNS 兜底。`startIntent(config)` 通过 `EXTRA_ROUTES`/`EXTRA_DNS_SERVERS`/`EXTRA_DNS_FILTER`/`EXTRA_DNS_HOSTS` 传给 `CampusVpnService`：tun `addRoute` 仅使用服务端下发的 CIDR，并为每个服务端 DNS 补 /32 路由；未获取到服务端路由时回退全量隧道 0.0.0.0/0（日志写明兜底）。`CampusVpnService.DEFAULT_DNS_SERVERS`（202.119.104.10、202.119.104.12、210.29.128.2）仅在配置缺失时兜底。L3IP 网关转发 UDP DNS 无回包，因此 DNS 不走隧道也不等待隧道回包：`txLoop` 遇到 tun 的 IPv4 UDP/53 查询时不写入 L3IP tx 流，直接派发到 DNS 线程池（`ensureDnsExecutor`，`dispatchDnsQuery`），经 `DirectNetwork.selectDirectNetwork()` 选非 VPN 网络调用 `DnsForwarder.queryDirect` 走直连 TCP DNS：先查服务端 `<Dns><data>` 静态 hosts（A 查询本地构造应答），再按服务端 `<Dns><filter>` 域名通配规则（`*`/`?`，空或 `*` 匹配全部）决定走服务端下发 DNS 还是公网 `223.5.5.5`/`114.114.114.114`，全部上游失败返回 SERVFAIL；响应经 `DnsPacket.buildResponse` 写回 tun（`tunWriteLock` 与 rxLoop 互斥），非 DNS 包仍按源 IP 过滤后写入隧道；`stopTunnel` 关闭线程池；日志只记 `vpn_log_server_config` / `vpn_log_dns_forward_failed` 脱敏信息（不打印 XML 正文、token、Cookie）；完整端到端上网体验待用户真机验证。
- **课表（ScheduleScreen）**：自绘 7 列周视图网格、课程卡片、周次切换（Nexio 风格，不用通用组件替代）；未登录/会话过期时仅提示并跳转「设置 → 账号 → 账号信息」，页面内不再提供登录弹窗。
- **统一认证登录入口**：全应用唯一登录入口在「设置 → 账号 → 账号信息」的「登录状态」分组（`stg_unified_login_title`），点击弹出 `UnifiedAuthWebViewDialog(mode = AuthWebMode.Combined)`，同一 WebView/CAS 会话一次完成校园卡 + 课表两个服务登录（先跑校园卡 probe 取 etToken/AccNum，再跳到课表 service 取 Cookie，15s 超时兜底仅回校园卡结果）；已登录时同一行用于重新登录，退出登录仍在「其它操作」。`UnifiedAuth` 额外用 SecurePrefs 加密保存 CAS 域 SSO Cookie（`cas_sso_cookies`，如 CASTGC），登录/静默续期时回灌并在认证页加载后回写；`ScheduleApi` 仅当 WebView 明确停在认证页时才判 `AUTH_EXPIRED`；`ScheduleController` 过期后前台每 5 分钟自动尝试静默续期。退出登录清除校园卡/统一认证会话、校园卡保存密码与 WebView 数据（`WebSessionCleaner.clearAll()`），不清除校园 VPN 保存的账号密码。课表页、校园卡页、用水码页只提示并跳转账号信息，不再各自提供登录操作；OOBE 不含登录入口。从其它页面的「前往登录」跳转到账号信息时（`loginFlowActive`），登录弹窗关闭或完成后自动返回来源页面；从设置正常进入账号信息则停留在本页。
- **Nh 专有能力**：课表自绘网格、电费逐级下拉、桌面小组件、`SecureScreen` 防截屏、敏感剪贴板标记、校园 VPN、调试页（release 为诊断日志页）。
- **电费选宿舍**：`OverlayDropdownPreference` 逐级下拉——公寓（仙林默认 / 随园）→ 区/宿舍楼 → 宿舍楼 → 层（或单元）→ 宿舍号，按拼音排序，L1/L2 自动解析与单项跳过，选定后「添加并查询电量」保存。
- **网络**：多数接口仅校园网开放且部分要求明文 HTTP。`DirectNetwork` 绑定非默认网络直连，`NnuApiSigner` 生成时间戳签名；`network_security_config.xml` 默认禁明文并仅信任系统 CA，仅对 `njnu.edu.cn`、`nnu.edu.cn` 与 `202.119.107.126` 放行明文；WebView 登录遇到证书错误会阻止加载；校园 VPN 门户与隧道服务器使用自签名证书，走 `VpnCertPinning` 的 TOFU 指纹固定校验。
- **统一认证**：只通过 `AuthWebViewDialog`（唯一外部调用方 `AccountScreen`，`AuthWebMode.Combined`）走 CAS，不保存统一认证密码；退出时 `WebSessionCleaner.clearAll()` 清 WebView 数据。校园卡走统一认证 SSO（`easytong_app/h5/h5FunctionList/SSO2H5`），从一卡通 H5 会话取 etToken，提取值统一经 `sanitizeWebValue()` 做 URL decode/去引号/trim；Combined 模式课表阶段保留已拿到的校园卡结果，已配置校园卡却未取得 etToken 时明确报错不静默跳过；`Card` / `Schedule` 模式保留可用但外部不再调用。
- **校园码**：校园卡页顶部「校园码」来自 easytong 校园卡 H5 的 `POST /getH5QRCode`（`AccNum` + etToken 签名），响应 `qRCode` 用 zxing 生成二维码；区块默认折叠，点击标题行展开/收起（状态在分段切换后保持），仅展开时生成位图并每 60 秒自动刷新，点击二维码立即刷新；会话过期仅提示并跳转「设置 → 账号 → 账号信息」登录。
- **课表数据**：`xscxkb.do`（不传 SKZC 拉整学期）→ `courses`；`xsdkkc.do`（「我的调课」01 换课/02 停课/03 补课）→ `changes`；`xswpkc.do` → `unscheduled`。`ScheduleEndpoint` 含 `changePath`/`unscheduledPath`（旧配置一次性迁移）。`ScheduleSnapshot` 存原始数据，运行时 `ScheduleAdjuster.adjustCourses()` 计算实际课程；`stableKey()` = `KCH|KXH`（回退 `name|teacher`）；解析清洗 `"null"`、去重、教师去 `/工号`。自定义名存 `schedule_name_prefs`（键 `"$term|$stableKey"`），不随登出清除；颜色按 stableKey 取色。
- **课表会话**：`ScheduleUiState.sessionValid = loggedIn && !sessionExpired`，过期以黄色横幅提示（不遮挡课程）；首页与账号页同步显示。直连请求用 `DirectHttpClient.requestFollowing` 跟随 3xx 并合并 `Set-Cookie` 回写 `AuthSessionStore`；`ScheduleParser.classifyResponse` 仅认证跳转/401/403/明确登录页判 `AUTH_EXPIRED`，空响应/5xx/非 JSON 归 `TRANSIENT`，JSON 非 0/1 归 `API_ERROR`；失败时先 WebView 同源 fetch 兜底。`ScheduleController.ensureFresh()` 每 10 分钟静默 GET 保活（单探测、不改缓存、普通错误不置过期）。日志只记接口名、HTTP code、host、长度、分类与 Cookie 条数。
- **小组件**：`ElectricWidgetProvider`（RemoteViews），仅由系统 `APPWIDGET_UPDATE` 与内部 `updateAll()` 触发（已移除外部广播入口）。
- **未移植**：XMillet 的墓碑/进程/策略/VM 等与校园功能无关模块。

## 6. UI 规范（必须遵守）

**全部 UI 统一使用 Miuix + XMillet 框架**。不要恢复已删除的 `ui/components/` 与 `Style*` 薄封装；不要引入 Material 3 UI 控件（`material3` 仅取壁纸动态色）。

- 主题入口 `CampusHelperTheme(themeState = state.themeState)`，根节点 `MiuixTheme`；颜色取 `MiuixTheme.colorScheme`，文字取 `MiuixTheme.textStyles`。
- 控件直接用 Miuix 原生组件（`Button`/`TextButton`/`IconButton`/`TextField`/`Switch`/`Checkbox`/`RadioButton`/`Card`/`BasicComponent`/`ArrowPreference`/`SwitchPreference`/`OverlayDropdownPreference`/`SmallTitle` 等）。
- XMillet 移植层：`ui/util/`（`GlassBars`、`BlurExt`、`PopupMenus`、`TopLayer`、`DualPane` 等）；`ui/component/`（`BottomBarMiuix`、`FloatingBottomBar` + `liquid/`、`MiuixWidgets`、`MiuixSettings`、`FoldablePreferenceCard`、`ProgressiveDialogLayout`、`DialogBackHandler`、`ColorPickerSheetMiuix`、`XMilletIcons`、`HomeCards`、`effect/`）。
- 页面顶栏统一 `BlurredBar + MilletTopAppBar + contentScrolledSignal`；弹出菜单走 `Placement`/`PopupMenus` + `LocalPopupMenuBackdrop`/`LocalTopLayer`（`TopLayerHost` 在 `MainPage` 根层）。
- 新设置项写入 `UiThemeState`（`ui_*` 键），模糊档位读 `LocalBlurMode`，菜单材质读 `LocalPopupMaterial`。
- 每个主 Tab 独立 `MiuixScrollBehavior`，顶栏放在 `layerBackdrop` 录制范围之外。
- **页面底色用 `surface`（`Scaffold` 默认），卡片用 `surfaceContainer`，不要用 `background` 作页面底色**：暗色/浅色下 `background` 都与 `surfaceContainer` 同色，关闭背景模糊时会导致卡片与页面背景无对比、可读性低（见 XMillet 各页面）。
- 仅当 Miuix 无对应组件时才允许最小封装（如课表网格、OOBE 圆形玻璃按钮），并注释原因；确认弹层因 `OverlayDialog` 真机不显示可保留页内遮罩并注释。

## 7. 踩过的坑（重要）

1. **RenderThread 递归崩溃**：模糊顶栏不要放进 `Modifier.layerBackdrop(backdrop)` 包裹的 Box；`popupBackdrop` 录制层同样不能包含模糊顶栏。否则 `prepareTreeImpl` 递归 512 层后 native SIGSEGV。
2. **不要 `rm -rf` 其他 App 数据目录**：曾因 `cp -a` 不保留 SELinux 标签导致目录变成 `system_data_file:s0`；修复用 `chcon -R u:object_r:app_data_file:s0:cXX,c257,c512,c768 <dir>`。操作前先备份并确认标签。
3. **系统设置必须还原**：截图临时把 `animator_duration_scale`/`transition_animation_scale`/`window_animation_scale` 设 0，结束前三个都恢复 `1.0`。
4. **组合期不要做重活**：主线程读盘、Keystore 解密、遍历 cache 会掉帧；读盘放 `Dispatchers.IO`，已有 `SecurePrefs` 缓存、异步计算、主页快照缓存。
5. **`OverlayDialog` 真机不显示**：确认弹层用 `GlassBottomSheet` / `MiuixConfirmDialog` 或页内遮罩。
6. **`MiuixScrollBehavior` 不能跨 Tab 共用**。
7. **预测性返回切换需 `Activity.recreate()`**，否则返回通道不即时生效。
8. **旧默认值迁移**：默认底栏为 Miuix 玻璃（1）；旧版错误落盘值用 `AppearanceUpgradeRules.KEY_FLOATING_BAR_STYLE_MIGRATED` 回收。宽屏侧栏全新安装默认开、旧升级按 `smallestScreenWidthDp >= 600` 判断。
9. **HyperOS「其他权限」页无法由第三方直达**（signature 级 `SYSTEM_PERMISSION_DECLARE`）：统一走 `miui.intent.action.APP_PERM_EDITOR` 打开应用权限页，由用户点「其他权限」开「桌面快捷方式」（AppOps 10017）。
10. **玻璃弹层/下拉必须经 `TopLayer` 提升到 `TopLayerHost`**，否则在捕获层内自采样变透明；下拉统一走 `MilletGlassDropdownPreference`（`ui/util/PopupMenus.kt`）。
11. **生活用水码字段**：`ranValidTime` 为单码有效期（分钟，10080=7天），`ranValidTimes` 为当前码可用次数，`ranGetTimes` 为今日剩余获取次数（0 不可再获取），`ranIntervalTime` 为最小间隔（秒）。
12. **课程详情底部面板不要用 `GlassBottomSheet`**（真机会透明）：现用不透明 Miuix `Card` + `AnimatedVisibility` 动画，底部内边距取 `bottomContentPadding` 避开悬浮底栏。
13. **课表 Cookie 回写 / 静默续期**：见 §5「课表会话」；日志禁止输出 Cookie 值或响应 body。
14. **新增依赖后首次构建需联网**，`--offline` 会缺缓存。
15. **`git commit` 不要带 `*NOTES.md`**；不要写明文盐值、口令、Cookie、token。
16. **ehallapp 瑞数 WAF**：会给 XHR 追加动态参数 `ua6R2Qbf`，外部直连返回 403，必须通过已加载页面的 WebView 上下文发请求；任何一卡通二维码内容属于敏感信息，不要在日志里打印。
17. **VPN 建 tun 后不要做域名解析**：`CampusVpnService` 建 tun 前（默认路由未生效）就要解析好服务器地址并传给 `L3ipTlsClient`；建 tun 后再 `InetAddress.getByName` 会把 DNS 包送进 tun，而消费 tun 的 tx 线程尚未启动，形成死锁/超时，表现为「tx 流重试次数超限」。
18. **L3IP tx 流只能发送隧道 IPv4 包**：Android tun 接口会自动产生 IPv6 链路本地/MLD 包（`ver=6`），VPN 建立瞬间还可能混入源地址仍是底层网卡 IP 的 IPv4 包；这些包发给 L3IP 网关会导致服务器立即关闭 tx 连接，客户端表现为写包时 `Broken pipe`、重试耗尽。txLoop 必须过滤：仅转发 `version==4` 且源 IP 等于本次 query-ip 分配 IP 的包。
19. **统一认证回调不要绑定页面作用域**：`AccountScreen` 登录完成后的校园卡会话保存/刷新必须由 `CardController` 的应用级作用域执行，否则登录弹窗关闭/页面返回会取消协程，出现 token 已保存但快照和二维码未刷新；页面销毁后回调也不要再触发返回。

## 8. 验证方法（真机）

**先在后台虚拟屏操作，不打扰主屏。**

```sh
am force-stop io.github.xinya28.Nh
logcat -d -b crash | tail -30
logcat -d | grep -E "FATAL|AndroidRuntime" | tail
dumpsys gfxinfo io.github.xinya28.Nh | grep -E "Janky|Missed|Slow"
ls /data_mirror/data_ce/null/0/io.github.xinya28.Nh/shared_prefs/
```

- 截图/UI 树：`observe_screen(include_screenshot=true)`；操作优先 `tap_element`，坐标看截图用 normalized 坐标。
- 虚拟屏动画卡住时可将三个动画 scale 临时置 0，结束前恢复 1.0。
- 关键回归路径：启动 → 引导（Startup → 免责声明 → 隐私与协议 → 权限获取 → 完成）→ 主页卡片跳转 → 4 Tab 切换（主页/组件/课程表/设置）→ 组件分类列表页 → 四个组件子页（校园卡/宿舍电表/用水码/校园 VPN，返回回到分类页）→ 设置各入口 → 个性化/主题设置 → 账号信息 → 通知/隐私与权限/开发者选项二级页/关于 → 电费选宿舍下拉（隐藏组件顶栏与底栏）→ 课表/校园卡/用水码。
- 性能基线：虚拟屏 debug 冷启动 `am start -W` 约 0.95–1.02s；切 Tab Janky <1%、Missed Vsync 0；`logcat -b crash` 为空。

## 9. 安全设计（勿破坏）

- `SecurePrefs` Keystore AES/GCM 加密敏感存储；`android:allowBackup="false"`。
- `network_security_config.xml` 默认禁明文、仅信任系统 CA（不信任用户 CA），仅校园域名与 `202.119.107.126` 放行明文。
- 校园 VPN 门户与隧道服务器使用自签名证书，`VpnCertPinning` 以叶证书 SHA-256 指纹做首次信任（TOFU）固定，指纹不一致拒绝连接；用户可在 VPN 页重置证书信任。
- 校园 VPN 保存的账号与密码通过 SecurePrefs Keystore AES/GCM 加密存于 `vpn_portal_prefs`，关闭「保存密码」即清除账号、密码与自动登录；账号信息页退出登录不会清除该数据。
- 校园卡余额快照（`campus_card_cache_prefs`）为明文缓存，不含密码或登录令牌，退出登录/会话过期时清除。
- 生物验证功能当前暂时隐藏：`SettingsScreen.SHOW_BIOMETRIC_SETTINGS = false`（入口不显示）与 `CampusHelperApp.ENABLE_BIOMETRIC_GATE = false`（停用 `BiometricGate` 门禁）；代码、路由与文案保留，改回 true 可恢复。
- WebView 调试仅 debug 包启用；release 关闭文件/跨源访问、收紧混合内容、启用 Safe Browsing；系统备份与设备迁移通过 `allowBackup=false` + `data_extraction_rules.xml` 全量排除；FileProvider 仅暴露 `cache/exports/`；AppLogger 日志输出先脱敏且 release 仅 WARN+ 到 logcat。
- `SecureScreen`（`FLAG_SECURE`）用于组件 Tab（停稳时统一由 `SecureScreenWhenSettled` 控制）与用水码/校园卡等敏感页，离开页面移除。
- 复制用水码/接口配置时给 `ClipData` 打 `EXTRA_IS_SENSITIVE`。
- 日志脱敏：`debug/LogRedactor.kt` 在 `AppLogger` 写缓冲/文件/导出前统一脱敏；`AuthWebViewDialog` 输出 URL 前去掉 query/fragment；调试页顶部有安全提示卡，导出/分享前有确认弹层。新增日志入口必须走 `AppLogger`。release 下设置页隐藏「调试」入口、改为「诊断日志」，隐藏日志等级与最近日志列表，保留导出/分享/清空日志与系统信息；`AppLogger` 记录（内存缓冲、本地文件、logcat）与崩溃处理器及脱敏策略在 release 下保持不变。
- 小组件已移除外部可广播触发的刷新 action。
- 签名盐值与 UWC 口令只存在于本地 `secrets.properties` 与 `BuildConfig`，不要写回源码或文档。

## 10. 外部参考

- [njnu-app-api](https://github.com/xinya28/njnu-app-api)：接口调研与电费小组件（GPL-3.0 脱敏归档）。
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)：HyperOS 风格 Compose 组件库（Apache-2.0）。
- [univers629/XMillet](https://github.com/univers629/XMillet)：UI 框架与交互逻辑来源（GPL-3.0）。
- [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule)：课表页样式参考。

## 11. 发布规范

- 工作流：`.github/workflows/release.yml`（push tag `v*` 或手动触发）；说明脚本 `.github/scripts/release-notes.sh`（优先读取仓库根目录 `RELEASE_NOTES.md` 作为更新内容；无该文件或为空时回退到上一 tag..HEAD 提交，过滤文档/内部工程类提交，保留功能性提交、去掉短 hash，不限条数）。
- 发版前在 `RELEASE_NOTES.md` 写面向用户的更新内容，以功能性更新（用户可感知的功能/改进/修复）为主、不限条数、简洁表述即可，不要为凑数写无关或内部细节（不要内部技术流水账），更新内容按 `### 更新`、`### 改进`、`### 修复`、`### 移除` 分子标题（按需）；性能类改动归入改进，不归修复；界面/交互类改动只写“界面改进”或“交互改进”，不展开细节；Release 会自动使用；发下一版前替换为新内容。
- Release 正文格式参照 ClassIsland releases：预发布顶部 `> [!caution]` 警告块；更新内容使用 Emoji 子标题（`## 🚀 新增功能与优化` / `## 🐛 Bug 修复` / `## ⚠️ 破坏性更改` / `## 🧹 改进` / `## 🗑️ 移除`，条目 `- 【模块】...`）；文末自动生成 `## 校验和与下载链接`（文件名 + SHA-256 表格）与 `## 已通过测试平台`（自动取自 README「测试环境」）。
- 正式 Release 不放 debug 包；不稳定开发分支（手动触发时非 `main` 或勾选 `prerelease`）发 prerelease（tag `<TAG>-pre` 或 `<TAG>-pre-<分支名>`）。
- 发布标题统一 `版本号-versionCode`；按 ABI 分流（`arm64-v8a` 64 位、`armeabi-v7a` 32 位）：预发布资产 `Nh_<versionCode>_android_<abi>_release.apk` / `Nh_<versionCode>_android_<abi>_debug.apk`，正式 Release 仅 `Nh_<versionCode>_android_<abi>.apk`（不放 debug 包）；同 tag 预发布构建会先删除旧 release/tag 只保留本次 4 个 APK。
- `*NOTES.md`、secrets、local、toolchain 等不入库。

## 12. 协作约定

- 所有改动先在 `dev` 分支开发、验证，再合并/快进到 `main`（正式分支）；不要直接在 `main` 开发。
- 提交信息统一中文（如 `修复：...`、`文档：...`、`界面：...`）。
- `*NOTES.md` 是过程笔记，已 `.gitignore`；长期有效内容写入 HANDOFF 或 TASKS。
- 不要把 token / 密码 / 凭据写入仓库、remote URL、文档或记忆。
- 许可 **GPL-3.0-only**（见 `LICENSE`），新增代码/资源须兼容并保留署名。
- 文档只写校园助手核心功能，保持简洁、脱敏。
- 改动界面后在普通手机浅色/深色各看一遍；性能改动用 `dumpsys gfxinfo` 对比。
