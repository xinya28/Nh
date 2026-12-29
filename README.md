<!--markdownlint-disable MD033 MD041 -->

> [!WARNING]
> **当前是 `dev` 开发分支**：内容可能随时变动、未经完整验证、不稳定；正式版本请查看 [`main` 分支](https://github.com/xinya28/Nh/tree/main)。

<div align="center">

# NNU Helper

### 南京师范大学校园助手 · Android / Jetpack Compose

![powered by dsh](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)
![platform](https://img.shields.io/badge/platform-Android_8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![language](https://img.shields.io/badge/language-Kotlin%20%26%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![ui](https://img.shields.io/badge/UI-Miuix_%26_XMillet-blue?style=flat-square)
![license](https://img.shields.io/badge/license-GPL--3.0--only-orange?style=flat-square&logo=gnu&logoColor=white)

NNU Helper 是面向南京师范大学（NNU）的 Android 校园助手：把课表、校园卡与宿舍电费收进一个 App。<br>
应用图标采用元素周期表 113 号元素 **Nh（Nihonium）** 的方块样式，对应仓库名 `Nh`。

</div>

> [!WARNING]
> **免责声明**
>
> 本项目为个人学习与非官方校园辅助工具，与南京师范大学官方无关。接口协议来自公开页面与客户端行为分析，可能随学校系统更新而失效。<br>
> 使用中涉及的账号、Cookie、校园卡缓存与可选的校园 VPN 保存密码等仅保存在本机应用私有目录（敏感凭据经 Android Keystore 加密，校园卡余额快照为明文缓存、不含密码或令牌），请勿在公共设备上保持登录状态。

> **AI 声明**：本项目已由 AI 智能体接管与维护。代码与文档可能包含错误、过时或未经复核的内容。涉及账号登录、接口调用等操作请自行核对，据此操作的后果由使用者自行承担。

## 功能

- [x] 自动同步教务课表（支持教务调课、周次切换、自定义课程名）
- [x] 校园卡余额、交易记录与校园码，以及生活用水码
- [x] 宿舍电费查询与桌面小组件
- [ ] 校园 VPN（门户登录、保存密码 / 自动登录、证书指纹固定可用；系统 VPN 隧道与校内 DNS 解析已修复，待真机验证）
- [x] 应用内语言切换（跟随系统 / 简体中文 / English）
- [x] 主题与外观自定义（底栏样式、背景模糊、取色、返回动画）
- [x] 生物验证（开启时进行系统生物识别或锁屏验证）

## 最低运行要求

- 硬件：别炸了就行
- 系统：比OPPO A5新的手机应该都能用（Android 8.0+）
- 网络：手机要能上网；
- WebView：手机浏览器能登录南师的学生事务中心就行；

## 测试环境

| 设备 | 系统 | Android版本 |
|---|---|---|
| REDMI K90 | HyperOS 4.0 | Android 17（API 37） |

## 开发文档

| 文档 | 内容 |
|---|---|
| [todo.md](todo.md) | 跨 Agent 协作待办：需要做的工作先写这里，再在 dev 分支更改、推送并构建 pre |
| [HANDOFF.md](HANDOFF.md) | 交接手册：代码地图、架构、构建安装、验证方法、踩过的坑 |
| [TASKS.md](TASKS.md) | 历史任务清单：未完成事项与优先级 |
| [AGENTS.md](AGENTS.md) | 给 AI 智能体 / 新协作者的入口与硬性约定 |
| [BUILD.md](BUILD.md) | 构建与发布：环境要求、构建命令、密钥配置、发布规范 |

## 引用

| 项目 / 仓库 | 链接 | 用途 |
|---|---|---|
| njnu-app-api | [xinya28/njnu-app-api](https://github.com/xinya28/njnu-app-api) | 南师大 App 接口调研、脱敏接口资料与电费小组件 |
| XMillet | [univers629/XMillet](https://github.com/univers629/XMillet) | UI 框架与交互逻辑参考（主题、底栏、玻璃顶栏、设置 / 关于页、OOBE 光效、返回动画） |
| Miuix | [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | HyperOS 风格 Compose 组件库、模糊与玻璃效果依赖 |
| Nexio 课程表 | [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule) | 课表页面周视图网格、课程卡片与周次切换样式参考 |

## 开源许可

本项目以 **GNU General Public License v3.0 only（GPL-3.0-only）** 发布，全文见 [LICENSE](LICENSE)。

- 允许自由使用、修改和分发本项目；分发衍生作品时须保留版权与许可声明，并以相同许可公开源码。
- 本项目按“现状”提供，不附带任何明示或暗示的担保。
- 第三方依赖与字体、参考项目各自保留其许可：Miuix、AndroidX、Jetpack Compose、Kotlin、ZXing Core 为 Apache-2.0，Roboto Flex 为 SIL Open Font License 1.1，XMillet 与 njnu-app-api 为 GPL-3.0，Nexio 课程表为 AGPL-3.0（仅样式参考）。

## 致谢

- **XMillet**：提供 UI 框架与交互逻辑参考（主题系统、三档悬浮底栏与液态玻璃、玻璃顶栏、设置 / 关于页、OOBE 光效背景、返回动画与预测性返回）。
- **Miuix**：提供 HyperOS 风格 Compose 组件与模糊、玻璃效果。
- **Nexio 课程表**：提供课表页周视图与课程卡片样式参考。
- **njnu-app-api**：提供南师大 App 接口调研与脱敏接口资料。
- **Roboto Flex**：提供元素 Nh 图标使用的字形轮廓（OFL-1.1）。

> 提交信息（commit message）统一使用中文，详见 [AGENTS.md](AGENTS.md)。
