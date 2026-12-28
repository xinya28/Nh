package io.github.xinya28.Nh.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AnimatedExpand
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.widget.ElectricWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private fun formatBytesLocal(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

private fun dirSizeLocal(dir: java.io.File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun clearDirLocal(dir: java.io.File?) {
    if (dir == null || !dir.exists()) return
    runCatching {
        dir.listFiles()?.forEach { it.deleteRecursively() }
    }
}

private fun requestPinElectricWidgetLocal(context: Context): String = try {
    val mgr = AppWidgetManager.getInstance(context)
    if (!mgr.isRequestPinAppWidgetSupported) {
        AppStrings.get(R.string.stg_widget_unsupported)
    } else {
        val provider = ComponentName(context, ElectricWidgetProvider::class.java)
        val ok = mgr.requestPinAppWidget(provider, null, null)
        if (ok) AppStrings.get(R.string.stg_widget_requested)
        else AppStrings.get(R.string.stg_widget_manual)
    }
} catch (e: Exception) {
    AppStrings.get(R.string.stg_widget_manual)
}

/** 其他设置二级页：接口、校园 VPN、电费小组件、存储与启动引导。 */
@Composable
fun OtherSettingsScreen(
    onBack: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenVpn: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenDebug: () -> Unit = {},
) {
    val context = LocalContext.current
    var widgetHint by remember { mutableStateOf<String?>(null) }
    var showWidgetHelp by remember { mutableStateOf(false) }
    var cacheFeedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) {
        cacheBytes = withContext(Dispatchers.IO) {
            dirSizeLocal(context.cacheDir) + dirSizeLocal(context.externalCacheDir)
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
                    title = stringResource(R.string.stg_others),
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
            // ---------- 接口与网络 ----------
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_api_network)) {
                    ArrowPreference(
                        title = stringResource(R.string.stg_api_settings),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Settings,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_api_settings_summary),
                        onClick = onOpenApi,
                    )
                    ArrowPreference(
                        title = stringResource(R.string.stg_campus_vpn),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Privacy,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_campus_vpn_summary),
                        onClick = onOpenVpn,
                    )
                }
            }

            // ---------- 小组件 ----------
            AnimatedItem(index = 1) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_widgets_section)) {
                    ArrowPreference(
                        title = stringResource(R.string.stg_widget_add),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_widget_add_summary),
                        onClick = { widgetHint = requestPinElectricWidgetLocal(context) },
                    )
                    AnimatedNotice(visible = widgetHint != null) {
                        Text(
                            text = widgetHint.orEmpty(),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp, top = 2.dp),
                        )
                    }
                    ArrowPreference(
                        title = stringResource(R.string.stg_widget_help),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Info,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (showWidgetHelp) stringResource(R.string.stg_widget_help_collapse) else stringResource(R.string.stg_widget_help_expand),
                        onClick = { showWidgetHelp = !showWidgetHelp },
                    )
                    AnimatedExpand(visible = showWidgetHelp) {
                        Text(
                            text = stringResource(R.string.stg_widget_help_body),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 4.dp),
                        )
                    }
                }
            }

            // ---------- 存储 ----------
            AnimatedItem(index = 2) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_storage)) {
                    ArrowPreference(
                        title = stringResource(R.string.stg_clear_cache),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Refresh,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(
                            R.string.stg_cache_current,
                            cacheBytes?.let { formatBytesLocal(it) } ?: stringResource(R.string.stg_calculating),
                        ),
                        onClick = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    val before = dirSizeLocal(context.cacheDir) + dirSizeLocal(context.externalCacheDir)
                                    clearDirLocal(context.cacheDir)
                                    clearDirLocal(context.externalCacheDir)
                                    val after = dirSizeLocal(context.cacheDir) + dirSizeLocal(context.externalCacheDir)
                                    before to after
                                }
                                val (before, after) = result
                                cacheBytes = after
                                cacheFeedback = context.getString(
                                    R.string.stg_cache_cleared,
                                    formatBytesLocal(before - after),
                                    formatBytesLocal(after),
                                )
                            }
                        },
                    )
                    AnimatedNotice(visible = cacheFeedback != null) {
                        Text(
                            text = cacheFeedback.orEmpty(),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp),
                        )
                    }
                }
            }

            // ---------- 诊断 ----------
            AnimatedItem(index = 3) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_diagnostics)) {
                    ArrowPreference(
                        title = if (io.github.xinya28.Nh.BuildConfig.DEBUG) stringResource(R.string.stg_debug) else stringResource(R.string.stg_diagnostic_logs),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Debug,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (io.github.xinya28.Nh.BuildConfig.DEBUG) stringResource(R.string.stg_debug_summary) else stringResource(R.string.stg_diagnostic_logs_summary),
                        onClick = onOpenDebug,
                    )
                }
            }

            // ---------- 启动引导 ----------
            AnimatedItem(index = 4) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_onboarding)) {
                    ArrowPreference(
                        title = stringResource(R.string.stg_replay_onboarding),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Refresh,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = stringResource(R.string.stg_replay_onboarding_summary),
                        onClick = onReplayOnboarding,
                    )
                }
            }
        }
    }
}
