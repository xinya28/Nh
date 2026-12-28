package io.github.xinya28.Nh.feature.water

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 用水码界面状态。 */
data class WaterCodeState(
    val code: String? = null,
    val expireAtMillis: Long? = null,
    val fetchedAtMillis: Long? = null,
    val error: String? = null,
    val loading: Boolean = false,
    val configured: Boolean = false,
    /** ranValidTime（分钟）。 */
    val validMinutes: Int? = null,
    /** ranIntervalTime（秒）：两次获取用水码的最小间隔。 */
    val intervalSeconds: Int? = null,
    /** ranGetTimes：今日剩余获取次数（还能获取/重新获取新码几次）。 */
    val remainTimes: Int? = null,
    /** ranValidTimes：当前用水码的可用次数。 */
    val usableTimes: Int? = null,
    /** 当前没有有效用水码，需用户到官方「生活用水」页面点击获取（不是错误）。 */
    val needAcquire: Boolean = false,
    /** 正在调用 createRanCode（用户主动点击获取中）。 */
    val acquiring: Boolean = false,
    /** 获取用水码（createRanCode）失败信息。 */
    val acquireError: String? = null,
    /** 缺少校园卡登录态（AccNum 为空/会话失效），UI 应提供「去登录校园卡」入口。 */
    val needsCardLogin: Boolean = false,
)

/**
 * 用水码控制器（应用内单例）：
 * - 只做「查询当前用水码」（queryRanCode），**不自动调用 createRanCode**（会扣次数）；
 * - 自动刷新节流：无码/有码均按 max(配置间隔, 5 分钟, ranIntervalTime) 低频查询；
 *   码已过期时按 60 秒间隔查询；出错后 30 秒内不自动重试；
 * - 手动刷新 force=true，带 5 秒节流；
 * - 未配置 / 未登录时仅给出清晰状态，不反复请求。
 */
object WaterCodeController {
    private const val FORCE_THROTTLE_MS = 5_000L
    private const val AUTO_ERROR_THROTTLE_MS = 30_000L
    private const val MIN_AUTO_INTERVAL_MS = 5 * 60_000L
    private const val EXPIRED_RETRY_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(WaterCodeState())
    val state: StateFlow<WaterCodeState> = _state.asStateFlow()

    @Volatile
    private var appContext: Context? = null
    private var store: WaterCodeStore? = null
    private var loopJob: Job? = null
    private var configJob: Job? = null
    private var client: WaterCodeClient? = null

    @Volatile
    private var lastRequestAtMs: Long = 0L

    @Volatile
    private var lastErrorAtMs: Long = 0L

    /** 配置缓存：由 [syncConfigured] 在配置变化时更新，避免 1s 循环里反复 resolve 构建对象。 */
    @Volatile
    private var cfgConfigured: Boolean = false

    @Volatile
    private var cfgRefreshIntervalMs: Long = MIN_AUTO_INTERVAL_MS

    /** 前台启动：加载缓存、监听配置、开始定期检查循环（幂等）；由 MainActivity 随前后台调用。 */
    @Synchronized
    fun start(context: Context) {
        val app = context.applicationContext
        ApiConfigStore.bind(app)
        if (appContext == null) {
            appContext = app
            val s = WaterCodeStore(app)
            store = s
            client = WaterCodeClient(app)
            // 读缓存含 Keystore 解密，放到 IO 线程（本对象 scope 即 IO），避免首页组合时阻塞主线程
            scope.launch {
                val cached = runCatching { s.load() }.getOrNull()
                _state.value = _state.value.copy(
                    code = cached?.code,
                    expireAtMillis = cached?.expireAtMillis,
                    fetchedAtMillis = cached?.fetchedAtMillis,
                    validMinutes = cached?.validMinutes,
                    remainTimes = cached?.remainTimes,
                    usableTimes = cached?.usableTimes,
                    needAcquire = cached?.fetchedAtMillis != null && cached?.code == null,
                )
            }
        }
        // syncConfigured 会 resolve 配置，移到 IO scope 内执行（collect 初次发射即同步一次），避免 onStart 阻塞主线程。
        if (configJob?.isActive != true) {
            configJob = scope.launch {
                ApiConfigStore.state.collect {
                    syncConfigured()
                }
            }
        }
        if (loopJob?.isActive != true) {
            AppLogger.i("WaterCode", "自动轮询启动")
            loopJob = scope.launch {
                while (isActive) {
                    if (shouldAutoRefresh()) {
                        doRefresh(force = false)
                    }
                    // 自动刷新的最小粒度是分钟级，5 秒检查一次即可，无需每秒唤醒协程。
                    delay(5_000L)
                }
            }
        }
    }

    /** 退到后台：停止轮询与配置监听，但保留已加载的状态/缓存（幂等）。 */
    @Synchronized
    fun stop() {
        val wasRunning = loopJob?.isActive == true || configJob?.isActive == true
        loopJob?.cancel()
        loopJob = null
        configJob?.cancel()
        configJob = null
        if (wasRunning) AppLogger.i("WaterCode", "自动轮询停止")
    }

    /** 是否已过期（无过期时间视为已过期）。 */
    fun isExpired(now: Long = System.currentTimeMillis()): Boolean {
        val exp = _state.value.expireAtMillis ?: return true
        return now >= exp
    }

    /** 手动刷新；force=true 时带 5 秒节流，force=false 按自动规则判断。 */
    fun refresh(force: Boolean = false) {
        if (appContext == null) return
        scope.launch {
            if (!force && !shouldAutoRefresh()) return@launch
            if (force && System.currentTimeMillis() - lastRequestAtMs < FORCE_THROTTLE_MS) return@launch
            doRefresh(force = true)
        }
    }

    private fun syncConfigured() {
        val app = appContext ?: return
        val cfg = ApiConfigStore.resolve(app, ApiFeature.WATER).water
        val configured = cfg.isConfigured()
        cfgConfigured = configured
        cfgRefreshIntervalMs = cfg.refreshIntervalMinutesSafe() * 60_000L
        val cur = _state.value
        if (cur.configured != configured) {
            _state.value = cur.copy(configured = configured, error = if (configured) cur.error else null)
        }
    }

    private fun effectiveIntervalMs(intervalSeconds: Int?): Long {
        val serverMs = (intervalSeconds ?: 0).coerceAtLeast(0) * 1000L
        return maxOf(cfgRefreshIntervalMs, MIN_AUTO_INTERVAL_MS, serverMs)
    }

    private fun shouldAutoRefresh(now: Long = System.currentTimeMillis()): Boolean {
        if (appContext == null || !cfgConfigured) return false
        val s = _state.value
        if (s.loading) return false
        if (lastErrorAtMs > 0L && now - lastErrorAtMs < AUTO_ERROR_THROTTLE_MS) return false
        val intervalMs = effectiveIntervalMs(s.intervalSeconds)
        val fetchedAt = s.fetchedAtMillis
        if (fetchedAt == null) return now - lastRequestAtMs >= FORCE_THROTTLE_MS
        if (s.code.isNullOrBlank()) {
            // 无有效码：低频查询即可；用户去官方页面获取后，下次查询/手动刷新就能拿到。
            return now - fetchedAt >= intervalMs
        }
        val expireAt = s.expireAtMillis
        if (expireAt != null && now >= expireAt) {
            // 已过期：低频复用旧码直到服务端清理/用户重新获取，避免高频重复查询。
            return now - fetchedAt >= EXPIRED_RETRY_MS && now - lastRequestAtMs >= EXPIRED_RETRY_MS
        }
        return now - fetchedAt >= intervalMs
    }

    private suspend fun doRefresh(force: Boolean) {
        val app = appContext ?: return
        val c = client ?: return
        val cfg = ApiConfigStore.resolve(app, ApiFeature.WATER).water
        if (!cfg.isConfigured()) {
            _state.value = _state.value.copy(
                configured = false,
                loading = false,
                error = AppStrings.get(R.string.water_api_not_configured),
            )
            return
        }
        if (_state.value.loading) return
        if (lastErrorAtMs > 0L && !force && System.currentTimeMillis() - lastErrorAtMs < AUTO_ERROR_THROTTLE_MS) return
        lastRequestAtMs = System.currentTimeMillis()
        _state.value = _state.value.copy(loading = true, configured = true, needsCardLogin = false)
        try {
            val result = c.fetch()
            val now = System.currentTimeMillis()
            val hasCode = !result.code.isNullOrBlank()
            store?.save(
                code = result.code,
                expireAtMillis = result.expireAtMillis,
                fetchedAtMillis = now,
                validMinutes = result.validMinutes,
                remainTimes = result.remainTimes,
                usableTimes = result.usableTimes,
            )
            lastErrorAtMs = 0L
            _state.value = WaterCodeState(
                code = result.code,
                expireAtMillis = result.expireAtMillis,
                fetchedAtMillis = now,
                error = null,
                loading = false,
                configured = true,
                validMinutes = result.validMinutes,
                intervalSeconds = result.intervalSeconds,
                remainTimes = result.remainTimes,
                usableTimes = result.usableTimes,
                needAcquire = !hasCode,
            )
            AppLogger.i("WaterCode", "查询成功 code=${if (hasCode) "有码(${result.code?.length}位)" else "无码"} validMinutes=${result.validMinutes} remainTimes=${result.remainTimes} usableTimes=${result.usableTimes}")
        } catch (e: WaterCodeException.SessionExpired) {
            AppLogger.w("WaterCode", "会话过期: ${e.message}")
            lastErrorAtMs = System.currentTimeMillis()
            _state.value = _state.value.copy(
                loading = false,
                error = AppStrings.get(R.string.water_session_expired_detail, e.message.orEmpty()),
                needsCardLogin = true,
            )
        } catch (e: WaterCodeException.NotLoggedIn) {
            lastErrorAtMs = System.currentTimeMillis()
            _state.value = _state.value.copy(loading = false, error = e.message, needsCardLogin = true)
        } catch (e: WaterCodeException.NotConfigured) {
            _state.value = _state.value.copy(loading = false, configured = false, error = e.message)
        } catch (e: Exception) {
            lastErrorAtMs = System.currentTimeMillis()
            val msg = when (e) {
                is WaterCodeException -> e.message ?: AppStrings.get(R.string.water_acquire_failed)
                else -> e.message ?: e.javaClass.simpleName
            }
            _state.value = _state.value.copy(loading = false, error = msg)
            AppLogger.e("WaterCode", "查询失败: $msg", e)
        }
    }

    /**
     * 用户主动点击「获取用水码」：调用 createRanCode（会消耗 1 次当日获取次数）。
     * 只有本方法会触发起，任何自动循环都不会调用。
     */
    fun acquire() {
        val app = appContext ?: return
        val c = client ?: return
        if (_state.value.acquiring || _state.value.loading) return
        if (_state.value.remainTimes == 0) {
            _state.value = _state.value.copy(
                acquireError = AppStrings.get(R.string.water_quota_exhausted),
            )
            return
        }
        val cfg = ApiConfigStore.resolve(app, ApiFeature.WATER).water
        if (!cfg.isConfigured()) {
            _state.value = _state.value.copy(
                configured = false,
                acquireError = AppStrings.get(R.string.water_api_not_configured),
            )
            return
        }
        scope.launch {
            _state.value = _state.value.copy(acquiring = true, acquireError = null, error = null)
            try {
                val result = c.createRanCode()
                val now = System.currentTimeMillis()
                store?.save(
                    code = result.code,
                    expireAtMillis = result.expireAtMillis,
                    fetchedAtMillis = now,
                    validMinutes = result.validMinutes,
                    remainTimes = result.remainTimes,
                    usableTimes = result.usableTimes,
                )
                lastErrorAtMs = 0L
                lastRequestAtMs = now
                _state.value = WaterCodeState(
                    code = result.code,
                    expireAtMillis = result.expireAtMillis,
                    fetchedAtMillis = now,
                    error = null,
                    loading = false,
                    configured = true,
                    validMinutes = result.validMinutes,
                    intervalSeconds = result.intervalSeconds,
                    remainTimes = result.remainTimes,
                    usableTimes = result.usableTimes,
                    needAcquire = result.code.isNullOrBlank(),
                    acquiring = false,
                    acquireError = if (result.code.isNullOrBlank()) {
                        AppStrings.get(R.string.water_acquire_no_code)
                    } else {
                        null
                    },
                    needsCardLogin = false,
                )
                AppLogger.i("WaterCode", "获取用水码结果: ${if (result.code.isNullOrBlank()) "无码" else "成功(${result.code.length}位)"} remainTimes=${result.remainTimes} usableTimes=${result.usableTimes} validMinutes=${result.validMinutes}")
            } catch (e: WaterCodeException.SessionExpired) {
                _state.value = _state.value.copy(
                    acquiring = false,
                    acquireError = AppStrings.get(R.string.water_session_expired_detail, e.message.orEmpty()),
                    needsCardLogin = true,
                )
            } catch (e: WaterCodeException.NotLoggedIn) {
                _state.value = _state.value.copy(
                    acquiring = false,
                    acquireError = e.message ?: AppStrings.get(R.string.water_sign_in_card_first),
                    needsCardLogin = true,
                )
            } catch (e: Exception) {
                val msg = when (e) {
                    is WaterCodeException -> e.message ?: AppStrings.get(R.string.water_acquire_failed)
                    else -> e.message ?: e.javaClass.simpleName
                }
                _state.value = _state.value.copy(acquiring = false, acquireError = msg)
            }
        }
    }
}
