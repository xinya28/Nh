<!--markdownlint-disable MD033 MD041 -->

<div align="center">

# NNU Helper

### 南京师范大学校园助手 · Android / Jetpack Compose

![powered by dsh](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)
![platform](https://img.shields.io/badge/platform-Android_8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![language](https://img.shields.io/badge/language-Kotlin%20%26%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![ui](https://img.shields.io/badge/UI-Miuix_%26_XMillet-blue?style=flat-square)
![license](https://img.shields.io/badge/license-GPL--3.0--only-orange?style=flat-square&logo=gnu&logoColor=white)

NNU Helper 是面向南京师范大学（NNU）的 Android 校园助手：把课表、校园卡、宿舍电费与生活用水码收进一个 App。<br>
应用图标采用元素周期表 113 号元素 **Nh（Nihonium）** 的方块样式，对应仓库名 `Nh`。

</div>

> [!WARNING]
> **免责声明**
>
> 本项目为个人学习与非官方校园辅助工具，与南京师范大学官方无关。接口协议来自公开页面与客户端行为分析，可能随学校系统更新而失效。<br>
> 使用中涉及的账号、Cookie 等仅保存在本机应用私有目录，请勿在公共设备上保持登录状态。

> **AI 声明**：本项目已由 AI 智能体接管与维护，界面与交互逻辑整体移植自 [XMillet](https://github.com/univers629/XMillet)。代码与文档可能包含错误、过时或未经复核的内容。涉及账号登录、接口调用等操作请自行核对，据此操作的后果由使用者自行承担。

## 功能

### 课表

- [x] 周视图课表：7 列网格、节次时间、午休 / 晚休分隔、课程卡片与当前节次高亮
- [x] 左右滑动或点箭头切换周次，点击课程查看时间、地点、教师与周次
- [x] 统一身份认证 WebView 登录，本地缓存课表，退出登录清理会话
- [x] 换课通知：读取「我的调课」并自动调整课表（换课 01、停课 02、补课 03），顶部可展开查看换课通知（8 条）
- [x] 未排节次课程：展示网络、集中实践等未排节次课程（如提高英语(1)导学、军事技能训练）
- [x] 课程名称可自定义并可还原默认名（本地按学期保存，重启保留）；课程详情使用 Miuix 底部面板与滑入/展开动画

### 校园卡

- [x] 显示主钱包余额、卡片信息与最近交易记录
- [x] 登录走统一身份认证 SSO，从一卡通 H5 会话获取令牌
- [x] 支持多钱包与交易记录查看

### 宿舍电费

- [x] 当前宿舍剩余电量、多宿舍管理与手动刷新
- [x] 按公寓 → 区（仙林：东区/西区/南区/北区/新北区/博士楼区/青教公寓）/ 宿舍楼（随园）→ 宿舍楼 → 层（部分楼栋为单元）→ 宿舍号逐级下拉选择（按拼音排序）
- [x] 桌面小组件：显示剩余电量，支持点击刷新与低电量提示

### 生活用水码

- [x] 查询当前生活用水码、剩余有效期，以及每个用水码的可用次数与今日剩余获取次数
- [x] 获取新码前二次确认（会消耗 1 次今日获取次数；今日次数用完时不再发请求，自动路径从不调用）

### 外观与体验

当前界面与交互逻辑整体对齐 XMillet（基于 Miuix 组件库）：

- [x] 三档悬浮底栏：经典底栏 / Miuix 玻璃 / iOS 液态玻璃（支持可拖拽切换与折射高光）
- [x] 宽屏侧栏：≥600dp 使用左侧导航栏替代底栏，样式跟随底栏；设置页 ≥ 阈值自动切换 master-detail 双栏
- [x] 背景模糊三档（关闭 / 高斯 / 渐进），玻璃顶栏折叠与内容滚动联动
- [x] 弹出菜单材质两档：玻璃（采样背景、变形展开）/ 纯色
- [x] 主题取色定制：Monet 壁纸取色 + 16 种预设强调色 + HSV 自选色盘 + 10 种调色板风格 + 颜色规范 Spec2021 / Spec2025 + AMOLED 纯黑
- [x] 深色模式（跟随系统 / 浅色 / 深色），旧版外观设置自动迁移
- [x] 返回与手势：预测性返回、横移返回手势、返回动画三档与退出方向
- [x] 玻璃弹窗 / GlassBottomSheet / 液态玻璃组件与 OOBE、关于页光效背景（GlowBackground / BgEffectBackground）
- [x] 启动动画：`Nh` 展开为 `NNU Helper` 字标
- [x] XMillet 风格设置页（外观分组 + 通用 / 更多分组：账号信息、个性化与主题、通知、隐私与权限、其他、调试、关于）
- [x] 关于页：系统与环境、开源代码许可、开源地址与隐私说明

### 数据与隐私

- [x] 账号、课表、电费房间等数据仅保存在本机应用私有目录
- [x] 敏感配置使用 Android Keystore AES/GCM 加密存储，禁备份
- [x] 用水码与校园卡页防截屏，复制敏感内容不显示预览
- [x] 仅对校园内网域名放行明文 HTTP，其余默认禁止明文
- [x] 首次引导的权限步骤：点击对应权限项后才向系统申请（通知权限 / 桌面快捷方式权限）；「设置 → 隐私与权限」可再次申请未授予的权限

## 开始使用

- 系统要求：Android 8.0（API 26）及以上，compileSdk / targetSdk 37
- 发布产物为压缩后的 release APK（已开启 R8 代码压缩与资源缩减，规则见 `app/proguard-rules.pro`）；当前仍沿用 debug keystore 签名（非正式发布密钥），正式签名与版本号策略见 [TASKS.md](TASKS.md)

> [!NOTE]
> 应用内不内置签名盐值与接口固定口令。克隆仓库后直接构建，预设中的签名密钥为空，电费与用水码等功能需要先在本地配置 `secrets.properties` 才能使用。见[构建](#构建)。

## 构建

需要 JDK 21 与 Android SDK（compileSdk 37）：

```bash
./gradlew --no-daemon :app:assembleDebug
./gradlew --no-daemon :app:assembleRelease
```

产物：`app/build/outputs/apk/debug/app-debug.apk` 与 `app/build/outputs/apk/release/app-release.apk`。
release 构建已开启 R8 代码压缩与资源缩减（`app/proguard-rules.pro` 保留反射、序列化、JS 桥与原生方法等），但当前仍使用 debug keystore 签名，仅用于测试分发，不是正式发布密钥。

GitHub Release 资产命名：`Nh-<versionName>-<commit短号7>-release.apk` / `Nh-<versionName>-<commit短号7>-debug.apk`（正式 Release 可同时包含 release 与 debug 包，不稳定开发分支构建的产物放 prerelease）。

部分环境使用 `toolchain.env` 设置 `JAVA_HOME` / `ANDROID_HOME` / `GRADLE_USER_HOME`，该文件与 `local.properties`、`secrets.properties` 均不入库。

签名盐值与协议固定口令通过仓库根目录的 `secrets.properties`（或同名环境变量）在构建期注入 `BuildConfig`，不要提交该文件：

```properties
NNU_SIGN_SECRET=<电费接口签名盐值>
NNU_UWC_DES_KEY=<生活用水协议 3DES key>
NNU_UWC_MERCHANT_KEY=<生活用水签名 merchantKey>
```

## 目录

| 路径 | 内容 |
|---|---|
| `app/src/main/kotlin/.../ui/` | 根组合（`CampusHelperApp`、`MainActivity`、`AppState`）、主壳 `HomeScreen.kt`（4 Tab Pager + 三档底栏 / 宽屏侧栏 + NavDisplay 返回动画）、`SplashScreen`、`AppTheme.kt` |
| `ui/theme/` | `XMilletTheme.kt`（`UiThemeState`、`CampusHelperTheme`、预测性返回 Dispatcher）、`BlurMode`、`Colors`（16 预设色等）、`PopupMaterial`、`AppearanceUpgradeRules`、`UiPrefsKeys`、`MotionTokens` |
| `ui/util/` | `GlassBars`、`BlurExt`、`PopupMenus`、`TopLayer`、`DualPane`、`CardClickLock`、`TextUtil`、`PredictiveBackController`、`AboutPhoneUtils`、`Motion`、`SecureScreen`、`Ticker`、`TopAppBarScroll` |
| `ui/component/` | `BottomBarMiuix`、`FloatingBottomBar`（+ `liquid/` 液态玻璃）、`MiuixWidgets`、`MiuixSettings`、`FoldablePreferenceCard`、`ProgressiveDialogLayout`、`DialogBackHandler`、`ColorPickerSheetMiuix`、`XMilletIcons`、`HomeCards`、`effect/`（Glow / BgEffect 光效） |
| `ui/navigation/` | `BackAnimation`（返回动画档位）、`Navigator` |
| `ui/screen/` | `ThemeSettingsScreen.kt`（主题设置，照 XMillet 适配） |
| `ui/screens/` | 各功能页与设置子页：首页仪表盘、课表、校园卡、电费、用水码、设置、外观入口、账号、通知、隐私与权限、其他、调试、接口设置、VPN、关于 |
| `ui/oobe/` | `OobeScreen` 引导页（免责声明 → 隐私与协议 → 权限获取 → 统一认证登录 → 完成，不含外观选择） |
| `ui/icons/` | 应用内矢量图标 |
| `feature/` | 业务逻辑：`schedule` 课表、`card` 校园卡、`water` 用水码、`auth` 统一认证、`config` 接口配置、`vpn` 校园 VPN |
| `electric/` | 电费查询与本地存储 |
| `net/` | 直连校园网、电费接口与请求签名 |
| `security/` | 敏感配置加密存储、WebView 会话清理 |
| `widget/` | 电费桌面小组件 |
| `app/src/main/res/drawable/` | 应用图标与 OOBE 标志（元素 Nh 周期表方块，矢量） |

## 开发文档

| 文档 | 内容 |
|---|---|
| [HANDOFF.md](HANDOFF.md) | 交接手册：代码地图、架构、构建安装、验证方法、踩过的坑 |
| [TASKS.md](TASKS.md) | 任务清单：未完成事项与优先级 |
| [AGENTS.md](AGENTS.md) | 给 AI 智能体 / 新协作者的入口与硬性约定 |

## 引用

| 项目 / 仓库 | 链接 | 用途 |
|---|---|---|
| NNU Helper 接口资料（相关仓库） | [xinya28/njnu-app-api](https://github.com/xinya28/njnu-app-api) | 南师大 App 接口调研、脱敏接口资料与电费小组件 |
| XMillet | [univers629/XMillet](https://github.com/univers629/XMillet) | UI 框架与交互逻辑来源：主题系统、三档底栏与液态玻璃、宽屏侧栏、玻璃顶栏、设置与关于页、OOBE 光效背景、返回动画（已整体移植） |
| KernelSU | [tiann/KernelSU](https://github.com/tiann/KernelSU) | 底栏 / 主页卡片与滚动折叠参考 |
| Miuix | [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | HyperOS 风格 Compose 组件库、模糊与玻璃效果依赖 |
| Nexio 课程表 | [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule) | 课表页周视图网格、课程卡片与周次切换样式参考 |
| ClassIsland | [ClassIsland/ClassIsland](https://github.com/ClassIsland/ClassIsland) | README 文档结构与版式参考 |
| HyperCeiler | [ReChronoRain/HyperCeiler](https://github.com/ReChronoRain/HyperCeiler) | OS3 OOBE 光效背景与设备 / 系统信息读取逻辑参考 |
| InstallerX-Revived | [wxxsfxyzm/InstallerX-Revived](https://github.com/wxxsfxyzm/InstallerX-Revived) | 关于页滚动折叠与 Miuix 关于页规范参考 |

## 开源许可

本项目以 **GNU General Public License v3.0（GPL-3.0-only）** 发布，全文见 [LICENSE](LICENSE)。

- 界面与交互框架移植或改写自 [XMillet](https://github.com/univers629/XMillet) 与 [KernelSU](https://github.com/tiann/KernelSU)（均为 GPL-3.0），因此本项目按 GPL-3.0 分发并保留署名。
- 第三方依赖保持各自许可证：[Miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）、Jetpack Compose（Apache-2.0）等；`material3` 仅用于壁纸动态取色（`dynamicLightColorScheme` / `dynamicDarkColorScheme`）。
- 图标字形来自 Roboto Flex（SIL Open Font License 1.1）。

## 致谢

- **XMillet**：提供完整的 UI 框架与交互逻辑：主题系统、三档悬浮底栏与液态玻璃、宽屏侧栏、玻璃顶栏、设置 / 关于页、OOBE 光效背景、返回动画与预测性返回。
- **KernelSU**：提供 Miuix 管理器界面与滚动折叠等交互参考。
- **Miuix**：提供 HyperOS 风格 Compose 组件与模糊、玻璃效果。
- **Nexio 课程表**：提供课表页周视图与课程卡片样式参考。
- **ClassIsland**：提供 README 文档结构与版式参考。
- **HyperCeiler**：提供 OS3 OOBE 光效背景与设备信息读取逻辑参考。
- **InstallerX-Revived**：提供关于页滚动折叠与 Miuix 关于页规范参考。
- **Roboto Flex**：提供元素 Nh 图标使用的字形轮廓（OFL-1.1）。

> 提交信息（commit message）统一使用中文，详见 [AGENTS.md](AGENTS.md)。
