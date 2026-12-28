package io.github.xinya28.Nh.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.ui.component.FoldablePreferenceSection
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AppLanguage
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.ShortcutPermission
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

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
 * 设置顶页：照 XMillet SettingsScreenMiuix 的 LazyColumn + SmallTitle + Card +
 * FoldablePreferenceSection + Miuix Preference 结构，只展示二级入口，
 * 并把「深色模式下拉 + 主题设置入口」直接内联到首页。
 */
@Composable
fun SettingsScreen(
    state: AppState,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenOther: () -> Unit,
    onOpenAbout: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onReplayOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val cardStore = remember { CardStore(context) }
    val displayStudentId = remember(state.studentId) {
        state.studentId.ifBlank { cardStore.studentId() }
    }
    val notifEnabled = remember(state.notificationsEnabled) {
        state.notificationsEnabled && settingsHasNotificationPermission(context)
    }
    val pendingPermissions = remember { settingsPendingPermissionCount(context) }

    val themeState = state.themeState
    val darkModeLabels = listOf(
        stringResource(R.string.stg_follow_system),
        stringResource(R.string.stg_dark_mode_light),
        stringResource(R.string.stg_dark_mode_dark),
    )
    val barStyleLabels = listOf(
        stringResource(R.string.stg_bar_style_off),
        stringResource(R.string.stg_bar_style_miuix),
        stringResource(R.string.stg_bar_style_ios),
    )
    val darkModeLabel = darkModeLabels.getOrElse(themeState.darkMode) { darkModeLabels[0] }
    val barStyleLabel = barStyleLabels.getOrElse(themeState.floatingBottomBarStyle) { barStyleLabels[1] }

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
                            summary = when {
                                displayStudentId.isBlank() -> stringResource(R.string.stg_account_unbound)
                                state.nickname.isBlank() -> displayStudentId
                                else -> stringResource(R.string.stg_account_id_nickname, displayStudentId, state.nickname)
                            },
                            onClick = onOpenAccount,
                        )
                    }

                    SmallTitle(text = stringResource(R.string.stg_personalization))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                            title = stringResource(R.string.stg_appearance_title),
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
                    }

                    SmallTitle(text = stringResource(R.string.stg_general))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        FoldablePreferenceSection(
                            title = stringResource(R.string.stg_general),
                            summary = stringResource(R.string.stg_general_summary),
                            icon = AppSymbol.Settings,
                            initiallyExpanded = true,
                        ) {
                            ArrowPreference(
                                title = stringResource(R.string.stg_notifications),
                                startAction = { SettingsEntryIcon(AppSymbol.Notifications) },
                                summary = if (notifEnabled) stringResource(R.string.stg_state_on) else stringResource(R.string.stg_state_off),
                                onClick = onOpenNotifications,
                            )
                            ArrowPreference(
                                title = stringResource(R.string.stg_privacy_permissions),
                                startAction = { SettingsEntryIcon(AppSymbol.Privacy) },
                                summary = stringResource(R.string.stg_privacy_summary, pendingPermissions),
                                onClick = onOpenPrivacy,
                            )
                        }
                    }

                    SmallTitle(text = stringResource(R.string.stg_others))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.stg_others),
                            startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                            summary = stringResource(R.string.stg_others_summary),
                            onClick = onOpenOther,
                        )
                    }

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
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                                24.dp
                        )
                    )
                }
            }
        }
    }
}
