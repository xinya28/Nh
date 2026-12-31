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
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.feature.update.UpdateController
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AppLanguage
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.ActiveBackdropHost
import io.github.xinya28.Nh.ui.util.LocalBackdropActive
import io.github.xinya28.Nh.ui.util.LocalRootBackdrop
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

/**
 * 「生物识别」设置入口总开关：该功能暂时隐藏（todo 第 7 项）。
 * 置回 true 即恢复通用分组里的生物验证入口（路由 HomeRoute.Biometric 与控制代码均保留）。
 */
private const val SHOW_BIOMETRIC_SETTINGS = false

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
 * 保留 LazyColumn + SmallTitle + Card + Miuix Preference 结构。
 */
@Composable
fun SettingsScreen(
    state: AppState,
    onOpenAccount: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdate: () -> Unit = {},
    onOpenBiometric: () -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    remember(context) {
        UpdateController.ensureInit(context)
        true
    }
    val updateState = UpdateController.state
    val cardStore = remember { CardStore(context) }
    val displayStudentId = remember(state.studentId) {
        state.studentId.ifBlank { cardStore.studentId() }
    }
    val notifEnabled = state.notificationsEnabled && settingsHasNotificationPermission(context)
    val pendingPermissions = remember { settingsPendingPermissionCount(context) }
    val biometricEnabled by remember {
        mutableStateOf(
            SHOW_BIOMETRIC_SETTINGS &&
                context.getSharedPreferences("campus_helper_prefs", Context.MODE_PRIVATE)
                    .getBoolean("biometric_enabled", false),
        )
    }

    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        cacheBytes = withContext(Dispatchers.IO) {
            dirSizeLocal(context.cacheDir) + dirSizeLocal(context.externalCacheDir)
        }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val pageListState = rememberLazyListState()
    val enableBlur = LocalEnableBlur.current
    val rootBackdrop = LocalRootBackdrop.current
    val backdropActiveState = LocalBackdropActive.current
    val localBackdrop = rememberBlurBackdrop(enableBlur && rootBackdrop == null)
    val backdrop = rootBackdrop ?: localBackdrop
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    // 主 Tab 上下文复用根 backdrop：仅当前活跃页在内容区域（顶栏之外）挂载录制，
    // 独立页上下文仍用本地 backdrop 始终录制，避免顶栏自采样与双层重复录制。
    val recordBackdrop = rootBackdrop ?: localBackdrop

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
        ActiveBackdropHost(
            backdrop = recordBackdrop,
            activeState = if (rootBackdrop != null) backdropActiveState else null,
        ) {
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
                            startAction = { SettingsEntryIcon(AppSymbol.Brush) },
                            title = stringResource(R.string.stg_personalization),
                            summary = stringResource(R.string.stg_appearance_summary),
                            onClick = onOpenAppearance,
                        )
                        MilletDropdownPreference(
                            startAction = { SettingsEntryIcon(AppSymbol.Language) },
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

                    // ---------- 数据与隐私 ----------
                    SmallTitle(text = stringResource(R.string.stg_data_privacy))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        // 「生物识别」入口暂时隐藏，不组合该条 Preference（不显示入口与摘要）；恢复时置回 SHOW_BIOMETRIC_SETTINGS = true。
                        if (SHOW_BIOMETRIC_SETTINGS) {
                            ArrowPreference(
                                title = stringResource(R.string.stg_biometric_title),
                                startAction = { SettingsEntryIcon(AppSymbol.Biometric) },
                                summary = if (biometricEnabled) stringResource(R.string.stg_biometric_summary_on)
                                else stringResource(R.string.stg_biometric_summary_off),
                                onClick = onOpenBiometric,
                            )
                        }
                        ArrowPreference(
                            title = stringResource(R.string.stg_privacy_permissions),
                            startAction = { SettingsEntryIcon(AppSymbol.Privacy) },
                            summary = stringResource(R.string.stg_privacy_summary, pendingPermissions),
                            onClick = onOpenPrivacy,
                        )
                        ArrowPreference(
                            title = stringResource(R.string.stg_clear_cache),
                            startAction = { SettingsEntryIcon(AppSymbol.ClearCache) },
                            summary = stringResource(
                                R.string.stg_cache_current,
                                cacheBytes?.let { formatBytesLocal(it) } ?: stringResource(R.string.stg_calculating),
                            ),
                            onClick = {
                                scope.launch {
                                    val after = withContext(Dispatchers.IO) {
                                        clearDirLocal(context.cacheDir)
                                        clearDirLocal(context.externalCacheDir)
                                        dirSizeLocal(context.cacheDir) + dirSizeLocal(context.externalCacheDir)
                                    }
                                    cacheBytes = after
                                }
                            },
                        )
                    }

                    // ---------- 高级 ----------
                    SmallTitle(text = stringResource(R.string.stg_others))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.stg_developer_options),
                            startAction = { SettingsEntryIcon(AppSymbol.Developer) },
                            summary = stringResource(R.string.stg_developer_options_summary),
                            onClick = onOpenDeveloper,
                        )
                        ArrowPreference(
                            title = stringResource(R.string.upd_settings),
                            startAction = { SettingsEntryIcon(AppSymbol.Refresh) },
                            summary = updateSettingsSummary(updateState.channel, updateState.mode),
                            onClick = onOpenUpdate,
                        )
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
