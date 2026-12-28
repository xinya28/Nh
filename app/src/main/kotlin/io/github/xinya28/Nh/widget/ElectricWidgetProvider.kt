package io.github.xinya28.Nh.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver.PendingResult
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import io.github.xinya28.Nh.MainActivity
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.electric.DormRoom
import io.github.xinya28.Nh.electric.ElectricRepository
import io.github.xinya28.Nh.electric.ElectricStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 电费桌面小组件，布局/视觉/显示逻辑照抄 njnu electricwidget 原版：
 * 白底 22dp 圆角卡片 + 22sp 粗体数字 + 「剩余（度）」+ 更新时间/点此设置。
 * - 系统更新（updatePeriodMillis=86400000）与 onUpdate 只渲染 ElectricStore 缓存，不请求网络
 * - 点击整卡打开 App 电费页（原版点击打开 MainActivity）
 * - 仅响应系统 APPWIDGET_UPDATE 广播，不接受外部应用发来的刷新广播
 */
class ElectricWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateViews(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_SYSTEM_UPDATE -> updateAll(context.applicationContext)
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        private const val ACTION_SYSTEM_UPDATE = "android.appwidget.action.APPWIDGET_UPDATE"

        fun updateAll(context: Context) {
            val app = context.applicationContext
            val mgr = AppWidgetManager.getInstance(app) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(app, ElectricWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateViews(app, mgr, ids)
        }

        fun updateViews(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val store = ElectricStore(context)
            val views = buildViews(context, store.selectedRoom())
            appWidgetIds.forEach { id ->
                try {
                    appWidgetManager.updateAppWidget(id, views)
                } catch (_: Exception) {
                }
            }
        }

        private fun buildViews(context: Context, room: DormRoom?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_electric)
            val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

            val hasRoom = room != null
            val kwh = room?.kwh
            val value = if (hasRoom && kwh != null) ElectricStore.formatKwh(kwh) else "--"
            views.setTextViewText(R.id.tv_value, value)
            views.setTextViewText(R.id.tv_label, context.getString(R.string.widget_electric_label))

            val updated = room?.updatedAt ?: 0L
            val error = room?.lastError
            val timeText = when {
                !hasRoom -> context.getString(R.string.widget_electric_tap_to_set)
                !error.isNullOrEmpty() -> context.getString(R.string.widget_electric_update_failed)
                updated > 0L -> context.getString(R.string.widget_electric_updated_at, ElectricStore.formatTime(updated))
                else -> context.getString(R.string.widget_electric_no_data)
            }
            views.setTextViewText(R.id.tv_time, timeText)

            views.setImageViewResource(R.id.widget_bg, if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light)
            views.setTextColor(R.id.tv_value, if (dark) 0xFFFFFFFF.toInt() else 0xFF191919.toInt())
            views.setTextColor(R.id.tv_label, if (dark) 0xFFA3A8B0.toInt() else 0xFF8A8F99.toInt())
            views.setTextColor(R.id.tv_time, if (dark) 0xFF8A8F99.toInt() else 0xFFA0A4AB.toInt())

            // 整卡点击：打开 App 电费页（原版点击打开 MainActivity 设置页）
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "electric")
            }
            val openPi = PendingIntent.getActivity(
                context,
                if (hasRoom) 1 else 2,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            return views
        }
    }
}
