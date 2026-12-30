package io.github.xinya28.Nh.security

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * SharedPreferences 敏感字符串的透明加密工具。
 *
 * 使用 Android Keystore 的 AES/GCM 密钥（不可导出），值以 "enc1:" 前缀 + Base64(iv + ciphertext) 存储。
 * 读取旧明文时原样返回，并通过 migrateSecrets 一次性写回密文，向后兼容已有登录态。
 */
object SecureStrings {
    private const val KEY_ALIAS = "nnuhelper_secure_prefs_key"
    private const val PREFIX = "enc1:"
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    fun isEncrypted(value: String?): Boolean = value?.startsWith(PREFIX) == true

    // 进程内缓存密钥与最近解密结果：Android Keystore 每次 load/getEntry/Cipher.init 都很慢，
    // 若不缓存，页面组合时读一次敏感值就会在主线程阻塞几十毫秒导致切页掉帧。
    @Volatile
    private var cachedKey: SecretKey? = null

    private val plainCache = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 64
    }

    private fun getOrCreateKey(): SecretKey {
        cachedKey?.let { return it }
        synchronized(this) {
            cachedKey?.let { return it }
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val key = (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
                ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
                    init(
                        KeyGenParameterSpec.Builder(
                            KEY_ALIAS,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                            .build()
                    )
                }.generateKey()
            cachedKey = key
            return key
        }
    }

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.encodeToString(iv + ct, Base64.NO_WRAP)
    }

    /** 清空进程内明文解密缓存（退出登录 / 清空会话时调用，避免明文凭据常驻内存）。 */
    fun clearCache() {
        synchronized(plainCache) { plainCache.clear() }
    }

    /** 解密失败（例如密钥被清除）时返回 null，而不是抛异常导致启动崩溃。 */
    fun decrypt(value: String?): String? {
        if (value == null) return null
        if (!isEncrypted(value)) return value
        synchronized(plainCache) { plainCache[value]?.let { return it } }
        val plain = runCatching {
            val bytes = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
            if (bytes.size <= GCM_IV_LEN) return ""
            val iv = bytes.copyOfRange(0, GCM_IV_LEN)
            val ct = bytes.copyOfRange(GCM_IV_LEN, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.getOrNull()
        if (plain != null) synchronized(plainCache) { plainCache[value] = plain }
        return plain
    }
}

/** 读取可能已加密的字符串，兼容旧明文。 */
fun SharedPreferences.getSecretString(key: String, defValue: String? = null): String? {
    val raw = getString(key, null) ?: return defValue
    return SecureStrings.decrypt(raw) ?: defValue
}

fun SharedPreferences.Editor.putSecretString(key: String, value: String?): SharedPreferences.Editor =
    if (value == null) remove(key) else putString(key, SecureStrings.encrypt(value))

/** 把指定键的旧明文值就地升级为密文。 */
fun SharedPreferences.migrateSecrets(vararg keys: String) {
    val ed = edit()
    var changed = false
    for (key in keys) {
        val raw = getString(key, null) ?: continue
        if (raw.isNotEmpty() && !SecureStrings.isEncrypted(raw)) {
            runCatching { ed.putString(key, SecureStrings.encrypt(raw)) }
                .onSuccess { changed = true }
        }
    }
    if (changed) ed.apply()
}
