<!--markdownlint-disable MD033 MD041 -->

<div align="center">

# NNU Helper

### 南京师范大学校园助手 · Android / Jetpack Compose

![powered by dsh](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)
![platform](https://img.shields.io/badge/platform-Android_8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![language](https://img.shields.io/badge/language-Kotlin%20%26%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![ui](https://img.shields.io/badge/UI-Miuix_%26_XMillet-blue?style=flat-square)
![license](https://img.shields.io/badge/license-GPL--3.0--only-orange?style=flat-square&logo=gnu&logoColor=white)

NNU Helper 面向南京师范大学（NNU），把课表、校园卡、宿舍电费与生活用水码收进一个 Android App。<br>
应用图标采用元素周期表 113 号元素 **Nh（Nihonium）** 方块样式，对应仓库名 `Nh`。

</div>

> [!WARNING]
> **免责声明**
>
> 本项目为个人学习用非官方校园辅助工具，与南京师范大学官方无关。接口协议来自公开页面与客户端行为分析，可能随学校系统更新失效。<br>
> 账号、Cookie 等仅保存在本机应用私有目录，请勿在公共设备上保持登录。

> **AI 声明**：本项目由 AI 智能体接管与维护，界面与交互逻辑整体移植自 [XMillet](https://github.com/univers629/XMillet)。代码与文档可能存在错误、过时或未经复核的内容，账号登录、接口调用等请自行核对，后果由使用者承担。

## 功能

### 课表
- 周视图 7 列网格、节次时间、午/晚休分隔、课程卡片与当前节次高亮；左右滑动或点箭头切换周次
- 点击课程查看时间、地点、教师、周次；课程名称可自定义并还原默认名（本地按学期保存）
- 统一身份认证 WebView 登录，本地缓存课表，退出登录清理会话
- 换课通知：读取「我的调课」自动调整课表（01 换课 / 02 停课 / 03 补课），顶部可展开查看
- 未排节次课程：展示网络、集中实践等课程

### 校园卡
- 显示主钱包余额、卡片信息与最近交易记录，支持多钱包
- 统一身份认证 SSO 登录，从一卡通 H5 会话获取令牌

### 宿舍电费
- 当前宿舍剩余电量、多宿舍管理与手动刷新
- 按 公寓 → 区/宿舍楼 → 宿舍楼 → 层（部分为单元）→ 宿舍号 逐级下拉选择（按拼音排序）
- 桌面小组件：显示剩余电量，支持点击刷新与低电量提示

### 生活用水码
- 查询当前水码、剩余有效期、每个水码可用次数与今日剩余获取次数
- 获取新码前二次确认（消耗 1 次今日次数；次数用完不再请求，自动路径从不调用）

### 外观与体验
界面与交互对齐 XMillet（基于 Miuix），仅适配普通手机布局：

- 三档悬浮底栏：经典底栏 / Miuix 玻璃 / iOS 液态玻璃（可拖拽切换与折射高光）
- 背景模糊三档（关闭 / 高斯 / 渐进），玻璃顶栏与内容滚动联动；弹出菜单材质两档（玻璃 / 纯色）
- 主题取色：Monet 壁纸取色 + 16 预设强调色 + HSV 色盘 + 10 种调色板风格 + Spec2021 / Spec2025 + AMOLED 纯黑
- 深色模式（跟随系统 / 浅色 / 深色），旧版外观设置自动迁移
- 预测性返回、横移返回手势、返回动画与退出方向
- 启动动画（`Nh` 展开为 `NNU Helper` 字标）、玻璃弹窗、OOBE 与关于页光效背景
- 设置页：外观分组 + 通用（账号信息、通知、隐私与权限）+ 更多（其他、调试、关于）
- 关于页：系统与环境、开源许可、开源地址与隐私说明

### 数据与隐私
- 账号、课表、电费房间等仅保存在本机应用私有目录
- 敏感配置使用 Android Keystore AES/GCM 加密存储，禁备份
- 用水码与校园卡页防截屏，复制敏感内容不显示预览
- 仅对校园内网域名放行明文 HTTP
- 首次引导的权限步骤：点击对应项后才向系统申请（通知权限 / 桌面快捷方式权限）；「设置 → 隐私与权限」可再次申请

## 开始使用

- 系统要求：Android 8.0（API 26）及以上；`versionName 1.1.0`（`versionCode 2`），compileSdk / targetSdk 37
- 首次引导流程：Startup → 免责声明 → 隐私与协议 → 权限获取 → 统一认证登录 → 完成
- 发布产物为压缩后的 release APK（R8 代码压缩与资源缩减，规则见 `app/proguard-rules.pro`）；当前仍沿用 debug keystore 签名（非正式发布密钥），正式签名与版本号策略见 [TASKS.md](TASKS.md)

> [!NOTE]
> 应用内不内置签名盐值与接口固定口令。克隆后可直接构建，预设值为空，电费与用水码需本地配置 `secrets.properties` 后使用，见[构建](#构建)。

## 构建

需要 JDK 21 与 Android SDK（compileSdk 37）：

```bash
./gradlew --no-daemon :app:assembleDebug
./gradlew --no-daemon :app:assembleRelease
```

产物：`app/build/outputs/apk/debug/app-debug.apk` 与 `app/build/outputs/apk/release/app-release.apk`。

- 签名盐值与协议固定口令通过仓库根目录 `secrets.properties`（或同名环境变量）在构建期注入 `BuildConfig`，不要提交：

```properties
NNU_SIGN_SECRET=<电费接口签名盐值>
NNU_UWC_DES_KEY=<生活用水协议 3DES key>
NNU_UWC_MERCHANT_KEY=<生活用水签名 merchantKey>
```

- 部分环境用 `toolchain.env` 设置 `JAVA_HOME` / `ANDROID_HOME` / `GRADLE_USER_HOME`；`toolchain.env`、`local.properties`、`secrets.properties` 均不入库。
- 若 `gradle-wrapper.properties` 的 `distributionUrl` 指向本机 zip，换机器时改为官方地址 `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`。
- 发布：GitHub Release 资产命名 `Nh-<versionName>-<commit短号7>-release.apk` / `Nh-<versionName>-<commit短号7>-debug.apk`；正式 Release 可含 release + debug 包，不稳定开发分支产物放 prerelease；说明由 `.github/scripts/release-notes.sh` 生成（更新内容 + SHA-256 校验值）。

## 目录

| 路径 | 内容 |
|---|---|
| `ui/` | `CampusHelperApp`、`MainActivity`、`AppState`、`HomeScreen.kt`（4 Tab Pager + 底栏 + NavDisplay）、`SplashScreen`、`AppTheme.kt` |
| `ui/theme/` | `XMilletTheme.kt`（`UiThemeState`、`CampusHelperTheme`、预测性返回）、`BlurMode`、`Colors`、`PopupMaterial`、`AppearanceUpgradeRules`、`UiPrefsKeys`、`MotionTokens` |
| `ui/util/` | `GlassBars`、`BlurExt`、`PopupMenus`、`TopLayer`、`DualPane`、`CardClickLock`、`TextUtil`、`PredictiveBackController`、`AboutPhoneUtils`、`Motion`、`SecureScreen`、`Ticker`、`TopAppBarScroll` |
| `ui/component/` | `BottomBarMiuix`、`FloatingBottomBar`（+ `liquid/`）、`MiuixWidgets`、`MiuixSettings`、`FoldablePreferenceCard`、`ProgressiveDialogLayout`、`DialogBackHandler`、`ColorPickerSheetMiuix`、`XMilletIcons`、`HomeCards`、`effect/` |
| `ui/navigation/`、`ui/screen/` | `BackAnimation`、`Navigator`；`ThemeSettingsScreen.kt` |
| `ui/screens/` | 首页、课表、校园卡、电费、用水码、设置、账号、通知、隐私与权限、其他、调试、接口设置、VPN、关于等 |
| `ui/oobe/` | `OobeScreen`（Startup → 免责声明 → 隐私与协议 → 权限获取 → 统一认证登录 → 完成） |
| `feature/` | 业务逻辑：`schedule`、`card`、`water`、`auth`、`config`、`vpn` |
| `electric/`、`net/`、`security/`、`widget/` | 电费查询与存储；直连校园网与接口签名；加密存储与会话清理；电费桌面小组件 |

## 开发文档

| 文档 | 内容 |
|---|---|
| [HANDOFF.md](HANDOFF.md) | 交接手册：代码地图、架构、构建安装、验证、踩坑 |
| [TASKS.md](TASKS.md) | 任务清单：未完成事项与优先级 |
| [AGENTS.md](AGENTS.md) | AI 智能体 / 新协作者入口与硬性约定 |

## 引用与致谢

| 项目 | 链接 | 用途 |
|---|---|---|
| njnu-app-api | [xinya28/njnu-app-api](https://github.com/xinya28/njnu-app-api) | 南师大接口调研、脱敏接口资料与电费小组件 |
| XMillet | [univers629/XMillet](https://github.com/univers629/XMillet) | UI 框架与交互逻辑来源（主题、底栏、侧栏、玻璃顶栏、设置/关于页、OOBE 光效、返回动画，已整体移植） |
| KernelSU | [tiann/KernelSU](https://github.com/tiann/KernelSU) | 底栏、主页卡片与滚动折叠参考 |
| Miuix | [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | HyperOS 风格 Compose 组件库、模糊与玻璃依赖 |
| Nexio 课程表 | [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule) | 课表周视图网格与课程卡片样式参考 |
| ClassIsland | [ClassIsland/ClassIsland](https://github.com/ClassIsland/ClassIsland) | README 版式参考 |
| HyperCeiler | [ReChronoRain/HyperCeiler](https://github.com/ReChronoRain/HyperCeiler) | OOBE 光效背景与设备信息读取参考 |
| InstallerX-Revived | [wxxsfxyzm/InstallerX-Revived](https://github.com/wxxsfxyzm/InstallerX-Revived) | 关于页滚动折叠参考 |
| Roboto Flex | — | 元素 Nh 图标字形轮廓（OFL-1.1） |

## 开源许可

本项目以 **GNU General Public License v3.0（GPL-3.0-only）** 发布，全文见 [LICENSE](LICENSE)。

- 界面与交互框架移植或改写自 XMillet 与 KernelSU（均为 GPL-3.0），按 GPL-3.0 分发并保留署名。
- 第三方依赖保持各自许可证：Miuix（Apache-2.0）、Jetpack Compose（Apache-2.0）等；`material3` 仅用于壁纸动态取色。
- 图标字形来自 Roboto Flex（SIL OFL-1.1）。

> 提交信息统一使用中文，详见 [AGENTS.md](AGENTS.md)。
