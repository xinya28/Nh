package io.github.xinya28.Nh.feature.vpn

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.cert.X509Certificate

/**
 * VPN 服务器证书指纹固定（Trust On First Use + 持久化固定）。
 *
 * 校园 VPN（vpn.nnu.edu.cn）使用深信服自签名证书（CN=sslvpn），无法用系统 CA 校验，
 * 因此首次连接记录叶证书 SHA-256 指纹，后续连接必须完全一致，防止中间人替换服务器。
 */
object VpnCertPinning {
    private const val PREFS_NAME = "vpn_cert_prefs"
    private val memory = HashMap<String, String>()

    @Volatile
    private var prefs: SharedPreferences? = null

    fun bind(context: Context) {
        val app = context.applicationContext
        if (prefs != null) return
        synchronized(this) {
            if (prefs == null) {
                prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            }
        }
    }

    fun fingerprint(cert: X509Certificate): String =
        MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            .joinToString(":") { "%02X".format(it) }

    @Synchronized
    fun pinned(host: String): String? {
        val v = prefs?.getString("pin_$host", null)?.takeIf { it.isNotBlank() } ?: memory[host]
        return v?.takeIf { it.isNotBlank() }
    }

    @Synchronized
    fun pin(host: String, fingerprint: String) {
        memory[host] = fingerprint
        prefs?.edit()?.putString("pin_$host", fingerprint)?.apply()
    }

    /** 学校更换 VPN 证书后，由用户手动重置信任。 */
    @Synchronized
    fun reset(host: String) {
        memory.remove(host)
        prefs?.edit()?.remove("pin_$host")?.apply()
    }
}
