package io.github.xinya28.nnuhelper.ui.screens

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
import androidx.compose.ui.unit.dp
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.ui.components.AnimatedItem
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsGroup
import io.github.xinya28.nnuhelper.ui.components.StyleArrowPreference as ArrowPreference
import io.github.xinya28.nnuhelper.ui.components.StyleSwitchPreference as SwitchPreference
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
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
    PageStyleBackdrop()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "通知",
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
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
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(top = padding.calculateTopPadding())
                .padding(top = 4.dp, bottom = 28.dp),
        ) {
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = "通知与提醒") {
                    SwitchPreference(
                        title = "通知提醒",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Notifications,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (notifGranted) {
                            "系统通知权限已授予；上课、校园卡余额与电费提醒"
                        } else {
                            "系统通知权限未授予，打开开关将请求授权"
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
                        title = "系统通知设置",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Notifications,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "在系统设置中管理通知权限与渠道",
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
                        title = "电量低提醒",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "宿舍电费低于阈值时通知",
                        checked = lowBatteryEnabled,
                        onCheckedChange = {
                            lowBatteryEnabled = it
                            extras.edit().putBoolean(NOTIF_KEY_LOW_BATTERY_ENABLED, it).apply()
                        },
                    )
                    ArrowPreference(
                        title = "电量低提醒阈值",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "当前：剩余 $threshold% 时提醒",
                        onClick = {
                            val idx = NOTIF_THRESHOLD_OPTIONS.indexOf(threshold).let { if (it < 0) 0 else it }
                            val next = NOTIF_THRESHOLD_OPTIONS[(idx + 1) % NOTIF_THRESHOLD_OPTIONS.size]
                            threshold = next
                            extras.edit().putInt(NOTIF_KEY_LOW_BATTERY_THRESHOLD, next).apply()
                        },
                    )
                }
            }
        }
    }
}
