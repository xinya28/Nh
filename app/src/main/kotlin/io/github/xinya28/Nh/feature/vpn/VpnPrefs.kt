package io.github.xinya28.Nh.feature.vpn

import android.content.Context
import android.content.SharedPreferences
import io.github.xinya28.Nh.security.getSecretString
import io.github.xinya28.Nh.security.putSecretString

/**
 * 校园 VPN 门户登录的本地偏好存储。
 *
 * 只保存「保存密码 / 自动登录」开关与账号密码：
 * - 账号与密码都通过 SecureStrings（Android Keystore AES/GCM）加密后写入 SharedPreferences（enc1: 前缀），
 *   绝不落明文、不写日志；旧版明文账号读取时兼容并在下次保存时升级为密文；
 * - 关闭「保存密码」时同时清除已保存的密码和账号，并关闭「自动登录」；
 * - 这里不保存任何 VPN 连接状态，VPN 连接仅由页面第一项的手动开关控制。
 */
object VpnPrefs {
    private const val PREFS_NAME = "vpn_portal_prefs"
    private const val KEY_SAVE_PASSWORD = "save_password"
    private const val KEY_AUTO_LOGIN = "auto_login"
    private const val KEY_ACCOUNT = "account"
    private const val KEY_PASSWORD = "password"

    data class SavedCredentials(val account: String, val password: String)

    fun get(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSavePasswordEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_SAVE_PASSWORD, false)

    /** 开启/关闭保存密码。关闭时清除已保存的密码与账号，并同时关闭自动登录。 */
    fun setSavePasswordEnabled(prefs: SharedPreferences, enabled: Boolean) {
        if (enabled) {
            prefs.edit().putBoolean(KEY_SAVE_PASSWORD, true).apply()
        } else {
            prefs.edit()
                .putBoolean(KEY_SAVE_PASSWORD, false)
                .putBoolean(KEY_AUTO_LOGIN, false)
                .remove(KEY_PASSWORD)
                .remove(KEY_ACCOUNT)
                .apply()
        }
    }

    fun isAutoLoginEnabled(prefs: SharedPreferences): Boolean =
        isSavePasswordEnabled(prefs) && prefs.getBoolean(KEY_AUTO_LOGIN, false)

    fun setAutoLoginEnabled(prefs: SharedPreferences, enabled: Boolean) {
        if (enabled && !isSavePasswordEnabled(prefs)) {
            // 未开启保存密码时不能开启自动登录。
            prefs.edit().putBoolean(KEY_AUTO_LOGIN, false).apply()
            return
        }
        prefs.edit().putBoolean(KEY_AUTO_LOGIN, enabled).apply()
    }

    /** 保存账号与加密后的密码。调用方应确保此时「保存密码」已开启。 */
    fun saveCredentials(prefs: SharedPreferences, account: String, password: String) {
        prefs.edit()
            .putSecretString(KEY_ACCOUNT, account)
            .putSecretString(KEY_PASSWORD, password)
            .apply()
    }

    /** 读取已保存的账号与解密后的密码；未开启保存密码或密码为空/解密失败时返回 null。 */
    fun loadCredentials(prefs: SharedPreferences): SavedCredentials? {
        if (!isSavePasswordEnabled(prefs)) return null
        val account = prefs.getSecretString(KEY_ACCOUNT, null).orEmpty()
        val password = prefs.getSecretString(KEY_PASSWORD, null).orEmpty()
        if (account.isEmpty() && password.isEmpty()) return null
        return SavedCredentials(account, password)
    }
}
