package io.github.xinya28.nnuhelper.net

import io.github.xinya28.nnuhelper.feature.config.SIGN_MODE_MD5_SUFFIX
import io.github.xinya28.nnuhelper.feature.config.SIGN_MODE_NONE
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 通用 apppay 风格接口签名（默认 md5_suffix）：
 * 去空值、按 key 字典序拼 value+"|"、末尾追加 secret、MD5 小写；time 参与签名。
 * 所有参数（secret / signMode）均由「接口设置」解析后的配置提供，不再硬编码学校信息。
 */
object NnuApiSigner {

    private fun formatTime(nowMs: Long): String =
        SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Shanghai")
        }.format(Date(nowMs))

    fun sign(
        params: Map<String, String?>,
        secret: String,
        signMode: String = SIGN_MODE_MD5_SUFFIX,
    ): String {
        if (signMode == SIGN_MODE_NONE) return ""
        val sb = StringBuilder()
        for (key in params.keys.sorted()) {
            if (key.isEmpty() || key == "sign") continue
            val v = params[key]
            if (v.isNullOrEmpty() || v == "null") continue
            sb.append(v).append('|')
        }
        sb.append(secret)
        return md5Hex(sb.toString())
    }

    fun signedPayload(
        fields: Map<String, String?>,
        secret: String,
        signMode: String = SIGN_MODE_MD5_SUFFIX,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val clean = linkedMapOf<String, String>()
        for ((k, v) in fields) {
            if (k.isEmpty() || k == "sign") continue
            if (v.isNullOrEmpty() || v == "null") continue
            clean[k] = v
        }
        clean["time"] = formatTime(nowMs)
        val json = JSONObject()
        clean.forEach { (k, v) -> json.put(k, v) }
        val sign = sign(clean, secret, signMode)
        if (sign.isNotEmpty()) json.put("sign", sign)
        return json.toString()
    }

    fun getLevelPayload(
        itemNum: String,
        appNum: String,
        secret: String,
        signMode: String = SIGN_MODE_MD5_SUFFIX,
        iLevel: Int = 1,
        nodeId: String? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): String = signedPayload(
        buildMap {
            put("itemNum", itemNum)
            put("appNum", appNum)
            put("iLevel", iLevel.toString())
            if (!nodeId.isNullOrEmpty()) put("nodeId", nodeId)
        },
        secret,
        signMode,
        nowMs,
    )

    fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
