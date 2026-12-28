package io.github.xinya28.Nh.feature.water

import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings

import android.util.Base64
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 生活用水 UWC WebApp 协议封装（纯加解密 / 报文构造，不发网络请求）。
 *
 * 来源：UWC 前端 bundle（apppay.njnu.edu.cn:8080/uwc_webapp/js/app.c9c9935f.js，模块 01ea / ed08 / b775）：
 * - 响应拦截器：`t.data = JSON.parse(decrypt(t.resultMap))`，再 `t.data = JSON.parse(t.data)`；
 * - 请求拦截器：`n.sign = u(n)`（u 内先写入临时 `merchantKey`），随后 `delete n.merchantKey`，
 *   `e.data = "paramStr=" + encodeURIComponent(encrypt(JSON.stringify(n)))`；
 * - u(params)：按 key 字典序拼 `k=v&k=v...`，`MD5(str).toString()`（小写 hex），再 Base64(该 hex 字符串)；
 * - encrypt/decrypt：CryptoJS TripleDES，固定 key（24 字节 = DESede，由构建配置注入，不入库），
 *   iv=`00000000`，mode=CBC，padding=Pkcs7；`.toString()` 输出 Base64（无 OpenSSL 盐）。
 * 已用真实接口（假 accNum）验证：能解密 resultMap 并得到 `{code:"1", data:"{...}"}`。
 */
object UwcClient {
    const val BASE_URL: String = "http://apppay.njnu.edu.cn:8080"
    const val QUERY_PATH: String = "/uwc_web_app/randomWaterCodeApp/queryRanCode"
    const val CREATE_PATH: String = "/uwc_web_app/randomWaterCodeApp/createRanCode"
    const val WEBAPP_URL: String = "http://apppay.njnu.edu.cn:8080/uwc_webapp/"

    private const val MERCHANT_KEY_FIELD = "merchantKey"
    private val MERCHANT_KEY_VALUE = BuildConfig.NNU_UWC_MERCHANT_KEY
    private val DES_KEY = BuildConfig.NNU_UWC_DES_KEY
    private const val DES_IV = "00000000"

    /** 与 JS `u(e)` 完全一致：merchantKey 参与排序拼接，sign = Base64(MD5 hex)。 */
    fun sign(params: JSONObject): String {
        val map = LinkedHashMap<String, String>()
        val keys = params.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (params.isNull(k)) continue
            map[k] = params.opt(k).toString()
        }
        map[MERCHANT_KEY_FIELD] = MERCHANT_KEY_VALUE
        val joined = map.keys.sorted().joinToString("&") { "$it=${map[it]}" }
        val md5Hex = MessageDigest.getInstance("MD5")
            .digest(joined.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return Base64.encodeToString(md5Hex.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    /** 构造 POST 表单 body：`paramStr=<urlencoded 3DES-CBC-PKCS7(Base64(JSON))>`。 */
    fun buildRequestBody(fields: JSONObject): String {
        val payload = JSONObject()
        val keys = fields.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (fields.isNull(k)) continue
            payload.put(k, fields.opt(k))
        }
        payload.put("sign", sign(payload))
        val json = payload.toString()
        val b64 = encryptToBase64(json)
        return "paramStr=" + URLEncoder.encode(b64, "UTF-8")
    }

    fun encryptToBase64(plain: String): String {
        val cipher = Cipher.getInstance("DESede/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(DES_KEY.toByteArray(Charsets.UTF_8), "DESede"),
            IvParameterSpec(DES_IV.toByteArray(Charsets.UTF_8)),
        )
        val out = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun decryptFromBase64(b64: String): String {
        val cipher = Cipher.getInstance("DESede/CBC/PKCS5Padding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(DES_KEY.toByteArray(Charsets.UTF_8), "DESede"),
            IvParameterSpec(DES_IV.toByteArray(Charsets.UTF_8)),
        )
        val raw = Base64.decode(b64.trim(), Base64.DEFAULT)
        return String(cipher.doFinal(raw), Charsets.UTF_8)
    }

    /**
     * 解析响应：`{"resultMap":"<base64>"}` -> 解密后的信封 `{code, sign, data}`。
     * 兼容服务端直接返回明文信封的情况。caller 负责检查 code。
     */
    fun parseEnvelope(body: String): JSONObject {
        val outer = runCatching { JSONObject(body) }.getOrElse {
            throw WaterCodeException.Network(AppStrings.get(R.string.water_uwc_invalid_json))
        }
        val resultMap = outer.optString("resultMap", "")
        if (resultMap.isBlank()) {
            if (outer.has("code") || outer.has("data")) return outer
            throw WaterCodeException.Api(-1, AppStrings.get(R.string.water_uwc_missing_resultmap))
        }
        val json = try {
            decryptFromBase64(resultMap)
        } catch (e: Exception) {
            throw WaterCodeException.Network(AppStrings.get(R.string.water_uwc_decrypt_failed), e)
        }
        return runCatching { JSONObject(json) }.getOrElse {
            throw WaterCodeException.Network(AppStrings.get(R.string.water_uwc_decrypted_invalid_json))
        }
    }

    /** 信封 data 字段：JS 中 data 是 JSON 字符串，统一规范为 JSONObject。 */
    fun parseData(envelope: JSONObject): JSONObject {
        if (!envelope.has("data") || envelope.isNull("data")) return JSONObject()
        val d = envelope.opt("data")
        if (d is JSONObject) return d
        val text = d?.toString()?.trim().orEmpty()
        if (text.isEmpty() || text == "null") return JSONObject()
        return runCatching { JSONObject(text) }.getOrElse {
            throw WaterCodeException.Network(AppStrings.get(R.string.water_uwc_data_invalid_json))
        }
    }

    /** 解密后数据的结构化结果。 */
    data class RanCodeData(
        val ranCode: String?,
        val ranValidTime: Int?,
        val ranIntervalTime: Int?,
        val ranGetTimes: Int?,
        val ranValidTimes: Int?,
        val ranDeviceAmount: Int?,
        val ranApplyTime: String?,
        val serverTime: String?,
    )

    fun parseRanCodeData(data: JSONObject): RanCodeData = RanCodeData(
        ranCode = data.optString("ranCode", "").trim().takeIf { it.isNotEmpty() && it != "0" },
        ranValidTime = intOrNull(data, "ranValidTime"),
        ranIntervalTime = intOrNull(data, "ranIntervalTime"),
        ranGetTimes = intOrNull(data, "ranGetTimes"),
        ranValidTimes = intOrNull(data, "ranValidTimes"),
        ranDeviceAmount = intOrNull(data, "ranDeviceAmount"),
        ranApplyTime = data.optString("ranApplyTime", "").takeIf { it.isNotBlank() },
        serverTime = data.optString("serverTime", "").takeIf { it.isNotBlank() },
    )

    private fun intOrNull(o: JSONObject, key: String): Int? =
        if (!o.has(key) || o.isNull(key)) null else o.optString(key, "").toIntOrNull()
}
