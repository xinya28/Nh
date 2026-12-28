package io.github.xinya28.Nh.feature.card

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature

data class CardUiState(
    val studentId: String = "",
    val loggedIn: Boolean = false,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val accName: String = "",
    val accNum: String = "",
    val cardNum: String? = null,
    val balance: Double = 0.0,
    val balanceRaw: String? = null,
    val hasWallet: Boolean = false,
    val deals: List<DealRecord> = emptyList(),
    val lastUpdatedMs: Long? = null,
    val notice: String? = null,
    val configured: Boolean = true,
    val qrCode: String? = null,
    val qrLoading: Boolean = false,
    val qrError: String? = null,
    val qrUpdatedMs: Long? = null,
)

/** 校园卡页状态机：自动登录、手动登录、刷新、退出登录。 */
class CardController(private val context: Context) {
    private val store = CardStore(context)
    private val client = EasytongClient(context)

    private var token: String = ""
    private var epid: String? = null
    private var accNum: String = ""

    var state by mutableStateOf(
        CardUiState(
            studentId = store.studentId(),
            configured = ApiConfigStore.isFeatureConfigured(context, ApiFeature.CARD),
        )
    )
        private set

    private var started = false
    private var lastRefreshAttemptAt = 0L

    /** 接口配置可能刚变更：同步配置状态（由页面在配置变化时调用）。 */
    fun refreshConfig() {
        val now = ApiConfigStore.isFeatureConfigured(context, ApiFeature.CARD)
        if (now != state.configured) {
            state = state.copy(configured = now)
            if (!now) started = false
        }
    }

    /**
     * 首页等入口共用的自动刷新入口：
     * - 尚未 start 时先 [start]（内部按已存凭据自动登录并拉取一次）；
     * - 已登录且距上次成功刷新超过 [maxAgeMs] 时静默刷新（15 秒内不重复请求）。
     */
    suspend fun ensureFresh(maxAgeMs: Long = CARD_AUTO_REFRESH_MAX_AGE_MS) {
        refreshConfig()
        if (!state.configured) return
        if (!started) {
            start()
            return
        }
        if (!state.loggedIn || state.refreshing || state.loading) return
        val now = System.currentTimeMillis()
        val updated = state.lastUpdatedMs
        if (updated != null && now - updated < maxAgeMs) return
        if (now - lastRefreshAttemptAt < MIN_REFRESH_GAP_MS) return
        lastRefreshAttemptAt = now
        refresh(silent = true)
    }

    /** 页面首次进入：有已存凭据则自动登录，否则尝试恢复未过期会话。 */
    suspend fun start() {
        if (!state.configured) return
        if (started) return
        started = true
        if (state.studentId.isBlank()) {
            state = state.copy(studentId = store.studentId())
        }
        val saved: Array<String?> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            arrayOf(store.token(), store.accNum(), store.loadPassword(), store.studentId())
        }
        val savedToken = saved[0].orEmpty()
        val savedAcc = saved[1].orEmpty()
        val savedPwd = saved[2]
        val savedStudent = saved[3].orEmpty()
        if (savedToken.isNotBlank() && savedAcc.isNotBlank()) {
            token = savedToken
            accNum = savedAcc
            epid = store.epid()
            state = state.copy(
                loggedIn = true,
                accNum = accNum,
                studentId = savedStudent.ifBlank { state.studentId },
            )
            refresh(silent = savedPwd == null)
            if (!state.loggedIn && savedPwd != null && state.studentId.isNotBlank()) {
                // 会话失效但保存了密码：用密码自动重登一次。
                loginInternal(state.studentId, savedPwd, force = true)
            }
            return
        }
        if (savedPwd != null && savedStudent.isNotBlank()) {
            loginInternal(savedStudent, savedPwd, force = true)
        }
    }

    fun setError(message: String?) {
        state = state.copy(error = message, notice = null)
    }

    suspend fun login(studentId: String, password: String) {
        if (!state.configured) return
        if (state.loading) return
        state = state.copy(
            loading = true,
            error = null,
            notice = null,
            studentId = studentId.trim(),
        )
        try {
            doLoginFlow(studentId.trim(), password)
            store.saveStudentId(studentId.trim())
            state = state.copy(loading = false, studentId = studentId.trim())
            refresh()
        } catch (e: Exception) {
            state = state.copy(loading = false, error = friendlyError(e))
        }
    }

    private suspend fun loginInternal(studentId: String, password: String, force: Boolean) {
        if (state.loading) return
        state = state.copy(loading = true, error = null, notice = null, studentId = studentId)
        try {
            doLoginFlow(studentId, password)
            store.saveStudentId(studentId)
            state = state.copy(loading = false, loggedIn = true)
            refresh()
        } catch (e: Exception) {
            state = state.copy(
                loading = false,
                error = if (state.loggedIn) null else "自动登录失败：${friendlyError(e)}",
            )
        }
    }

    private suspend fun doLoginFlow(studentId: String, password: String) {
        val sys = client.getSysParams()
        val random = client.getRandomNumber()
        val encrypted = EasytongClient.encryptPassword(password, random)
        val result = client.h5Login(
            userNumber = studentId,
            encryptedPassword = encrypted,
            isScp = sys.isScp,
            sysParams = sys,
        )
        token = result.token
        accNum = result.accNum
        epid = result.epid
        store.saveSession(
            studentId = studentId,
            password = password,
            token = result.token,
            epid = result.epid,
            accNum = result.accNum,
        )
        val notice = if (result.isDefaultPwd) "检测到正在使用初始查询密码，建议尽快修改" else null
        state = state.copy(
            loggedIn = true,
            accNum = result.accNum,
            error = null,
            notice = notice,
        )
    }

    /**
     * 统一认证 WebView 完成后写入的 etToken 会话。
     * 不保存查询密码，仅持久化 etToken/AccNum/EPID。
     */
    suspend fun loginWithWebToken(etToken: String, accNumRaw: String, epidRaw: String?) {
        if (state.loading) return
        state = state.copy(loading = true, error = null, notice = null)
        try {
            token = etToken.trim()
            if (token.isBlank()) throw EasytongException.LoginFailed("未获取到校园卡会话")
            accNum = accNumRaw.trim().ifBlank { state.studentId.trim() }
            epid = epidRaw?.trim()?.takeIf { it.isNotBlank() } ?: store.epid()
            val sid = state.studentId.ifBlank { accNum }
            store.saveSession(sid, null, token, epid, accNum)
            state = state.copy(
                loading = false,
                loggedIn = true,
                studentId = sid,
                accNum = accNum,
                error = null,
            )
            refresh()
        } catch (e: Exception) {
            state = state.copy(loading = false, error = friendlyError(e))
        }
    }

    suspend fun refresh(silent: Boolean = false) {
        if (state.refreshing || state.loading) return
        if (!state.loggedIn && token.isBlank()) return
        lastRefreshAttemptAt = System.currentTimeMillis()
        state = state.copy(refreshing = true, error = if (silent) state.error else null)
        try {
            if (token.isBlank() || accNum.isBlank()) throw EasytongException.SessionExpired("登录已过期")
            val snap = client.fetchSnapshot(accNum, epid, token, state.cardNum)
            if (!snap.epid.isNullOrBlank() && snap.epid != epid) {
                epid = snap.epid
                // 更新持久化的 EPID（不清除密码）。
                store.saveSession(state.studentId, null, token, epid, accNum)
            }
            state = state.copy(
                refreshing = false,
                loggedIn = true,
                error = null,
                accName = snap.accName,
                accNum = snap.accNum,
                cardNum = snap.cardNum,
                balance = snap.balance,
                balanceRaw = snap.balanceRaw,
                hasWallet = snap.hasWallet,
                deals = snap.deals,
                lastUpdatedMs = System.currentTimeMillis(),
            )
        } catch (e: EasytongException.SessionExpired) {
            expireSession("登录已过期，请重新登录")
        } catch (e: Exception) {
            state = state.copy(
                refreshing = false,
                error = friendlyError(e),
            )
        }
    }

    /** 一卡通支付付款码刷新：获取新码；内容属于敏感付款码，不写日志。 */
    suspend fun refreshQr() {
        if (!state.loggedIn || token.isBlank() || accNum.isBlank()) return
        if (state.qrLoading) return
        state = state.copy(qrLoading = true, qrError = null)
        try {
            val r = client.getH5QrCode(accNum, token)
            state = state.copy(
                qrCode = r.code,
                qrLoading = false,
                qrError = null,
                qrUpdatedMs = System.currentTimeMillis(),
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            state = state.copy(qrLoading = false)
            throw e
        } catch (e: EasytongException.SessionExpired) {
            expireSession("登录已过期，请重新登录")
        } catch (e: Exception) {
            state = state.copy(qrLoading = false, qrError = friendlyError(e))
        }
    }

    private fun expireSession(message: String) {
        clearSessionOnly()
        state = state.copy(
            refreshing = false,
            qrLoading = false,
            loggedIn = false,
            error = message,
            qrCode = null,
            qrError = null,
            qrUpdatedMs = null,
            deals = emptyList(),
            accName = "",
            cardNum = null,
            balance = 0.0,
            hasWallet = false,
        )
    }

    fun logout() {
        store.logout()
        token = ""
        epid = null
        accNum = ""
        state = CardUiState(studentId = state.studentId)
    }

    private fun clearSessionOnly() {
        token = ""
        epid = null
        accNum = ""
        // 会话过期：清掉 token 与保存的密码，保留账号供重新登录时预填。
        store.logout()
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is EasytongException.VpnUnavailable -> e.message ?: "无法直连校园网"
        is EasytongException.Network -> e.message ?: "网络请求失败"
        is EasytongException.LoginFailed -> e.message ?: "账号或密码错误"
        is EasytongException.SessionExpired -> e.message ?: "登录已过期，请重新登录"
        is EasytongException.Api -> e.message ?: "请求失败"
        is EasytongException.NotConfigured -> e.message ?: "校园卡接口未配置"
        else -> "操作失败：${e.message ?: e.javaClass.simpleName}"
    }

    companion object {
        /** 首页自动刷新时允许使用的校园卡数据最大年龄。 */
        const val CARD_AUTO_REFRESH_MAX_AGE_MS = 10 * 60_000L
        private const val MIN_REFRESH_GAP_MS = 15_000L

        @Volatile
        private var instance: CardController? = null

        /** 应用进程内共享同一份校园卡状态（首页、校园卡页共用，避免重复登录与重复请求）。 */
        fun shared(context: Context): CardController =
            instance ?: synchronized(this) {
                instance ?: CardController(context.applicationContext).also { instance = it }
            }
    }
}
