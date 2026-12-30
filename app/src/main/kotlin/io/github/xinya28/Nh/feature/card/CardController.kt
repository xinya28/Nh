package io.github.xinya28.Nh.feature.card

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalTime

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
    /** 校园卡服务休市时段（本地时间 00:00–06:00）：仅展示缓存快照，不发起账户刷新。 */
    val serviceClosed: Boolean = false,
)

/** 校园码独立状态：与余额等校园卡信息分离，刷新二维码只触发二维码卡片重组。 */
data class CardQrState(
    val code: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val updatedMs: Long? = null,
)

/** 校园卡页状态机：自动登录、手动登录、刷新、退出登录。 */
class CardController(private val context: Context) {
    private val store = CardStore(context)
    private val client = EasytongClient(context)

    private var token: String = ""
    private var epid: String? = null
    private var accNum: String = ""

    private val cachedSnapshot = runCatching { store.cachedSnapshot() }.getOrNull()
    private val hasPlainSession = runCatching { store.hasSessionPlain() }.getOrDefault(false)
    private val serviceClosedAtInit = isServiceClosed()

    var state by mutableStateOf(
        CardUiState(
            studentId = store.studentId(),
            // 休市时段有缓存快照即视为已登录正常（不因服务关闭掉登录）。
            loggedIn = hasPlainSession || (serviceClosedAtInit && cachedSnapshot != null),
            configured = ApiConfigStore.isFeatureConfigured(context, ApiFeature.CARD),
            accName = cachedSnapshot?.accName.orEmpty(),
            accNum = cachedSnapshot?.accNum.orEmpty(),
            cardNum = cachedSnapshot?.cardNum,
            balance = cachedSnapshot?.balance ?: 0.0,
            balanceRaw = cachedSnapshot?.balanceRaw,
            hasWallet = cachedSnapshot?.hasWallet ?: false,
            deals = cachedSnapshot?.deals.orEmpty(),
            lastUpdatedMs = cachedSnapshot?.lastUpdatedMs,
            serviceClosed = serviceClosedAtInit,
        )
    )
        private set

    /** 校园码状态独立于 [CardUiState]，避免每分钟刷新二维码时整页重组。 */
    var qrState by mutableStateOf(CardQrState())
        private set

    private var started = false
    private var lastRefreshAttemptAt = 0L

    /** 防止 refresh/refreshQr 并发遇到会话过期时重复静默重登。 */
    private val reloginMutex = Mutex()

    /** 串行化会话写入（统一认证 / 密码登录）与二维码请求，避免并发覆盖。 */
    private val sessionMutex = Mutex()
    private val qrMutex = Mutex()

    /** 会话代次：每次切换/清空会话递增，用于丢弃并发请求返回的旧会话结果。 */
    private var sessionGeneration = 0

    /**
     * 应用级作用域：统一认证回调写入 etToken 并刷新不随页面销毁/返回而取消。
     * 页面协程被取消后，会话仍会完整保存并完成一次真实刷新。
     */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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
        syncServiceClosed()
        if (!state.configured) return
        if (state.serviceClosed) {
            // 休市时段：不发起余额/交易刷新；未 start 时先恢复会话与缓存快照（不联网）。
            if (!started) start() else applyClosedCachedState()
            return
        }
        if (!started) {
            start()
            return
        }
        if (!state.loggedIn || state.refreshing || state.loading) return
        val now = System.currentTimeMillis()
        val updated = state.lastUpdatedMs
        if (updated != null && now - updated < maxAgeMs) return
        // 手动强制刷新（maxAgeMs <= 0）跳过最小间隔节流；自动刷新仍保留节流避免频繁请求。
        if (maxAgeMs > 0L && now - lastRefreshAttemptAt < MIN_REFRESH_GAP_MS) return
        lastRefreshAttemptAt = now
        refresh(silent = true)
    }

    /** 页面首次进入：有已存凭据则自动登录，否则尝试恢复未过期会话。 */
    suspend fun start() {
        if (!state.configured) return
        if (started) return
        started = true
        syncServiceClosed()
        if (state.studentId.isBlank()) {
            state = state.copy(studentId = store.studentId())
        }
        val saved: Array<String?> = withContext(Dispatchers.IO) {
            arrayOf(store.token(), store.accNum(), store.loadPassword(), store.studentId())
        }
        val savedToken = saved[0].orEmpty()
        val savedAcc = saved[1].orEmpty()
        val savedPwd = saved[2]
        val savedStudent = saved[3].orEmpty()
        if (savedToken.isNotBlank() && savedAcc.isNotBlank()) {
            if (token != savedToken || accNum != savedAcc) sessionGeneration++
            token = savedToken
            accNum = savedAcc
            epid = store.epid()
            state = state.copy(
                loggedIn = true,
                accNum = accNum,
                studentId = savedStudent.ifBlank { state.studentId },
            )
            if (state.serviceClosed) {
                // 休市时段：只恢复会话（供校园码使用）与缓存快照，不刷新余额。
                applyClosedCachedState()
                return
            }
            // 会话过期时 refresh 内部会用已保存密码静默重登一次并重试。
            refresh(silent = savedPwd == null)
            return
        }
        if (savedPwd != null && savedStudent.isNotBlank()) {
            if (state.serviceClosed) {
                // 休市时段：不自动登录（服务关闭），仅展示缓存并视为已登录正常。
                state = state.copy(studentId = savedStudent)
                applyClosedCachedState()
                return
            }
            loginInternal(savedStudent, savedPwd, force = true)
            return
        }
        if (state.serviceClosed) {
            // 休市时段不清理缓存会话标记，仅读取缓存快照。
            applyClosedCachedState()
            return
        }
        // 本机既无 token 也无保存密码：清掉可能残留的明文会话标记与缓存快照，避免误显示已登录。
        if (!state.loggedIn && cachedSnapshot == null) return
        runCatching {
            store.clearSessionKeepSessionPassword()
        }
        state = state.copy(
            loggedIn = false,
            accName = "",
            cardNum = null,
            balance = 0.0,
            balanceRaw = null,
            hasWallet = false,
            lastUpdatedMs = null,
            deals = emptyList(),
        )
    }

    /**
     * 同步校园卡服务休市状态（本地时间 00:00–06:00）。
     * 跨入休市时立即切换到缓存快照并清掉过期类错误；跨过 06:00 时重置刷新节流，交由后续刷新恢复。
     */
    private fun syncServiceClosed() {
        val closed = isServiceClosed()
        if (state.serviceClosed == closed) return
        state = state.copy(serviceClosed = closed)
        if (closed) {
            applyClosedCachedState()
        } else {
            lastRefreshAttemptAt = 0L
        }
    }

    /**
     * 休市时段专用：直接读取 [CardStore.cachedSnapshot] 渲染余额/账户/最近交易，
     * 视为已登录正常（不置 loggedIn=false、不报错误、不显示会话过期文案）。
     */
    private fun applyClosedCachedState() {
        val snap = runCatching { store.cachedSnapshot() }.getOrNull()
        val hasSession = runCatching { store.hasSessionPlain() }.getOrDefault(false)
        val treatLoggedIn = state.loggedIn || hasSession || snap != null
        state = state.copy(
            loggedIn = treatLoggedIn,
            loading = false,
            refreshing = false,
            error = null,
            serviceClosed = true,
            accName = snap?.accName ?: state.accName,
            accNum = snap?.accNum?.takeIf { it.isNotBlank() } ?: state.accNum,
            cardNum = snap?.cardNum ?: state.cardNum,
            balance = snap?.balance ?: state.balance,
            balanceRaw = snap?.balanceRaw ?: state.balanceRaw,
            hasWallet = snap?.hasWallet ?: state.hasWallet,
            lastUpdatedMs = snap?.lastUpdatedMs ?: state.lastUpdatedMs,
            deals = snap?.deals ?: state.deals,
        )
    }

    fun setError(message: String?) {
        state = state.copy(error = message, notice = null)
    }

    suspend fun login(studentId: String, password: String) {
        if (!state.configured) return
        if (state.loading) return
        val sid = studentId.trim()
        state = state.copy(
            loading = true,
            error = null,
            notice = null,
            studentId = sid,
        )
        try {
            doLoginFlow(sid, password, clearQr = true)
            store.saveStudentId(sid)
            state = state.copy(loading = false, studentId = sid)
            refresh()
        } catch (e: CancellationException) {
            state = state.copy(loading = false)
            throw e
        } catch (e: Exception) {
            state = state.copy(loading = false, error = friendlyError(e))
        }
    }

    private suspend fun loginInternal(studentId: String, password: String, force: Boolean) {
        if (state.loading) return
        state = state.copy(loading = true, error = null, notice = null, studentId = studentId)
        try {
            doLoginFlow(studentId, password, clearQr = true)
            store.saveStudentId(studentId)
            state = state.copy(loading = false, loggedIn = true)
            refresh()
        } catch (e: CancellationException) {
            state = state.copy(loading = false)
            throw e
        } catch (e: Exception) {
            state = state.copy(
                loading = false,
                error = if (state.loggedIn) {
                    null
                } else {
                    AppStrings.get(R.string.card_auto_login_failed, friendlyError(e))
                },
            )
        }
    }

    private suspend fun doLoginFlow(studentId: String, password: String, clearQr: Boolean) {
        val sys = client.getSysParams()
        val random = client.getRandomNumber()
        val encrypted = EasytongClient.encryptPassword(password, random)
        val result = client.h5Login(
            userNumber = studentId,
            encryptedPassword = encrypted,
            isScp = sys.isScp,
            sysParams = sys,
        )
        sessionGeneration++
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
        if (clearQr) {
            qrState = CardQrState()
            CardQrBitmapCache.clear()
            runCatching { store.clearCacheSnapshot() }
        }
        val notice = if (result.isDefaultPwd) {
            AppStrings.get(R.string.card_default_password_notice)
        } else {
            null
        }
        state = state.copy(
            loggedIn = true,
            studentId = studentId,
            accNum = result.accNum,
            error = null,
            notice = notice,
        )
    }

    /**
     * 统一认证 WebView 完成后写入的 etToken 会话。
     * 不保存查询密码（若之前已保存密码则保持不变），仅持久化 etToken/AccNum/EPID。
     * 由应用级作用域调用（[loginWithWebTokenAsync]）时，页面销毁也不会中断保存与刷新。
     */
    suspend fun loginWithWebToken(etToken: String, accNumRaw: String, epidRaw: String?) {
        // 串行化多次统一认证回调，避免旧会话刷新覆盖新 token。
        sessionMutex.withLock {
            loginWithWebTokenLocked(etToken, accNumRaw, epidRaw)
        }
    }

    private suspend fun loginWithWebTokenLocked(etToken: String, accNumRaw: String, epidRaw: String?) {
        // 不因已有 loading/refreshing 直接返回：统一认证刚完成时必须用新 token 建会话并强制刷新。
        state = state.copy(loading = true, refreshing = false, error = null, notice = null)
        started = true
        try {
            val newToken = etToken.trim()
            if (newToken.isBlank()) {
                throw EasytongException.LoginFailed(AppStrings.get(R.string.card_no_session_obtained))
            }
            val disk = withContext(Dispatchers.IO) {
                Triple(
                    runCatching { store.cachedAccNum() }.getOrDefault(""),
                    runCatching { store.epid() }.getOrNull(),
                    runCatching { store.studentId() }.getOrDefault(""),
                )
            }
            token = newToken
            // accNum 回退链：回调参数 → 当前状态 → 明文缓存账号 → 学号。
            val fallbackAcc = state.accNum.trim()
                .ifBlank { disk.first.trim() }
                .ifBlank { state.studentId.trim() }
            accNum = accNumRaw.trim().ifBlank { fallbackAcc }
            epid = epidRaw?.trim()?.takeIf { it.isNotBlank() } ?: disk.second
            val sid = state.studentId.ifBlank { accNum.ifBlank { disk.third } }
            if (accNum.isBlank()) accNum = sid
            sessionGeneration++
            withContext(Dispatchers.IO) { store.saveSession(sid, null, token, epid, accNum) }
            // 新会话切换账号：清掉旧快照与二维码，等待下方刷新写入新数据。
            runCatching { store.clearCacheSnapshot() }
            qrState = CardQrState()
            CardQrBitmapCache.clear()
            state = state.copy(
                loading = false,
                refreshing = false,
                loggedIn = true,
                studentId = sid,
                accNum = accNum,
                error = null,
            )
            // 登录成功必定执行一次真实刷新并等待完成（force 绕过并发标志与节流）。
            refresh(force = true)
        } catch (e: CancellationException) {
            state = state.copy(loading = false, refreshing = false)
            throw e
        } catch (e: Exception) {
            state = state.copy(loading = false, refreshing = false, error = friendlyError(e))
        }
    }

    /**
     * 在控制器应用级作用域内执行统一认证会话写入与刷新，调用方页面/作用域销毁不会取消。
     * [onFinished] 在主线程回调最终状态，仅在调用页面仍存活时用于更新提示。
     */
    fun loginWithWebTokenAsync(
        etToken: String,
        accNumRaw: String,
        epidRaw: String?,
        onFinished: ((CardUiState) -> Unit)? = null,
    ): Job = appScope.launch {
        loginWithWebToken(etToken, accNumRaw, epidRaw)
        onFinished?.invoke(state)
    }

    suspend fun refresh(silent: Boolean = false, force: Boolean = false) {
        syncServiceClosed()
        if (state.serviceClosed) {
            // 休市时段：手动/自动刷新都只读缓存，不发起网络请求、不报错。
            applyClosedCachedState()
            return
        }
        if (!force && (state.refreshing || state.loading)) return
        if (!force && !state.loggedIn && token.isBlank()) return
        lastRefreshAttemptAt = System.currentTimeMillis()
        state = state.copy(
            loading = false,
            refreshing = true,
            error = if (silent) state.error else null,
        )
        try {
            val snap = withSessionRetry {
                if (token.isBlank() || accNum.isBlank()) {
                    throw EasytongException.SessionExpired(AppStrings.get(R.string.card_session_expired))
                }
                client.fetchSnapshot(accNum, epid, token, state.cardNum)
            }
            if (!snap.epid.isNullOrBlank() && snap.epid != epid) {
                epid = snap.epid
                // 更新持久化的 EPID（不清除密码）。
                store.saveSession(state.studentId, null, token, epid, accNum)
            }
            val resolvedAccNum = snap.accNum.ifBlank { accNum }
            if (resolvedAccNum.isNotBlank()) accNum = resolvedAccNum
            val updatedAt = System.currentTimeMillis()
            runCatching {
                store.saveCacheSnapshot(
                    CardCacheSnapshot(
                        accName = snap.accName,
                        accNum = resolvedAccNum,
                        cardNum = snap.cardNum,
                        balance = snap.balance,
                        balanceRaw = snap.balanceRaw,
                        hasWallet = snap.hasWallet,
                        lastUpdatedMs = updatedAt,
                        deals = snap.deals,
                    )
                )
            }
            state = state.copy(
                loading = false,
                refreshing = false,
                loggedIn = true,
                error = null,
                accName = snap.accName,
                accNum = resolvedAccNum,
                cardNum = snap.cardNum,
                balance = snap.balance,
                balanceRaw = snap.balanceRaw,
                hasWallet = snap.hasWallet,
                deals = snap.deals,
                lastUpdatedMs = updatedAt,
            )
        } catch (e: CancellationException) {
            state = state.copy(loading = false, refreshing = false)
            throw e
        } catch (e: EasytongException.SessionExpired) {
            expireSession(AppStrings.get(R.string.card_session_expired_relogin))
        } catch (e: Exception) {
            // 刷新失败保留已缓存的余额与更新时间。
            state = state.copy(
                loading = false,
                refreshing = false,
                error = friendlyError(e),
            )
        }
    }

    /** 二维码入口先确保内存会话可用：空白时尝试从已存凭据恢复，失败返回 false。 */
    private suspend fun ensureSessionForQr(): Boolean {
        refreshConfig()
        if (state.loggedIn && token.isNotBlank() && accNum.isNotBlank()) return true
        val saved = withContext(Dispatchers.IO) {
            arrayOf(store.token(), store.accNum(), store.epid(), store.studentId())
        }
        val savedToken = saved[0].orEmpty()
        val savedAcc = saved[1].orEmpty()
        if (savedToken.isNotBlank() && savedAcc.isNotBlank()) {
            if (token != savedToken || accNum != savedAcc) sessionGeneration++
            token = savedToken
            accNum = savedAcc
            epid = saved[2]
            started = true
            state = state.copy(
                loggedIn = true,
                accNum = accNum,
                studentId = state.studentId.ifBlank { saved[3].orEmpty() },
            )
            return true
        }
        // 还没有 token 但保存了查询密码：尝试走一次自动登录恢复会话。
        if (!started && state.configured) {
            start()
            if (state.loggedIn && token.isNotBlank() && accNum.isNotBlank()) return true
        }
        return state.loggedIn && token.isNotBlank() && accNum.isNotBlank()
    }

    /** 一卡通二维码刷新：获取新码；内容属于敏感信息，不写日志。 */
    suspend fun refreshQr(force: Boolean = false) {
        if (!state.configured) return
        if (!ensureSessionForQr()) {
            val message = AppStrings.get(R.string.card_qr_login_required)
            if (qrState.error != message || qrState.loading || qrState.code != null) {
                qrState = CardQrState(error = message)
            }
            return
        }
        if (qrState.loading) return
        // 节流：已有有效二维码且 10 秒内刚刷新过时跳过（避免快速来回切 Tab 重复请求）；手动刷新可 force。
        val current = qrState
        val updated = current.updatedMs
        if (!force && current.code != null && current.error == null && updated != null &&
            System.currentTimeMillis() - updated < QR_REFRESH_THROTTLE_MS
        ) return
        val hadCode = qrState.code != null
        if (!hadCode) {
            // 仅首次无码时显示加载；已有码时静默刷新，避免「正在刷新…」闪动。
            qrState = qrState.copy(loading = true, error = null)
        }
        try {
            var attempts = 0
            while (true) {
                val usedToken = token
                val usedAcc = accNum
                val generation = sessionGeneration
                if (usedToken.isBlank() || usedAcc.isBlank()) {
                    qrState = CardQrState(error = AppStrings.get(R.string.card_qr_login_required))
                    return
                }
                val r = try {
                    qrMutex.withLock {
                        withSessionRetry { client.getH5QrCode(accNum, token) }
                    }
                } catch (e: EasytongException.SessionExpired) {
                    // 并发登录已切换会话（或已静默重登）时，基于新会话重试一次。
                    if (attempts < 1 && sessionGeneration != generation &&
                        token.isNotBlank() && accNum.isNotBlank()
                    ) {
                        attempts++
                        continue
                    }
                    throw e
                }
                if (sessionGeneration != generation) {
                    // 请求期间会话被替换：丢弃旧结果，改用新会话重试一次。
                    if (attempts < 1 && token.isNotBlank() && accNum.isNotBlank()) {
                        attempts++
                        continue
                    }
                    if (qrState.loading) qrState = qrState.copy(loading = false)
                    return
                }
                val prev = qrState
                val now = System.currentTimeMillis()
                if (prev.code == r.code && prev.error == null && !prev.loading) return
                qrState = prev.copy(
                    code = r.code,
                    loading = false,
                    error = null,
                    updatedMs = now,
                )
                return
            }
        } catch (e: CancellationException) {
            if (qrState.loading) qrState = qrState.copy(loading = false)
            throw e
        } catch (e: EasytongException.SessionExpired) {
            if (qrState.loading) qrState = qrState.copy(loading = false)
            if (isServiceClosed()) {
                // 休市期间不判定登录过期：二维码按普通请求失败处理，登录状态与缓存保持不变。
                val message = AppStrings.get(R.string.card_request_failed)
                if (qrState.error != message || qrState.loading) {
                    qrState = qrState.copy(loading = false, error = message)
                }
                applyClosedCachedState()
            } else {
                expireSession(AppStrings.get(R.string.card_session_expired_relogin))
            }
        } catch (e: Exception) {
            val message = friendlyError(e)
            if (qrState.error != message || qrState.loading) {
                qrState = qrState.copy(loading = false, error = message)
            }
        }
    }

    /**
     * 执行一次需要会话的请求；遇到会话过期时，若本机保存了密码则静默重登一次并重试原操作一次。
     */
    private suspend fun <T> withSessionRetry(block: suspend () -> T): T {
        val usedToken = token
        return try {
            block()
        } catch (e: EasytongException.SessionExpired) {
            if (!reloginWithSavedPassword(usedToken)) throw e
            block()
        }
    }

    /**
     * 使用本机保存的密码静默重登。
     * 并发场景下，等待锁期间若其他协程已更新 token 则直接复用，避免重复登录。
     */
    private suspend fun reloginWithSavedPassword(failedToken: String): Boolean = reloginMutex.withLock {
        // 休市时段跳过登录续期请求（仅二维码仍可尝试；续期失败按普通错误处理）。
        if (isServiceClosed()) return@withLock false
        if (token.isNotBlank() && token != failedToken && accNum.isNotBlank()) {
            return@withLock true
        }
        val saved = withContext(Dispatchers.IO) {
            Triple(store.loadPassword(), store.studentId(), store.accNum())
        }
        val password = saved.first?.takeIf { it.isNotBlank() } ?: return@withLock false
        val studentId = saved.second.ifBlank { state.studentId }.ifBlank { saved.third }
        if (studentId.isBlank()) return@withLock false
        try {
            // 静默重登不清空现有二维码，交由后续刷新结果覆盖。
            doLoginFlow(studentId, password, clearQr = false)
            store.saveStudentId(studentId)
            state = state.copy(loggedIn = true, studentId = studentId, loading = false, error = null)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private fun expireSession(message: String) {
        // 休市时段不把登录状态置为过期：仅回落到缓存快照。
        if (isServiceClosed()) {
            applyClosedCachedState()
            return
        }
        clearSessionOnly()
        sessionGeneration++
        qrState = CardQrState()
        CardQrBitmapCache.clear()
        state = state.copy(
            loading = false,
            refreshing = false,
            loggedIn = false,
            error = message,
            deals = emptyList(),
            accName = "",
            cardNum = null,
            balance = 0.0,
            balanceRaw = null,
            hasWallet = false,
            lastUpdatedMs = null,
        )
    }

    fun logout() {
        store.logout()
        sessionGeneration++
        token = ""
        epid = null
        accNum = ""
        qrState = CardQrState()
        CardQrBitmapCache.clear()
        state = CardUiState(
            studentId = state.studentId,
            configured = state.configured,
            serviceClosed = isServiceClosed(),
        )
    }

    private fun clearSessionOnly() {
        token = ""
        epid = null
        accNum = ""
        // 会话过期：只清会话，保留账号与已保存的加密密码，供静默重登或手动登录。
        store.clearSessionKeepSessionPassword()
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is EasytongException.VpnUnavailable ->
            e.message ?: AppStrings.get(R.string.card_no_direct_network)
        is EasytongException.Network ->
            e.message ?: AppStrings.get(R.string.card_network_failed)
        is EasytongException.LoginFailed ->
            e.message ?: AppStrings.get(R.string.card_bad_credentials)
        is EasytongException.SessionExpired ->
            e.message ?: AppStrings.get(R.string.card_session_expired_relogin)
        is EasytongException.Api ->
            e.message ?: AppStrings.get(R.string.card_request_failed)
        is EasytongException.NotConfigured ->
            e.message ?: AppStrings.get(R.string.card_api_not_configured)
        else -> AppStrings.get(
            R.string.card_operation_failed,
            e.message ?: e.javaClass.simpleName,
        )
    }

    companion object {
        /** 首页自动刷新时允许使用的校园卡数据最大年龄。 */
        const val CARD_AUTO_REFRESH_MAX_AGE_MS = 10 * 60_000L
        private const val MIN_REFRESH_GAP_MS = 15_000L
        /** 二维码刷新节流窗口：10 秒内有效二维码不重复请求。 */
        private const val QR_REFRESH_THROTTLE_MS = 10_000L
        /** 校园卡服务休市开始小时（本地时间 00:00，含）。 */
        private const val SERVICE_CLOSED_START_HOUR = 0
        /** 校园卡服务休市结束小时（本地时间 06:00，不含；6:00 起恢复）。 */
        private const val SERVICE_CLOSED_END_HOUR = 6

        /** 是否处于校园卡服务休市时段：本地时间 00:00:00 ≤ time < 06:00:00。 */
        fun isServiceClosed(now: LocalTime = LocalTime.now()): Boolean {
            val hour = now.hour
            return hour >= SERVICE_CLOSED_START_HOUR && hour < SERVICE_CLOSED_END_HOUR
        }

        @Volatile
        private var instance: CardController? = null

        /** 应用进程内共享同一份校园卡状态（首页、校园卡页共用，避免重复登录与重复请求）。 */
        fun shared(context: Context): CardController =
            instance ?: synchronized(this) {
                instance ?: CardController(context.applicationContext).also { instance = it }
            }
    }
}
