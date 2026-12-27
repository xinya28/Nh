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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.ui.component.FoldablePreferenceSection
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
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
    onOpenDebug: () -> Unit = {},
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
    val darkModeLabels = listOf("跟随系统", "浅色", "深色")
    val barStyleLabels = listOf("关闭", "Miuix 玻璃", "iOS 液态玻璃")
    val darkModeLabel = darkModeLabels.getOrElse(themeState.darkMode) { darkModeLabels[0] }
    val barStyleLabel = barStyleLabels.getOrElse(themeState.floatingBottomBarStyle) { barStyleLabels[1] }

    val scrollBehavior = MiuixScrollBehavior()
    val pageListState = rememberLazyListState()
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
                    title = "设置",
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { pageListState.canScrollBackward },
                    navigationIcon = {
                        BarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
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
                    SmallTitle(text = "外观", modifier = Modifier.padding(top = 6.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        FoldablePreferenceSection(
                            title = "外观与主题",
                            summary = "$darkModeLabel · 底栏 $barStyleLabel",
                            icon = AppSymbol.Theme,
                            initiallyExpanded = true,
                        ) {
                            MilletDropdownPreference(
                                startAction = { SettingsEntryIcon(AppSymbol.Theme) },
                                title = "深色模式",
                                summary = "当前：$darkModeLabel",
                                items = darkModeLabels,
                                selectedIndex = themeState.darkMode.coerceIn(0, 2),
                                onSelectedIndexChange = { themeState.updateDarkMode(it) },
                            )
                            ArrowPreference(
                                startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                                title = "个性化与主题",
                                summary = "底栏样式 · 模糊 · 取色 · 返回动画",
                                onClick = onOpenAppearance,
                            )
                        }
                    }

                    SmallTitle(text = "通用")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = "账号信息",
                            startAction = { SettingsEntryIcon(AppSymbol.Wallet) },
                            summary = when {
                                displayStudentId.isBlank() -> "未绑定账号 · 统一认证登录后自动获取"
                                state.nickname.isBlank() -> displayStudentId
                                else -> "${displayStudentId}（${state.nickname}）"
                            },
                            onClick = onOpenAccount,
                        )
                        ArrowPreference(
                            title = "通知",
                            startAction = { SettingsEntryIcon(AppSymbol.Notifications) },
                            summary = if (notifEnabled) "已开启" else "未开启",
                            onClick = onOpenNotifications,
                        )
                        ArrowPreference(
                            title = "隐私与权限",
                            startAction = { SettingsEntryIcon(AppSymbol.Privacy) },
                            summary = "数据仅保存在本机 · 待授权项 $pendingPermissions 项",
                            onClick = onOpenPrivacy,
                        )
                    }

                    SmallTitle(text = "更多")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = "其他",
                            startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                            summary = "接口设置 · 小组件 · 存储 · 引导",
                            onClick = onOpenOther,
                        )
                        if (BuildConfig.DEBUG) {
                            ArrowPreference(
                                title = "调试",
                                startAction = { SettingsEntryIcon(AppSymbol.Debug) },
                                summary = "日志等级 · 导出日志 · 系统信息",
                                onClick = onOpenDebug,
                            )
                        } else {
                            ArrowPreference(
                                title = "诊断日志",
                                startAction = { SettingsEntryIcon(AppSymbol.Debug) },
                                summary = "导出日志 · 分享日志",
                                onClick = onOpenDebug,
                            )
                        }
                        ArrowPreference(
                            title = "关于",
                            startAction = { SettingsEntryIcon(AppSymbol.Info) },
                            summary = "版本信息 · 开源许可 · 开源地址",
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
