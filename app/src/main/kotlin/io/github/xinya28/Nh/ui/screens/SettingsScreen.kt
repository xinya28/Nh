package io.github.xinya28.Nh.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.ui.component.FoldablePreferenceSection
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.util.AppLanguage
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.ShortcutPermission
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState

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

private fun settingsHasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

private fun settingsPendingPermissionCount(context: Context): Int {
    val pm = context.packageManager
    val info = runCatching {
        pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
    }.getOrNull() ?: return 0
    return info.requestedPermissions?.count { perm ->
        when (perm) {
            // MIUI / HyperOS 的「桌面快捷方式」以 AppOps 10017 为准，而非安装授权位。
            ShortcutPermission.PERMISSION_INSTALL_SHORTCUT -> !ShortcutPermission.isGranted(context)
            else -> context.checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED
        }
    } ?: 0
}

@Composable
private fun SettingsEntryIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.padding(end = 8.dp).size(24.dp),
        tint = MiuixTheme.colorScheme.onBackground,
    )
}

/**
 * 设置顶页（底栏主 Tab 根页面）：账号 / 通用 / 其他 三个分组，
 * 保留 LazyColumn + SmallTitle + Card + FoldablePreferenceSection + Miuix Preference 结构。
 */
@Composable
fun SettingsScreen(
    state: AppState,
    onOpenAccount: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenDebug: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayOnboarding: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val cardStore = remember { CardStore(context) }
    val displayStudentId = remember(state.studentId) {
        state.studentId.ifBlank { cardStore.studentId() }
    }
    val notifEnabled = state.notificationsEnabled && settingsHasNotificationPermission(context)
    val pendingPermissions = remember { settingsPendingPermissionCount(context) }

    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    var cacheFeedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        cacheBytes = withContext(Dispatchers.IO) {
            dirSizeLocal(context.cacheDir) + dirSizeLocal(context.externalCacheDir)
        }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val pageListState = rememberLazyListState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = stringResource(R.string.stg_settings_title),
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { pageListState.canScrollBackward },
                )
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                state = pageListState,
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    // 切换「跟随系统」且解析后的语言与当前一致时系统不会重建 Activity，
                    // 用本地 revision 触发一次重组，让摘要立即更新为最新选择。
                    var languageRevision by remember { mutableIntStateOf(0) }
                    val languageIndex = remember(languageRevision) { AppLanguage.currentIndex(context) }
                    val followSystemLabel = stringResource(R.string.stg_follow_system)

                    // ---------- 账号 ----------
                    SmallTitle(text = stringResource(R.string.stg_account), modifier = Modifier.padding(top = 6.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.stg_account_info),
                            startAction = { SettingsEntryIcon(AppSymbol.Wallet) },
                            summary = if (displayStudentId.isNotBlank()) {
                                stringResource(R.string.stg_account_logged_in_summary, displayStudentId)
                            } else {
                                stringResource(R.string.stg_account_not_logged_in_summary)
                            },
                            onClick = onOpenAccount,
                        )
                    }

                    // ---------- 通用 ----------
                    SmallTitle(text = stringResource(R.string.stg_general))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                            title = stringResource(R.string.stg_personalization),
                            summary = stringResource(R.string.stg_appearance_summary),
                            onClick = onOpenAppearance,
                        )
                        MilletDropdownPreference(
                            startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                            title = stringResource(R.string.stg_language_title),
                            summary = stringResource(
                                R.string.stg_language_current,
                                if (languageIndex == 0) followSystemLabel
                                else AppLanguage.nativeNames.getOrElse(languageIndex) { "" },
                            ),
                            items = AppLanguage.nativeNames.mapIndexed { idx, name -> if (idx == 0) followSystemLabel else name },
                            selectedIndex = languageIndex.coerceIn(0, 2),
                            onSelectedIndexChange = { idx ->
                                AppLanguage.apply(context, idx)
                                languageRevision++
                            },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.stg_notifications),
                            startAction = { SettingsEntryIcon(AppSymbol.Notifications) },
                            summary = if (notifEnabled) stringResource(R.string.stg_state_on) else stringResource(R.string.stg_state_off),
                            onClick = onOpenNotifications,
                        )
                    }

                    // ---------- 其他 ----------
                    SmallTitle(text = stringResource(R.string.stg_others))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.stg_privacy_permissions),
                            startAction = { SettingsEntryIcon(AppSymbol.Privacy) },
                            summary = stringResource(R.string.stg_privacy_summary, pendingPermissions),
                            onClick = onOpenPrivacy,
                        )
                        ArrowPreference(
                            title = stringResource(R.string.stg_clear_cache),
                            startAction = { SettingsEntryIcon(AppSymbol.Refresh) },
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
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp, top = 2.dp),
                            )
                        }
                        FoldablePreferenceSection(
                            title = stringResource(R.string.stg_developer_options),
                            summary = stringResource(R.string.stg_developer_options_summary),
                            icon = AppSymbol.Settings,
                            initiallyExpanded = false,
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.stg_api_settings),
                                startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                                summary = stringResource(R.string.stg_api_settings_summary),
                                onClick = onOpenApi,
                            )
                            ArrowPreference(
                                title = if (BuildConfig.DEBUG) stringResource(R.string.stg_debug) else stringResource(R.string.stg_diagnostic_logs),
                                startAction = { SettingsEntryIcon(AppSymbol.Debug) },
                                summary = if (BuildConfig.DEBUG) stringResource(R.string.stg_debug_summary) else stringResource(R.string.stg_diagnostic_logs_summary),
                                onClick = onOpenDebug,
                            )
                            ArrowPreference(
                                title = stringResource(R.string.stg_campus_vpn),
                                startAction = { SettingsEntryIcon(AppSymbol.Privacy) },
                                summary = stringResource(R.string.stg_campus_vpn_summary),
                                onClick = onOpenVpn,
                            )
                            ArrowPreference(
                                title = stringResource(R.string.stg_replay_onboarding),
                                startAction = { SettingsEntryIcon(AppSymbol.Refresh) },
                                summary = stringResource(R.string.stg_replay_onboarding_summary),
                                onClick = onReplayOnboarding,
                            )
                        }
                    }

                    // ---------- 关于 ----------
                    SmallTitle(text = stringResource(R.string.stg_about))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.stg_about),
                            startAction = { SettingsEntryIcon(AppSymbol.Info) },
                            summary = stringResource(R.string.stg_about_summary),
                            onClick = onOpenAbout,
                        )
                    }

                    Spacer(
                        Modifier.height(
                            if (bottomContentPadding > 0.dp) {
                                bottomContentPadding + 24.dp
                            } else {
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                    WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                                    24.dp
                            }
                        )
                    )
                }
            }
        }
    }
}
