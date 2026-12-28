package io.github.xinya28.Nh.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference as SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val NOTIF_EXTRA_PREFS = "settings_extras_prefs"
private const val NOTIF_KEY_LOW_BATTERY_ENABLED = "low_battery_alert_enabled"
private const val NOTIF_KEY_LOW_BATTERY_THRESHOLD = "low_battery_threshold"
private const val NOTIF_KEY_SCHEDULE_ENABLED = "schedule_reminder_enabled"
private const val NOTIF_KEY_SCHEDULE_MINUTES = "schedule_reminder_minutes"
private val NOTIF_THRESHOLD_OPTIONS = listOf(10, 15, 20, 30)
private val NOTIF_SCHEDULE_MINUTE_OPTIONS = listOf(5, 10, 15, 30)

private fun hasNotificationPermissionLocal(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

@Composable
private fun NotificationGroupLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
    )
}

/** 通知二级页：通知权限、全局通知开关，以及宿舍电表 / 课程表组件通知。 */
@Composable
fun NotificationSettingsScreen(
    state: AppState,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val extras = remember {
        context.applicationContext.getSharedPreferences(NOTIF_EXTRA_PREFS, Context.MODE_PRIVATE)
    }

    var notifGranted by remember { mutableStateOf(hasNotificationPermissionLocal(context)) }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted
        if (granted) state.updateNotificationsEnabled(true)
    }

    var lowBatteryEnabled by remember {
        mutableStateOf(extras.getBoolean(NOTIF_KEY_LOW_BATTERY_ENABLED, true))
    }
    var threshold by remember {
        mutableStateOf(extras.getInt(NOTIF_KEY_LOW_BATTERY_THRESHOLD, 20))
    }
    var scheduleEnabled by remember {
        mutableStateOf(extras.getBoolean(NOTIF_KEY_SCHEDULE_ENABLED, true))
    }
    var scheduleMinutes by remember {
        mutableStateOf(extras.getInt(NOTIF_KEY_SCHEDULE_MINUTES, 15))
    }

    fun openSystemNotificationSettings() {
        notifGranted = hasNotificationPermissionLocal(context)
        val ok = runCatching {
            val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        }.isSuccess
        if (!ok) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = stringResource(R.string.stg_notifications),
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { scrollState.value > 0 },
                    navigationIcon = {
                        BarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = stringResource(R.string.stg_back),
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(scrollState, overscrollEffect = null)
                .padding(top = padding.calculateTopPadding())
                .padding(top = 4.dp, bottom = bottomInset + 28.dp),
        ) {
            // ---------- 通知 ----------
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_notifications)) {
                    ArrowPreference(
                        title = stringResource(R.string.stg_notification_permission),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Notifications,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (notifGranted) {
                            stringResource(R.string.stg_granted)
                        } else {
                            stringResource(R.string.stg_not_granted)
                        },
                        onClick = {
                            if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openSystemNotificationSettings()
                            }
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.stg_global_notification),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Notifications,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (notifGranted) {
                            stringResource(R.string.stg_notif_granted_summary)
                        } else {
                            stringResource(R.string.stg_notif_denied_summary)
                        },
                        checked = notifGranted && state.notificationsEnabled,
                        onCheckedChange = { want ->
                            if (want) {
                                if (notifGranted) {
                                    state.updateNotificationsEnabled(true)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notifGranted = true
                                    state.updateNotificationsEnabled(true)
                                }
                            } else {
                                state.updateNotificationsEnabled(false)
                            }
                        },
                    )
                }
            }

            // ---------- 组件通知 ----------
            AnimatedItem(index = 1) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_component_notifications)) {
                    NotificationGroupLabel(stringResource(R.string.stg_electricity_meter))
                    SwitchPreference(
                        title = stringResource(R.string.stg_switch_label),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_low_battery_summary),
                        checked = lowBatteryEnabled,
                        onCheckedChange = {
                            lowBatteryEnabled = it
                            extras.edit().putBoolean(NOTIF_KEY_LOW_BATTERY_ENABLED, it).apply()
                        },
                    )
                    MilletDropdownPreference(
                        title = stringResource(R.string.stg_low_battery_threshold),
                        summary = stringResource(R.string.stg_threshold_current, threshold),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        items = NOTIF_THRESHOLD_OPTIONS.map { context.getString(R.string.stg_threshold_item, it) },
                        selectedIndex = NOTIF_THRESHOLD_OPTIONS.indexOf(threshold).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            val next = NOTIF_THRESHOLD_OPTIONS.getOrElse(idx) { threshold }
                            threshold = next
                            extras.edit().putInt(NOTIF_KEY_LOW_BATTERY_THRESHOLD, next).apply()
                        },
                    )

                    NotificationGroupLabel(stringResource(R.string.stg_schedule))
                    SwitchPreference(
                        title = stringResource(R.string.stg_switch_label),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Schedule,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_schedule_reminder_summary),
                        checked = scheduleEnabled,
                        onCheckedChange = {
                            scheduleEnabled = it
                            extras.edit().putBoolean(NOTIF_KEY_SCHEDULE_ENABLED, it).apply()
                        },
                    )
                    MilletDropdownPreference(
                        title = stringResource(R.string.stg_schedule_reminder_setting),
                        summary = stringResource(R.string.stg_schedule_reminder_current, scheduleMinutes),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Schedule,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        items = NOTIF_SCHEDULE_MINUTE_OPTIONS.map {
                            context.getString(R.string.stg_schedule_reminder_item, it)
                        },
                        selectedIndex = NOTIF_SCHEDULE_MINUTE_OPTIONS.indexOf(scheduleMinutes).coerceAtLeast(0),
                        onSelectedIndexChange = { idx ->
                            val next = NOTIF_SCHEDULE_MINUTE_OPTIONS.getOrElse(idx) { scheduleMinutes }
                            scheduleMinutes = next
                            extras.edit().putInt(NOTIF_KEY_SCHEDULE_MINUTES, next).apply()
                        },
                    )
                }
            }
        }
    }
}
