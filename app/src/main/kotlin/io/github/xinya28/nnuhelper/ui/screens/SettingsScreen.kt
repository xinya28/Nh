package io.github.xinya28.nnuhelper.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.feature.card.CardStore
import io.github.xinya28.nnuhelper.ui.components.AnimatedItem
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsCard
import io.github.xinya28.nnuhelper.ui.components.StyleArrowPreference as ArrowPreference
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
        context.checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED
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
 * 设置顶页：只展示六个二级入口（账号信息 / 个性化 / 通知 / 隐私与权限 / 其他 / 关于），
 * 具体功能全部收进二级页，保持页面干净。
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
                    title = "设置",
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
                MiuixSettingsCard {
                    ArrowPreference(
                        title = "账号信息",
                        startAction = { SettingsEntryIcon(AppSymbol.Wallet) },
                        summary = when {
                            displayStudentId.isBlank() -> "未绑定学号 · 统一认证登录后自动获取"
                            state.nickname.isBlank() -> displayStudentId
                            else -> "${displayStudentId}（${state.nickname}）"
                        },
                        onClick = onOpenAccount,
                    )
                    ArrowPreference(
                        title = "个性化",
                        startAction = { SettingsEntryIcon(AppSymbol.Theme) },
                        summary = "当前：${state.uiStyle.label} · ${state.appearance.label}",
                        onClick = onOpenAppearance,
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
                    ArrowPreference(
                        title = "其他",
                        startAction = { SettingsEntryIcon(AppSymbol.Settings) },
                        summary = "接口设置 · 小组件 · 存储 · 引导",
                        onClick = onOpenOther,
                    )
                    ArrowPreference(
                        title = "调试",
                        startAction = { SettingsEntryIcon(AppSymbol.Debug) },
                        summary = "日志等级 · 导出日志 · 系统信息",
                        onClick = onOpenDebug,
                    )
                    ArrowPreference(
                        title = "关于",
                        startAction = { SettingsEntryIcon(AppSymbol.Info) },
                        summary = "版本信息 · 开源许可 · 开源地址",
                        onClick = onOpenAbout,
                    )
                }
            }
        }
    }
}
