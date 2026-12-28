package io.github.xinya28.Nh.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.ShortcutPermission
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class PermissionEntry(
    val permission: String,
    val label: String,
    val granted: Boolean,
)

private const val MIUI_PERMISSION_INSTALL_WIDGET = "com.miui.home.launcher.permission.INSTALL_WIDGET"

private fun grantedPermissionsLocal(context: Context): List<PermissionEntry> {
    val pm = context.packageManager
    val info = runCatching {
        pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
    }.getOrNull() ?: return emptyList()
    val requested = info.requestedPermissions?.toList().orEmpty()
    return requested.map { perm ->
        val granted = when (perm) {
            // MIUI / HyperOS 的「桌面快捷方式」以 AppOps 10017 为准，而非安装授权位。
            ShortcutPermission.PERMISSION_INSTALL_SHORTCUT -> ShortcutPermission.isGranted(context)
            else -> context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
        }
        val label = when (perm) {
            Manifest.permission.INTERNET -> AppStrings.get(R.string.stg_perm_internet)
            Manifest.permission.ACCESS_NETWORK_STATE -> AppStrings.get(R.string.stg_perm_network_state)
            Manifest.permission.POST_NOTIFICATIONS -> AppStrings.get(R.string.stg_perm_notifications)
            ShortcutPermission.PERMISSION_INSTALL_SHORTCUT -> AppStrings.get(R.string.stg_perm_shortcut)
            MIUI_PERMISSION_INSTALL_WIDGET -> AppStrings.get(R.string.stg_perm_widget)
            else -> perm.substringAfterLast('.')
        }
        PermissionEntry(perm, label, granted)
    }
}

/** 隐私与权限二级页：展示已声明权限的授权状态与隐私说明；点击权限项主动向系统申请。 */
@Composable
fun PrivacyPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var permissions by remember { mutableStateOf(grantedPermissionsLocal(context)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    // 主动向系统申请尚未授予的运行时权限（如通知、桌面快捷方式）；已全部授予时打开系统应用设置。
    val openAppDetailsSettings: () -> Unit = { ShortcutPermission.openAppDetails(context) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissions = grantedPermissionsLocal(context)
        if (!granted) {
            val activity = context.findActivity()
            if (activity != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                // 系统不再允许弹窗（用户拒绝且不再询问）时，引导到应用详情页手动开启。
                openAppDetailsSettings()
            }
        }
    }
    val shortcutLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { result ->
        permissions = grantedPermissionsLocal(context)
        if (!result && !ShortcutPermission.isGranted(context)) {
            ShortcutPermission.openPermissionEditor(context)
        }
    }
    val requestPendingPermissions: () -> Unit = {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            !ShortcutPermission.isGranted(context) -> {
                if (ShortcutPermission.canRequestRuntime(context)) {
                    shortcutLauncher.launch(ShortcutPermission.PERMISSION_INSTALL_SHORTCUT)
                } else {
                    // MIUI / HyperOS 的「桌面快捷方式」由 AppOps 管控，打开权限编辑页由用户开启。
                    ShortcutPermission.openPermissionEditor(context)
                }
            }
            else -> openAppDetailsSettings()
        }
    }
    // 点击单个权限项：已授权打开系统应用设置（可随时撤回）；未授权时按权限类型主动向系统申请。
    val requestPermission: (PermissionEntry) -> Unit = { entry ->
        if (entry.granted) {
            openAppDetailsSettings()
        } else {
            when (entry.permission) {
                Manifest.permission.POST_NOTIFICATIONS -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openAppDetailsSettings()
                    }
                }
                ShortcutPermission.PERMISSION_INSTALL_SHORTCUT -> {
                    if (ShortcutPermission.canRequestRuntime(context)) {
                        shortcutLauncher.launch(ShortcutPermission.PERMISSION_INSTALL_SHORTCUT)
                    } else {
                        // MIUI / HyperOS 的「桌面快捷方式」由 AppOps 管控，打开权限编辑页由用户开启。
                        ShortcutPermission.openPermissionEditor(context)
                    }
                }
                MIUI_PERMISSION_INSTALL_WIDGET -> ShortcutPermission.openPermissionEditor(context)
                else -> openAppDetailsSettings()
            }
        }
    }
    // 从系统设置或授权弹窗返回时刷新授权状态。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions = grantedPermissionsLocal(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val fallbackTabBackdrop = rememberLayerBackdrop()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = stringResource(R.string.stg_privacy_permissions),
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
            GlassSegmentedTabRow(
                tabs = listOf(
                    stringResource(R.string.stg_privacy_tab_privacy),
                    stringResource(R.string.stg_privacy_tab_permissions),
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                backdrop = backdrop ?: fallbackTabBackdrop,
                surfaceAlpha = if (enableBlur) 1f else 0f,
                trackColor = if (enableBlur) {
                    GlassSegmentedTabRowDefaults.restingTrackColor()
                } else {
                    MiuixTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(top = 6.dp, bottom = 8.dp),
            )

            if (selectedTab == 0) {
                // ---------- 隐私 ----------
                AnimatedItem(index = 0) {
                    MiuixSettingsGroup(title = stringResource(R.string.stg_privacy_statement)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val lines = listOf(
                                stringResource(R.string.stg_privacy_line_data),
                                stringResource(R.string.stg_privacy_line_keystore),
                                stringResource(R.string.stg_privacy_line_permissions),
                                stringResource(R.string.stg_privacy_line_revoke),
                                stringResource(R.string.stg_privacy_line_signout),
                            )
                            lines.forEach { line ->
                                Text(
                                    text = line,
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                // ---------- 权限 ----------
                AnimatedItem(index = 1) {
                    MiuixSettingsGroup(title = stringResource(R.string.stg_declared_permissions)) {
                        if (permissions.isEmpty()) {
                            Text(
                                text = stringResource(R.string.stg_no_extra_permissions),
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                        permissions.forEach { entry ->
                            BasicComponent(
                                title = entry.label,
                                summary = if (entry.granted) stringResource(R.string.stg_granted) else stringResource(R.string.stg_not_granted),
                                startAction = {
                                    Icon(
                                        imageVector = if (entry.granted) AppSymbol.Check else AppSymbol.Privacy,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = MiuixTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = { requestPermission(entry) },
                            )
                        }
                    }
                }

                AnimatedItem(index = 2) {
                    MiuixSettingsGroup(title = stringResource(R.string.stg_system_settings)) {
                        ArrowPreference(
                            title = stringResource(R.string.stg_request_pending_permissions),
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.Privacy,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            },
                            summary = stringResource(R.string.stg_request_pending_summary),
                            onClick = requestPendingPermissions,
                        )
                        ArrowPreference(
                            title = stringResource(R.string.stg_system_app_settings),
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            },
                            summary = stringResource(R.string.stg_system_app_settings_summary),
                            onClick = {
                                permissions = grantedPermissionsLocal(context)
                                openAppDetailsSettings()
                            },
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
