package io.github.xinya28.Nh.feature.card

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.xinya28.Nh.security.getSecretString
import io.github.xinya28.Nh.security.migrateSecrets
import io.github.xinya28.Nh.security.putSecretString
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** 最近一次成功刷新的校园卡快照（明文缓存，仅用于启动首帧展示，不含凭据）。 */
data class CardCacheSnapshot(
    val accName: String = "",
    val accNum: String = "",
    val cardNum: String? = null,
    val balance: Double = 0.0,
    val balanceRaw: String? = null,
    val hasWallet: Boolean = false,
    val lastUpdatedMs: Long? = null,
    val deals: List<DealRecord> = emptyList(),
)

/**
 * 校园卡账号与登录态存储（SharedPreferences）。
 * 密码使用 Android Keystore 的 AES/GCM 密钥加密后再保存，避免明文落盘。
 * 余额快照与「是否存在会话」标记存放在独立的明文 SharedPreferences 中，
 * 以便启动首帧无需解密 Keystore 即可展示上次余额。
 */
class CardStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val appPrefs = appContext.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)
    private val cachePrefs = appContext.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)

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
        cachePrefs.edit().putBoolean(KEY_HAS_SESSION, true).apply()
    }

    fun loadPassword(): String? {
        val enc = prefs.getString(KEY_PASSWORD_ENC, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { decrypt(enc) }.getOrNull()
    }

    fun token(): String = prefs.getSecretString(KEY_TOKEN, "").orEmpty()
    fun epid(): String? = prefs.getSecretString(KEY_EPID, null)?.takeIf { it.isNotBlank() }
    fun accNum(): String = prefs.getSecretString(KEY_ACC_NUM, "").orEmpty()

    /** 明文会话存在标记：启动首帧无需读取 Keystore 即可判断是否展示缓存余额。 */
    fun hasSessionPlain(): Boolean = cachePrefs.getBoolean(KEY_HAS_SESSION, false)

    /** 读取最近一次成功刷新的缓存快照（明文，读取开销低）。 */
    fun cachedSnapshot(): CardCacheSnapshot? {
        if (!cachePrefs.contains(KEY_CACHE_UPDATED_MS)) return null
        return CardCacheSnapshot(
            accName = cachePrefs.getString(KEY_CACHE_ACC_NAME, "").orEmpty(),
            accNum = cachePrefs.getString(KEY_CACHE_ACC_NUM, "").orEmpty(),
            cardNum = cachePrefs.getString(KEY_CACHE_CARD_NUM, null)?.takeIf { it.isNotBlank() },
            balance = java.lang.Double.longBitsToDouble(
                cachePrefs.getLong(KEY_CACHE_BALANCE_BITS, java.lang.Double.doubleToRawLongBits(0.0))
            ),
            balanceRaw = cachePrefs.getString(KEY_CACHE_BALANCE_RAW, null),
            hasWallet = cachePrefs.getBoolean(KEY_CACHE_HAS_WALLET, false),
            lastUpdatedMs = cachePrefs.getLong(KEY_CACHE_UPDATED_MS, 0L).takeIf { it > 0L },
            deals = decodeDeals(cachePrefs.getString(KEY_CACHE_DEALS, null)),
        )
    }

    /** 最近交易缓存：用于休市时段（0:00–6:00）直接展示上次成功刷新的流水。 */
    private fun encodeDeals(deals: List<DealRecord>): String {
        val arr = JSONArray()
        deals.forEach { d ->
            val total: Any = d.totalMoney ?: JSONObject.NULL
            arr.put(
                JSONObject()
                    .put("money", d.money)
                    .put("moneyText", d.moneyText)
                    .put("dealDate", d.dealDate)
                    .put("dealTime", d.dealTime)
                    .put("category", d.category)
                    .put("feeNumStr", d.feeNumStr)
                    .put("locationNumStr", d.locationNumStr)
                    .put("totalMoney", total)
            )
        }
        return arr.toString()
    }

    private fun decodeDeals(raw: String?): List<DealRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        DealRecord(
                            money = o.optDouble("money", 0.0),
                            moneyText = o.optString("moneyText", ""),
                            dealDate = o.optString("dealDate", ""),
                            dealTime = o.optString("dealTime", ""),
                            category = o.optString("category", ""),
                            feeNumStr = o.optString("feeNumStr", ""),
                            locationNumStr = o.optString("locationNumStr", ""),
                            totalMoney = if (o.isNull("totalMoney")) null else o.optDouble("totalMoney"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /** 明文缓存中的账号（无缓存时为空），避免启动路径解密 Keystore。 */
    fun cachedAccNum(): String = cachePrefs.getString(KEY_CACHE_ACC_NUM, "").orEmpty()

    /** 刷新成功后保存快照，供下次启动首帧展示。 */
    fun saveCacheSnapshot(snapshot: CardCacheSnapshot) {
        cachePrefs.edit()
            .putString(KEY_CACHE_ACC_NAME, snapshot.accName)
            .putString(KEY_CACHE_ACC_NUM, snapshot.accNum)
            .putString(KEY_CACHE_CARD_NUM, snapshot.cardNum)
            .putLong(
                KEY_CACHE_BALANCE_BITS,
                java.lang.Double.doubleToRawLongBits(snapshot.balance),
            )
            .putString(KEY_CACHE_BALANCE_RAW, snapshot.balanceRaw)
            .putBoolean(KEY_CACHE_HAS_WALLET, snapshot.hasWallet)
            .putString(KEY_CACHE_DEALS, encodeDeals(snapshot.deals))
            .putLong(KEY_CACHE_UPDATED_MS, snapshot.lastUpdatedMs ?: System.currentTimeMillis())
            // 刷新成功说明当前 token 仍然有效：同步明文会话标记，下次冷启动首帧即可直接展示该缓存余额。
            .putBoolean(KEY_HAS_SESSION, true)
            .apply()
    }

    /** 清空余额快照（退出登录 / 会话过期 / 切换账号）。 */
    fun clearCacheSnapshot() {
        cachePrefs.edit()
            .remove(KEY_CACHE_ACC_NAME)
            .remove(KEY_CACHE_ACC_NUM)
            .remove(KEY_CACHE_CARD_NUM)
            .remove(KEY_CACHE_BALANCE_BITS)
            .remove(KEY_CACHE_BALANCE_RAW)
            .remove(KEY_CACHE_HAS_WALLET)
            .remove(KEY_CACHE_DEALS)
            .remove(KEY_CACHE_UPDATED_MS)
            .apply()
    }

    /** 手动退出：清除会话与已保存密码，保留账号用于下次预填。 */
    fun logout() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_EPID)
            .remove(KEY_ACC_NUM)
            .remove(KEY_PASSWORD_ENC)
            .apply()
        cachePrefs.edit()
            .putBoolean(KEY_HAS_SESSION, false)
            .apply()
        clearCacheSnapshot()
    }

    /** 会话过期：仅清除会话字段，保留账号与已保存的加密密码，供静默重登或手动登录使用。 */
    fun clearSessionKeepSessionPassword() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_EPID)
            .remove(KEY_ACC_NUM)
            .apply()
        cachePrefs.edit()
            .putBoolean(KEY_HAS_SESSION, false)
            .apply()
        clearCacheSnapshot()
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
        private const val CACHE_PREFS_NAME = "campus_card_cache_prefs"
        private const val APP_PREFS_NAME = "campus_helper_prefs"
        private const val KEY_HAS_SESSION = "has_session"
        private const val KEY_CACHE_ACC_NAME = "cache_acc_name"
        private const val KEY_CACHE_ACC_NUM = "cache_acc_num"
        private const val KEY_CACHE_CARD_NUM = "cache_card_num"
        private const val KEY_CACHE_BALANCE_BITS = "cache_balance_bits"
        private const val KEY_CACHE_BALANCE_RAW = "cache_balance_raw"
        private const val KEY_CACHE_HAS_WALLET = "cache_has_wallet"
        private const val KEY_CACHE_DEALS = "cache_deals"
        private const val KEY_CACHE_UPDATED_MS = "cache_updated_ms"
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
