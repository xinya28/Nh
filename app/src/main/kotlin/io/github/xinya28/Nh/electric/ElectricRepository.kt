package io.github.xinya28.Nh.electric

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.net.ElectricApi
import io.github.xinya28.Nh.net.ElectricApiException
import io.github.xinya28.Nh.widget.ElectricWidgetProvider
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 电费刷新调度：逐宿舍查询，失败保留旧值，并在刷新后更新桌面小组件。
 * 刷新策略：
 * - [refreshNow]：立即请求接口（页面手动刷新 / 下拉刷新 / 小组件主动刷新），带 30 秒节流。
 * - [refreshIfStale]：仅在从未刷新或缓存超过阈值（默认 6 小时）时才请求，用于页面首次进入。
 * - [refreshAll]：兼容旧调用，等同 [refreshNow]。
 */
object ElectricRepository {

    /** 主动刷新最小间隔，避免频繁调用接口被服务端拦截。 */
    const val MIN_REFRESH_INTERVAL_MS = 30_000L

    /** 默认缓存有效期：6 小时。 */
    const val DEFAULT_MAX_AGE_HOURS = 6

    /** 立即刷新全部已保存宿舍（受最小间隔节流）；返回本次成功数，被节流时返回 -1。 */
    suspend fun refreshNow(context: Context): Int {
        val app = context.applicationContext
        val store = ElectricStore(app)
        val now = System.currentTimeMillis()
        val last = store.lastRefreshAt()
        if (last != null && now - last in 0 until MIN_REFRESH_INTERVAL_MS) {
            ElectricWidgetProvider.updateAll(app)
            return -1
        }
        return doRefresh(app, store)
    }

    /** 仅在缓存过期（默认 6 小时）或从未刷新时请求接口；返回成功数，无请求时返回 0。 */
    suspend fun refreshIfStale(context: Context, maxAgeHours: Int = DEFAULT_MAX_AGE_HOURS): Int {
        val app = context.applicationContext
        val store = ElectricStore(app)
        val last = store.lastRefreshAt()
        val now = System.currentTimeMillis()
        val fresh = last != null && now - last in 0 until maxAgeHours * 3_600_000L
        if (fresh) {
            ElectricWidgetProvider.updateAll(app)
            return 0
        }
        val lastAny = last
        if (lastAny != null && now - lastAny in 0 until MIN_REFRESH_INTERVAL_MS) {
            ElectricWidgetProvider.updateAll(app)
            return 0
        }
        return doRefresh(app, store)
    }

    /** 兼容旧调用：立即刷新全部已保存宿舍。 */
    suspend fun refreshAll(context: Context): Int = refreshNow(context)

    private suspend fun doRefresh(app: Context, store: ElectricStore): Int {
        val rooms = store.rooms()
        if (rooms.isEmpty()) return 0
        var okCount = 0
        coroutineScope {
            rooms.forEach { room ->
                launch {
                    val ok = refreshOne(app, store, room, updateWidget = false)
                    if (ok) synchronized(ElectricRepository) { okCount++ }
                }
            }
        }
        store.markRefreshed(System.currentTimeMillis())
        ElectricWidgetProvider.updateAll(app)
        return okCount
    }

    /** 刷新单个宿舍，返回是否成功。 */
    suspend fun refreshOne(
        context: Context,
        store: ElectricStore,
        room: DormRoom,
        updateWidget: Boolean = true,
    ): Boolean {
        val ok = try {
            val kwh = ElectricApi.getBalance(context, room.itemNum, room.nodeId)
            store.updateBalance(room.nodeId, kwh, System.currentTimeMillis())
            true
        } catch (e: ElectricApiException) {
            store.updateError(room.nodeId, e.message ?: context.getString(R.string.elec_query_failed))
            false
        } catch (e: Exception) {
            store.updateError(room.nodeId, e.message ?: e.javaClass.simpleName)
            false
        }
        if (updateWidget) {
            try { ElectricWidgetProvider.updateAll(context.applicationContext) } catch (_: Exception) {}
        }
        return ok
    }
}
