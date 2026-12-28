package io.github.xinya28.Nh.feature.card

import android.content.Context
import android.util.Base64
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.config.CardEndpoint
import io.github.xinya28.Nh.net.DirectHttpClient
import io.github.xinya28.Nh.net.DirectNetwork
import io.github.xinya28.Nh.net.DirectNetworkError
import io.github.xinya28.Nh.net.DirectNetworkException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** 校园卡模块的可区分错误。 */
sealed class EasytongException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** 没有可用的非 VPN 网络（不会回退 VPN）。 */
    class VpnUnavailable(message: String) : EasytongException(message)

    /** 网络/HTTP/解析失败。 */
    class Network(message: String, cause: Throwable? = null) : EasytongException(message, cause)

    /** 登录被拒（账号或查询密码错误等）。 */
    class LoginFailed(message: String, val code: Int? = null) : EasytongException(message)

    /** 会话过期，需要重新登录。 */
    class SessionExpired(message: String) : EasytongException(message)

    /** 其他业务错误（code != 1）。 */
    class Api(val code: Int, message: String) : EasytongException(message)

    /** 校园卡接口未配置。 */
    class NotConfigured(message: String) : EasytongException(message)
}

data class SysParams(
    val isScp: String,
    val version: String?,
    val firstEpid: String?,
)

data class LoginResult(
    val token: String,
    val accNum: String,
    val epid: String?,
    val isDefaultPwd: Boolean,
)

data class WalletEntry(
    val eWalletId: Int?,
    val cardAccNum: String?,
    val money: Double,
    val rawMoney: String,
)

data class AccInfo(
    val accName: String?,
    val epid: String?,
    val accNum: String?,
)

data class CardInfo(
    val cardNum: String?,
    val cardName: String?,
    val cardStatus: String?,
)

data class H5QrCode(
    val code: String,
    val cardAccNum: String?,
    val authNum: String?,
)

data class DealRecord(
    val money: Double,
    val moneyText: String,
    val dealDate: String,
    val dealTime: String,
    val category: String,
    val feeNumStr: String,
    val locationNumStr: String,
    val totalMoney: Double?,
) {
    /** money 为正视为充值/入账，为负视为消费。 */
    val isIncome: Boolean get() = money > 0.0

    /** 预计算展示标题（构造发生在 IO 解析线程），避免列表重组时重复拼接。 */
    val displayTitle: String = locationNumStr.ifBlank {
        feeNumStr.ifBlank { category.ifBlank { AppStrings.get(R.string.card_transaction) } }
    }

    /** 预计算副标题（分类 · 费用 · 时间）。 */
    val displaySubtitle: String? = listOfNotNull(
        category.takeIf { it.isNotBlank() && it != displayTitle },
        feeNumStr.takeIf { it.isNotBlank() && it != displayTitle },
        "${dealDate} ${dealTime}".trim().takeIf { it.isNotBlank() },
    ).joinToString(" · ").takeIf { it.isNotEmpty() }

    /** 预计算金额文本，如 "+¥10.00" / "-¥3.50"。 */
    val amountText: String =
        (if (isIncome) "+" else "-") + "¥%.2f".format(Locale.US, kotlin.math.abs(money))
}

/**
 * 校园卡 H5（easytong_app）非 VPN 直连客户端。
 * 所有请求经 DirectNetwork 绑定非 VPN 网络；不会回退到 VPN。
 */
class EasytongClient(
    context: Context,
    private val timeoutMs: Int = 10000,
) {
    private val appContext = context.applicationContext
    private val direct = DirectNetwork(appContext)

    private fun cfg(): CardEndpoint = ApiConfigStore.resolve(appContext, ApiFeature.CARD).card

    suspend fun getSysParams(): SysParams {
        val cfg = cfg()
        val json = post(cfg.sysParamsPath, emptyMap(), token = null)
        val list = json.optJSONArray("list")
        val firstEpid = if (list != null && list.length() > 0) {
            list.optJSONObject(0)?.ci("epId")?.takeIf { it.isNotBlank() }
        } else null
        return SysParams(
            isScp = json.ci("isScp") ?: "0",
            version = json.ci("version"),
            firstEpid = firstEpid,
        )
    }

    suspend fun getRandomNumber(): String {
        val json = post(cfg().randomPath, emptyMap(), token = null)
        val random = json.ci("random")
            ?: throw EasytongException.Api(1, AppStrings.get(R.string.card_no_random_number))
        return random
    }

    suspend fun getRandomNumberNew(): String {
        val json = post(cfg().randomPath, emptyMap(), token = null)
        return json.ci("random")
            ?: throw EasytongException.Api(1, AppStrings.get(R.string.card_no_random_number))
    }

    suspend fun h5Login(
        userNumber: String,
        encryptedPassword: String,
        isScp: String,
        epid: String? = null,
        sysParams: SysParams? = null,
    ): LoginResult {
        val fields = linkedMapOf<String, String?>(
            "TypeNum" to "1",
            "UserNumber" to userNumber,
            "PassWord" to encryptedPassword,
        )
        // 前端在 isScp=="1" 时随登录请求附带 EPID；优先用调用方给的值，否则用配置里第一个入口 epId。
        if (isScp == "1") {
            val ep = epid?.takeIf { it.isNotBlank() } ?: sysParams?.firstEpid
            if (!ep.isNullOrBlank()) fields["EPID"] = ep
        }
        val json = post(cfg().loginPath, fields, token = null)
        val code = parseCode(json)
        if (code == null || code != 1) {
            throw EasytongException.LoginFailed(
                json.ci("msg") ?: AppStrings.get(R.string.card_login_failed_code, code.toString()),
                code,
            )
        }
        val token = json.ci("token", "etToken", "Token")?.takeIf { it.isNotBlank() }
            ?: throw EasytongException.LoginFailed(AppStrings.get(R.string.card_login_missing_token))
        val accNum = json.ci("AccNum", "accNum")?.takeIf { it.isNotBlank() }
            ?: throw EasytongException.LoginFailed(AppStrings.get(R.string.card_login_missing_acc_num))
        val ep = json.ci("Epid", "EPID", "epid")
        val isDefaultPwd = json.ci("isDefaultPWD", "isDefaultPwd") == "1" ||
            json.optBoolean("isDefaultPWD", false) || json.optBoolean("isDefaultPwd", false)
        return LoginResult(token, accNum, ep, isDefaultPwd)
    }

    suspend fun getAccInfo(accNum: String, token: String): AccInfo {
        val json = post(cfg().accInfoPath, mapOf("AccNum" to accNum), token = token)
        checkSuccess(json)
        val data = json.optJSONObject("data") ?: json
        return AccInfo(
            accName = data.ci("accName", "AccName", "name"),
            epid = data.ci("epid", "Epid", "EPID"),
            accNum = data.ci("accNum", "AccNum") ?: accNum,
        )
    }

    suspend fun getWalletMoney(accNum: String, epid: String?, token: String): List<WalletEntry> {
        val fields = linkedMapOf<String, String?>("AccNum" to accNum)
        if (!epid.isNullOrBlank()) fields["EPID"] = epid
        val json = post(cfg().walletPath, fields, token = token)
        checkSuccess(json)
        val arr = json.optJSONArray("list") ?: JSONArray()
        val out = mutableListOf<WalletEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val raw = o.ci("ewalletMoney", "eWalletMoney", "money") ?: continue
            out.add(
                WalletEntry(
                    eWalletId = o.ci("eWalletId", "ewalletId")?.toIntOrNull(),
                    cardAccNum = o.ci("cardAccNum", "CardAccNum"),
                    money = raw.toDoubleOrNull() ?: 0.0,
                    rawMoney = raw,
                )
            )
        }
        return out
    }

    suspend fun getAccCardInfoForDev(accNum: String, token: String): CardInfo? {
        val json = post(
            cfg().cardInfoPath,
            mapOf("AccNum" to accNum, "CardStatus" to "1"),
            token = token,
        )
        checkSuccess(json)
        val obj: JSONObject = json.optJSONArray("list")?.optJSONObject(0)
            ?: json.optJSONObject("data")
            ?: json
        val cardNum = obj.ci("cardNum", "CardNum", "cardAccNum", "CardAccNum", "cardNo")
        val cardName = obj.ci("cardName", "CardName", "accName", "AccName")
        val status = obj.ci("cardStatus", "CardStatus", "status")
        if (cardNum == null && cardName == null && status == null) return null
        return CardInfo(cardNum, cardName, status)
    }

    suspend fun getDealRec(
        accNum: String,
        epid: String?,
        token: String,
        count: Int = 20,
    ): List<DealRecord> {
        val fields = linkedMapOf<String, String?>(
            "AccNum" to accNum,
            "CardAccNum" to "-1",
            "WalletNum" to "0",
            "TypeNum" to "-1",
            "BeginRecNum" to "1",
            "Count" to count.toString(),
        )
        if (!epid.isNullOrBlank()) fields["EPID"] = epid
        val json = post(cfg().dealPath, fields, token = token)
        checkSuccess(json)
        val arr = json.optJSONArray("list") ?: return emptyList()
        val out = mutableListOf<DealRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val moneyText = o.ci("money") ?: "0"
            out.add(
                DealRecord(
                    money = moneyText.toDoubleOrNull() ?: 0.0,
                    moneyText = moneyText,
                    dealDate = o.ci("dealDate") ?: "",
                    dealTime = o.ci("dealTime") ?: "",
                    category = o.ci("category") ?: "",
                    feeNumStr = o.ci("feeNumStr") ?: "",
                    locationNumStr = o.ci("locationNumStr") ?: "",
                    totalMoney = o.ci("totalMoney")?.toDoubleOrNull(),
                )
            )
        }
        return out
    }

    /** 一卡通支付付款码：POST /getH5QRCode，字段仅 AccNum；非匿名（带 token 签名与 Authorization）。 */
    suspend fun getH5QrCode(accNum: String, token: String): H5QrCode {
        val json = post(PATH_H5_QR_CODE, mapOf("AccNum" to accNum), token = token)
        checkSuccess(json)
        val code = json.ci("qRCode", "QRCode", "qrCode")?.takeIf { it.isNotBlank() }
            ?: throw EasytongException.Api(1, AppStrings.get(R.string.card_no_qr_code))
        return H5QrCode(
            code = code,
            cardAccNum = json.ci("cardAccNum", "CardAccNum"),
            authNum = json.ci("authNum", "AuthNum"),
        )
    }

    /** 主页刷新：一次取余额、卡片和最近交易。 */
    suspend fun fetchSnapshot(
        accNum: String,
        epid: String?,
        token: String,
        cardNumHint: String? = null,
    ): CardSnapshot {
        val info = getAccInfo(accNum, token)
        val effectiveEpid = epid?.takeIf { it.isNotBlank() } ?: info.epid
        val card = getAccCardInfoForDev(accNum, token)
        val wallets = getWalletMoney(accNum, effectiveEpid, token)
        val mainCard = card?.cardNum?.takeIf { it.isNotBlank() } ?: cardNumHint
        val mainWallet = wallets
            .filter { mainCard.isNullOrBlank() || it.cardAccNum == null || it.cardAccNum == mainCard }
            .ifEmpty { wallets }
            .minWithOrNull(compareBy<WalletEntry> { it.eWalletId ?: Int.MAX_VALUE })
        val deals = getDealRec(accNum, effectiveEpid, token)
        return CardSnapshot(
            accName = info.accName ?: card?.cardName ?: "",
            accNum = accNum,
            epid = effectiveEpid,
            cardNum = card?.cardNum,
            balance = mainWallet?.money ?: 0.0,
            balanceRaw = mainWallet?.rawMoney,
            hasWallet = mainWallet != null,
            deals = deals,
        )
    }

    // ---------------- 请求与签名 ----------------

    private suspend fun post(
        path: String,
        fields: Map<String, String?>,
        token: String?,
    ): JSONObject = withContext(Dispatchers.IO) {
        val cfg = cfg()
        if (!cfg.isConfigured()) {
            throw EasytongException.NotConfigured(AppStrings.get(R.string.card_api_not_configured))
        }
        if (path.isBlank()) {
            throw EasytongException.NotConfigured(AppStrings.get(R.string.card_api_path_missing))
        }
        val network = try {
            direct.awaitDirectNetwork(4000)
        } catch (e: DirectNetworkException) {
            throw mapDirectError(e)
        }
        val client = DirectHttpClient(network, timeoutMs, timeoutMs)
        val form = buildForm(path, fields, token, cfg = cfg)
        val body = encodeForm(form)
        val anonymous = isAnonymousPath(path, cfg)
        val headers = mutableMapOf(
            "h5Req" to "Y",
            "Content-Type" to "application/x-www-form-urlencoded; charset=UTF-8",
            "Accept" to "application/json",
        )
        if (!anonymous) {
            headers["Authorization"] = token.orEmpty()
        }
        val resp = try {
            client.request(joinUrl(cfg.baseUrl, path), "POST", headers, body.toByteArray(Charsets.UTF_8))
        } catch (e: DirectNetworkException) {
            throw mapDirectError(e)
        }
        if (resp.code == 401) {
            throw EasytongException.SessionExpired(AppStrings.get(R.string.card_session_expired_http401))
        }
        if (resp.code !in 200..299) throw EasytongException.Network("HTTP ${resp.code}")
        try {
            JSONObject(resp.body)
        } catch (e: Exception) {
            // 会话过期时服务端可能返回 HTML 登录页。
            if (!anonymous && resp.body.contains("login", ignoreCase = true)) {
                throw EasytongException.SessionExpired(AppStrings.get(R.string.card_session_expired))
            }
            throw EasytongException.Network(AppStrings.get(R.string.card_response_parse_failed), e)
        }
    }

    private fun joinUrl(baseUrl: String, path: String): String {
        val base = baseUrl.trim().trimEnd('/')
        val p = path.trim()
        if (p.startsWith("http://") || p.startsWith("https://")) return p
        return base + (if (p.startsWith("/")) p else "/$p")
    }

    private fun mapDirectError(e: DirectNetworkException): EasytongException =
        when (e.error) {
            DirectNetworkError.NO_DIRECT_NETWORK, DirectNetworkError.TIMEOUT ->
                EasytongException.VpnUnavailable(
                    AppStrings.get(R.string.card_no_direct_network_reason, e.message.orEmpty())
                )
            DirectNetworkError.IO ->
                EasytongException.Network(
                    AppStrings.get(R.string.card_network_failed_reason, e.message.orEmpty()),
                    e,
                )
        }

    private fun checkSuccess(json: JSONObject) {
        val code = parseCode(json)
        if (code == 1) return
        val msg = json.ci("msg") ?: AppStrings.get(R.string.card_request_failed_code, code.toString())
        val expired = code == 401 || msg.contains("token", ignoreCase = true) ||
            msg.contains("登录") || msg.contains("过期") || msg.contains("会话")
        if (expired) throw EasytongException.SessionExpired(msg)
        throw EasytongException.Api(code ?: -1, msg)
    }

    companion object {
        /** 已弃用：baseUrl 由「接口设置」提供；仅保留空值以兼容旧引用。 */
        @Deprecated("baseUrl 由接口设置提供")
        const val BASE_URL: String = ""

        const val PATH_H5_QR_CODE = "/getH5QRCode"

        private val ANONYMOUS_NAMES = setOf(
            "getsysparams", "getrandomnumber", "getrandomnumbernew", "h5login",
            "sendmsgcode", "resetpasswordbysms", "getymuserbycode", "getymuserbyuserid",
            "getymuserbyuseridnew", "queryh5moduleinfo", "accountlogin",
        )

        /** 匿名路径：优先按配置的匿名接口路径判断，其次按通用接口名兜底。 */
        fun isAnonymousPath(path: String, cfg: CardEndpoint): Boolean {
            val normalized = path.substringBefore('?').trimEnd('/')
            val configuredAnonymous = listOf(cfg.sysParamsPath, cfg.randomPath, cfg.loginPath)
                .map { it.substringBefore('?').trimEnd('/').lowercase() }
                .filter { it.isNotBlank() }
            if (normalized.lowercase() in configuredAnonymous) return true
            val last = normalized.substringAfterLast('/').lowercase()
            return last in ANONYMOUS_NAMES
        }

        fun nowTime(nowMs: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
            }.format(Date(nowMs))

        fun signString(fields: Map<String, String?>): String = buildString {
            for (key in fields.keys.sorted()) {
                val v = fields[key]
                if (v.isNullOrEmpty() || v == "null") continue
                append(v).append('|')
            }
        }.toString()

        fun sign(path: String, fields: Map<String, String?>, token: String?, cfg: CardEndpoint): String {
            val base = signString(fields)
            val material = if (isAnonymousPath(path, cfg)) base else base + (token ?: "")
            return md5Hex(material)
        }

        fun buildForm(
            path: String,
            fields: Map<String, String?>,
            token: String?,
            cfg: CardEndpoint,
            time: String = nowTime(),
        ): Map<String, String> {
            val clean = linkedMapOf<String, String?>()
            for ((k, v) in fields) {
                if (k.isBlank() || k.equals("Sign", true) || k.equals("Time", true)) continue
                if (!v.isNullOrEmpty() && v != "null") clean[k] = v
            }
            clean["Time"] = time
            val sign = sign(path, clean, token, cfg)
            val out = linkedMapOf<String, String>()
            for ((k, v) in clean) if (!v.isNullOrEmpty()) out[k] = v
            out["Sign"] = sign
            out["ContentType"] = "application/json"
            return out
        }

        fun encodeForm(form: Map<String, String>): String =
            form.entries.joinToString("&") { (k, v) ->
                URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
            }

        fun md5Hex(input: String): String =
            MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }

        /**
         * 登录口令 3DES-CBC/PKCS7 加密：
         * key = UTF8((random + 24个'0').take(24))，iv = UTF8("12347890")，输出 Base64（无换行）。
         */
        fun encryptPassword(password: String, random: String): String {
            val keyStr = (random + "0".repeat(24)).take(24)
            val cipher = Cipher.getInstance("DESede/CBC/PKCS5Padding")
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(keyStr.toByteArray(Charsets.UTF_8), "DESede"),
                IvParameterSpec("12347890".toByteArray(Charsets.UTF_8)),
            )
            val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
            return Base64.encodeToString(encrypted, Base64.NO_WRAP)
        }

        private fun parseCode(json: JSONObject): Int? =
            json.ci("code")?.toIntOrNull()
    }
}

data class CardSnapshot(
    val accName: String,
    val accNum: String,
    val epid: String?,
    val cardNum: String?,
    val balance: Double,
    val balanceRaw: String?,
    val hasWallet: Boolean,
    val deals: List<DealRecord>,
)

/** 大小写不敏感读取 JSON 字段，兼容服务端返回字符串/数字。 */
internal fun JSONObject.ci(vararg names: String): String? {
    for (name in names) {
        if (has(name) && !isNull(name)) {
            val v = opt(name)
            val s: String? = when (v) {
                null, JSONObject.NULL -> null
                is String -> v
                is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
                else -> v.toString()
            }
            if (!s.isNullOrEmpty() && s != "null") return s
        }
    }
    val lowerNames = names.map { it.lowercase() }
    val iter = keys()
    while (iter.hasNext()) {
        val k = iter.next()
        if (k.lowercase() in lowerNames && !isNull(k)) {
            val v = opt(k)
            if (v != null && v != JSONObject.NULL) {
                val s = if (v is String) v else v.toString()
                if (s.isNotEmpty() && s != "null") return s
            }
        }
    }
    return null
}
