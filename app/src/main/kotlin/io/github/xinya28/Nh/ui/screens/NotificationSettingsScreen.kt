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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference as SwitchPreference
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val NOTIF_EXTRA_PREFS = "settings_extras_prefs"
private const val NOTIF_KEY_LOW_BATTERY_ENABLED = "low_battery_alert_enabled"
private const val NOTIF_KEY_LOW_BATTERY_THRESHOLD = "low_battery_threshold"
private val NOTIF_THRESHOLD_OPTIONS = listOf(10, 15, 20, 30)

private fun hasNotificationPermissionLocal(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

/** 通知二级页：通知提醒开关、系统通知设置、电量低提醒与阈值。 */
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
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_notifications_reminders)) {
                    SwitchPreference(
                        title = stringResource(R.string.stg_notification_reminder),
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
                    ArrowPreference(
                        title = stringResource(R.string.stg_system_notification_settings),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Notifications,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_system_notification_summary),
                        onClick = {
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
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.stg_low_battery_alert),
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
                }
            }
        }
    }
}
