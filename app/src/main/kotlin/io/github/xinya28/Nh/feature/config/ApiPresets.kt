package io.github.xinya28.Nh.feature.config

import io.github.xinya28.Nh.BuildConfig

/** 接口预设。目前仅收录南师大 (NNU)；默认配置为空，不会自动套用。 */
enum class ApiPreset(val title: String) {
    NNU("南师大 (NNU)");

    fun applyTo(current: ApiConfig): ApiConfig {
        return current.copy(
            global = GlobalConfig(
                authLoginUrl = NNU_AUTH_LOGIN_URL,
                userAgent = current.global.userAgent,
                timeoutMs = current.global.timeoutMs,
                electricity = NNU_ELECTRIC,
                card = NNU_CARD,
                schedule = NNU_SCHEDULE,
                water = NNU_WATER,
            ),
            electricity = NNU_ELECTRIC,
            card = NNU_CARD,
            schedule = NNU_SCHEDULE,
            water = NNU_WATER,
        )
    }

    companion object {
        val DEFAULT: ApiPreset = NNU
    }
}

internal const val NNU_AUTH_LOGIN_URL = "https://authserver.nnu.edu.cn/authserver/login?service={service}"
internal const val NNU_CARD_BASE = "http://202.119.107.126/easytong_app"
internal const val NNU_CARD_SSO_SERVICE_URL = "http://202.119.107.126/easytong_app/h5/h5FunctionList/SSO2H5"
internal const val NNU_ELECTRIC_BASE = "http://apppay.njnu.edu.cn:7081"

internal val NNU_PROJECTS_JSON = """
[
  {"itemNum":"34","appNum":"7","name":"仙林学生公寓电控缴费 · 东区学生公寓电费","shortName":"仙林东区"},
  {"itemNum":"30","appNum":"8","name":"仙林学生公寓电控缴费 · 西区学生公寓电费","shortName":"仙林西区"},
  {"itemNum":"31","appNum":"8","name":"仙林学生公寓电控缴费 · 南区学生公寓电费","shortName":"仙林南区"},
  {"itemNum":"32","appNum":"8","name":"仙林学生公寓电控缴费 · 北区学生公寓电费","shortName":"仙林北区"},
  {"itemNum":"35","appNum":"8","name":"仙林学生公寓电控缴费 · 新北区学生公寓电费","shortName":"仙林新北区"},
  {"itemNum":"36","appNum":"7","name":"仙林学生公寓电控缴费 · 博士楼区公寓电费","shortName":"博士楼区"},
  {"itemNum":"90","appNum":"7","name":"仙林学生公寓电控缴费 · 青教公寓电费","shortName":"青教公寓"},
  {"itemNum":"474","appNum":"8","name":"随园学生公寓电控缴费 · 敬师楼博士生公寓电费","shortName":"敬师楼"},
  {"itemNum":"166","appNum":"15","name":"随园学生公寓电控缴费 · 随园一舍学生公寓电费","shortName":"随园一舍"},
  {"itemNum":"167","appNum":"15","name":"随园学生公寓电控缴费 · 随园二舍学生公寓电费","shortName":"随园二舍"},
  {"itemNum":"118","appNum":"8","name":"随园学生公寓电控缴费 · 随园三舍学生公寓电费","shortName":"随园三舍"},
  {"itemNum":"117","appNum":"8","name":"随园学生公寓电控缴费 · 随园四舍学生公寓电费","shortName":"随园四舍"},
  {"itemNum":"119","appNum":"15","name":"随园学生公寓电控缴费 · 随园五舍学生公寓电费","shortName":"随园五舍"},
  {"itemNum":"120","appNum":"15","name":"随园学生公寓电控缴费 · 随园六舍学生公寓电费","shortName":"随园六舍"},
  {"itemNum":"121","appNum":"15","name":"随园学生公寓电控缴费 · 随园七舍学生公寓电费","shortName":"随园七舍"},
  {"itemNum":"122","appNum":"15","name":"随园学生公寓电控缴费 · 随园八舍学生公寓电费","shortName":"随园八舍"},
  {"itemNum":"116","appNum":"8","name":"随园学生公寓电控缴费 · 随园十舍学生公寓电费","shortName":"随园十舍"},
  {"itemNum":"115","appNum":"8","name":"随园学生公寓电控缴费 · 随园十一舍学生公寓电费","shortName":"随园十一舍"},
  {"itemNum":"123","appNum":"15","name":"随园学生公寓电控缴费 · 随园十二舍学生公寓电费","shortName":"随园十二舍"},
  {"itemNum":"168","appNum":"8","name":"随园学生公寓电控缴费 · 随园十三舍学生公寓电费","shortName":"随园十三舍"},
  {"itemNum":"169","appNum":"8","name":"随园学生公寓电控缴费 · 随园十四舍学生公寓电费","shortName":"随园十四舍"}
]
""".trim()

/**
 * 可复制的 AI 提示词：指导用户把本校 App / 接口资料交给 AI 逆向，并输出可导入本应用的 JSON。
 */
const val AI_PROMPT_TEMPLATE: String = """你是一名移动端接口逆向与无障碍分析工程师。我在使用一款通用校园助手 App（NNU Helper），它通过用户自行配置的 HTTP 接口来查询「电费」「校园卡余额/流水」「课表」，并支持用统一身份认证（CAS 或类似 SSO）网页登录。

请帮我分析我学校的 App / 小程序 / H5 页面，输出一份可直接导入该 App 的 JSON 配置。请按以下步骤工作：

一、信息收集
1. 我会提供：学校 App 安装包（APK）或 H5/小程序页面、抓包记录（Charles/mitmproxy 的请求与响应样例）、网关地址、以及我已知的登录地址。若信息不足，先列出还需要我补充什么。
2. 优先静态分析：反编译 APK（apktool/jadx/strings/grep 搜索 http、https、/api/、getLevel、easytong、balance、wallet、timetable 等关键字），或查看小程序/H5 的 JS 文件中的接口路径。
3. 再用抓包验证：区分匿名接口（无需登录即可查）与需要登录态的接口，记录请求方法、Content-Type、表单/JSON 字段、请求头、响应结构。

二、需要识别的字段
- 统一认证登录页 authLoginUrl：形如 https://统一认证域名/login?service={service}，保留 {service} 占位符；同时给出校园卡/课表各自的 service 回调地址 serviceUrl。
- 电费 electricity：
  baseUrl、levelPath（按层级查询楼栋/房间的接口路径）、balancePath（查询剩余电量/余额的接口路径）、itemNum、appNum（项目编号，可从缴费大厅费用列表中获取）、signSecret 与 signMode、projectsJson（多个电费项目数组，每项含 itemNum/appNum/name/shortName）。
  若接口需要签名：请说明参与签名的字段、排序规则、拼接分隔符、盐值位置（前置/后置/前后缀）、哈希算法（MD5/SHA1/SHA256）与大小写、时间字段格式与时区。本 App 目前支持 signMode="md5_suffix"（去空值后按 key 字典序把 value 以 "|" 拼接，末尾追加 signSecret，取 MD5 小写）与 "none"（不签名）。
- 校园卡 card：baseUrl、sysParamsPath、randomPath、loginPath、accInfoPath、walletPath、cardInfoPath、dealPath，以及 serviceUrl（CAS 登录后的回调页）。请说明登录口令是否加密（如 3DES/RSA）、随机数接口、token 字段名、请求头约定（例如 h5Req: Y、Authorization）。
- 课表 schedule：baseUrl、timetablePath（获取课表的接口路径）、extraHeadersJson（额外请求头 JSON 对象，如 {"X-Token":"..."}）、extraParamsJson（额外参数 JSON 对象）、serviceUrl。

三、输出要求
1. 先简要说明你依据哪些证据（抓包字段、反编译路径）推断每个接口与签名算法，并列出无法确认的部分与验证方法。
2. 最后输出一个 JSON 代码块，结构严格如下（缺项保留空字符串，不要编造）：
{
  "version": 1,
  "global": {
    "authLoginUrl": "",
    "userAgent": "",
    "timeoutMs": 10000,
    "electricity": {"baseUrl":"","levelPath":"","balancePath":"","itemNum":"","appNum":"","signSecret":"","signMode":"md5_suffix","projectsJson":""},
    "card": {"baseUrl":"","sysParamsPath":"","randomPath":"","loginPath":"","accInfoPath":"","walletPath":"","cardInfoPath":"","dealPath":"","serviceUrl":""},
    "schedule": {"baseUrl":"","timetablePath":"","extraHeadersJson":"","extraParamsJson":"","serviceUrl":""}
  },
  "electricity": {"mode": "follow_global", "config": {}},
  "card": {"mode": "follow_global", "config": {}},
  "schedule": {"mode": "follow_global", "config": {}}
}
其中 projectsJson 填字符串形式的 JSON 数组，如 "[{\"itemNum\":\"34\",\"appNum\":\"7\",\"name\":\"东区电费\",\"shortName\":\"东区\"}]"。
3. 告诉我：把这份 JSON 粘贴到本 App「接口设置 → 导入配置 JSON」后即可使用；若某功能需要自定义覆盖，把对应 "mode" 改为 "custom" 并在 "config" 中填该功能的完整字段。

四、安全与边界
仅分析我本人有权使用、本人所属学校的接口；只做只读查询，不要绕过登录、不要实现缴费/修改密码等写操作，不要把真实账号密码、Cookie、Token 写进配置。"""

internal val NNU_ELECTRIC = ElectricEndpoint(
    baseUrl = NNU_ELECTRIC_BASE,
    levelPath = "/adaptor/thirdParty/getLevel",
    balancePath = "/adaptor/thirdParty/getBalance",
    itemNum = "34",
    appNum = "7",
    signSecret = BuildConfig.NNU_SIGN_SECRET,
    signMode = SIGN_MODE_MD5_SUFFIX,
    projectsJson = NNU_PROJECTS_JSON,
)

internal val NNU_CARD = CardEndpoint(
    baseUrl = NNU_CARD_BASE,
    sysParamsPath = "/GetSysParams",
    randomPath = "/GetRandomNumber",
    loginPath = "/H5Login",
    accInfoPath = "/GetAccInfo",
    walletPath = "/GetWalletMoney",
    cardInfoPath = "/GetAccCardInfoForDev",
    dealPath = "/GetDealRec",
    // 校园卡走统一身份认证 SSO：CAS 回跳到 easytong SSO2H5，再进入一卡通 H5。
    serviceUrl = NNU_CARD_SSO_SERVICE_URL,
)

internal const val NNU_EHALL_BASE = "http://ehallapp.nnu.edu.cn"
internal const val NNU_WDKB_PATH = "/jwapp/sys/wdkbMobile/modules/wdkb"

/**
 * 课表（今日校园「我的课表（移动）」H5，ehallapp 微服务 wdkbMobile）。
 * 【已验证】WebView 缓存响应 JSON 结构可解析（见 SCHEDULE_NOTES.md）。
 */
internal val NNU_SCHEDULE = ScheduleEndpoint(
    baseUrl = NNU_EHALL_BASE,
    timetablePath = "$NNU_WDKB_PATH/xscxkb.do",
    extraHeadersJson = "",
    extraParamsJson = "",
    serviceUrl = "http://ehallapp.nnu.edu.cn/jwapp/sys/wdkbMobile/*default/index.do",
    currentTermPath = "$NNU_WDKB_PATH/cxdqxnxq.do",
    periodsPath = "$NNU_WDKB_PATH/cxjcsj.do",
    weekByDatePath = "$NNU_WDKB_PATH/cxrqdydzcxq.do",
    // 我的调课在 wdkbxq 模块（注意不是 wdkb）
    changePath = "/jwapp/sys/wdkbMobile/modules/wdkbxq/xsdkkc.do",
    unscheduledPath = "$NNU_WDKB_PATH/xswpkc.do",
)

/**
 * 用水码 = 生活用水 UWC WebApp（`http://apppay.njnu.edu.cn:8080/uwc_webapp/`，baseUrl `/uwc_web_app`）。
 * 【已验证】`POST /uwc_web_app/randomWaterCodeApp/queryRanCode`（参数 `accNum`，表单 body `paramStr=...`，
 *   3DES-CBC + sign，见 feature/water/UwcClient.kt）可解密 resultMap；data 含 ranCode/ranValidTime/
 *   ranIntervalTime/ranGetTimes/ranApplyTime/serverTime。`createRanCode` 会扣当日次数，不自动调用。
 * 仅只读查询当前码；无有效码时提示用户到官方页面点击获取。不使用 etToken。
 */
internal val NNU_WATER = WaterEndpoint(
    baseUrl = "http://apppay.njnu.edu.cn:8080",
    path = "/uwc_web_app/randomWaterCodeApp/queryRanCode",
    method = "POST",
    paramsJson = "{\"accNum\":\"{AccNum}\"}",
    headersJson = "",
    codeField = "data.ranCode",
    expireField = "data.ranValidTime",
    refreshIntervalMinutes = 5,
    ttlSeconds = 60,
    useCardSession = false,
)

