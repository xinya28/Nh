package io.github.xinya28.Nh.feature.config

import android.content.Context
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings

/** 接口预设。目前仅收录南师大 (NNU)；默认配置为空，不会自动套用。 */
enum class ApiPreset {
    NNU;

    val title: String get() = AppStrings.get(R.string.api_preset_nnu)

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

/** 读取当前语言的 AI 提示词（res/raw/api_prompt.txt 与 res/raw-en/api_prompt.txt）。 */
fun loadAiPromptTemplate(context: Context): String =
    context.resources.openRawResource(R.raw.api_prompt).bufferedReader().use { it.readText() }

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

