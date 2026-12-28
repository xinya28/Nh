package io.github.xinya28.Nh.feature.card

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.xinya28.Nh.security.getSecretString
import io.github.xinya28.Nh.security.migrateSecrets
import io.github.xinya28.Nh.security.putSecretString
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 校园卡账号与登录态存储（SharedPreferences）。
 * 密码使用 Android Keystore 的 AES/GCM 密钥加密后再保存，避免明文落盘。
 */
class CardStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val appPrefs = appContext.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        prefs.migrateSecrets(KEY_TOKEN, KEY_EPID, KEY_ACC_NUM)
    }

    fun studentId(): String =
        prefs.getString(KEY_STUDENT_ID, "").orEmpty().ifBlank {
            // 与 AppState（OOBE 账号设置）共用账号：读取同一 SharedPreferences 键，只读不写。
            appPrefs.getString(APP_KEY_STUDENT_ID, "").orEmpty()
        }

    fun saveStudentId(id: String) {
        prefs.edit().putString(KEY_STUDENT_ID, id).apply()
    }

    fun saveSession(studentId: String, password: String?, token: String, epid: String?, accNum: String) {
        val ed = prefs.edit()
            .putString(KEY_STUDENT_ID, studentId)
            .putSecretString(KEY_TOKEN, token)
            .putSecretString(KEY_EPID, epid.orEmpty())
            .putSecretString(KEY_ACC_NUM, accNum)
        if (password != null) {
            val enc = runCatching { encrypt(password) }.getOrNull()
            ed.putString(KEY_PASSWORD_ENC, enc)
        }
        ed.apply()
    }

    fun loadPassword(): String? {
        val enc = prefs.getString(KEY_PASSWORD_ENC, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { decrypt(enc) }.getOrNull()
    }

    fun token(): String = prefs.getSecretString(KEY_TOKEN, "").orEmpty()
    fun epid(): String? = prefs.getSecretString(KEY_EPID, null)?.takeIf { it.isNotBlank() }
    fun accNum(): String = prefs.getSecretString(KEY_ACC_NUM, "").orEmpty()

    /** 手动退出：清除会话与已保存密码，保留账号用于下次预填。 */
    fun logout() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_EPID)
            .remove(KEY_ACC_NUM)
            .remove(KEY_PASSWORD_ENC)
            .apply()
    }

    /** 会话过期：仅清除会话字段，保留账号与已保存的加密密码，供静默重登或手动登录使用。 */
    fun clearSessionKeepSessionPassword() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_EPID)
            .remove(KEY_ACC_NUM)
            .apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + ct, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        if (bytes.size <= GCM_IV_LEN) return ""
        val iv = bytes.copyOfRange(0, GCM_IV_LEN)
        val ct = bytes.copyOfRange(GCM_IV_LEN, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    companion object {
        private const val PREFS_NAME = "campus_card_prefs"
        private const val APP_PREFS_NAME = "campus_helper_prefs"
        private const val APP_KEY_STUDENT_ID = "student_id"
        private const val KEY_STUDENT_ID = "student_id"
        private const val KEY_TOKEN = "et_token"
        private const val KEY_EPID = "epid"
        private const val KEY_ACC_NUM = "acc_num"
        private const val KEY_PASSWORD_ENC = "password_enc"
        private const val KEY_ALIAS = "campus_card_pwd_key"
        private const val GCM_IV_LEN = 12
        private const val GCM_TAG_BITS = 128
    }
}
