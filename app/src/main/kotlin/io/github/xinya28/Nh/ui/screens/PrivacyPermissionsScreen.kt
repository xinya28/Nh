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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.xinya28.Nh.ui.util.AnimatedItem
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
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private fun grantedPermissionsLocal(context: Context): List<Pair<String, Boolean>> {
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
            Manifest.permission.INTERNET -> "网络访问（INTERNET）"
            Manifest.permission.ACCESS_NETWORK_STATE -> "读取网络状态（ACCESS_NETWORK_STATE）"
            Manifest.permission.POST_NOTIFICATIONS -> "发送通知（POST_NOTIFICATIONS）"
            ShortcutPermission.PERMISSION_INSTALL_SHORTCUT -> "桌面快捷方式（MIUI/HyperOS）"
            "com.miui.home.launcher.permission.INSTALL_WIDGET" -> "桌面小组件安装（MIUI/HyperOS）"
            else -> perm.substringAfterLast('.')
        }
        label to granted
    }
}

/** 隐私与权限二级页：直接展示已声明权限的授权状态与隐私说明。 */
@Composable
fun PrivacyPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var permissions by remember { mutableStateOf(grantedPermissionsLocal(context)) }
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

    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "隐私与权限",
                    scrollBehavior = scrollBehavior,
contentScrolledSignal = { scrollState.value > 0 },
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
                .padding(top = 4.dp, bottom = 28.dp),
        ) {
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = "已声明权限") {
                    if (permissions.isEmpty()) {
                        Text(
                            text = "未声明额外权限",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    permissions.forEach { (label, granted) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (granted) AppSymbol.Check else AppSymbol.Privacy,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = if (granted) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    fontSize = 15.sp,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (granted) "已授权" else "未授权",
                                    fontSize = 12.sp,
                                    color = if (granted) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                )
                            }
                        }
                    }
                }
            }

            AnimatedItem(index = 1) {
                MiuixSettingsGroup(title = "隐私说明") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val lines = listOf(
                            "• 个人数据仅保存在本机：学号、昵称、课表、校园卡与电费数据均存储在本机应用私有目录，不会上传到任何第三方服务器。",
                            "• 敏感信息使用 Android Keystore 加密：校园卡 Token、统一认证会话 Cookie 等通过 Keystore AES/GCM 加密后保存，不明文落盘。",
                            "• 权限仅用于对应功能：网络访问用于查询课表、校园卡与电费；通知权限用于上课、余额与低电量提醒；桌面快捷方式权限用于在桌面显示电费小组件。",
                            "• 可随时关闭：可在「通知」中关闭通知提醒，或在本页进入系统应用设置撤销已授权限。",
                            "• 退出登录会清除本机保存的会话与密码，账号与设置不受影响。",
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

            AnimatedItem(index = 2) {
                MiuixSettingsGroup(title = "系统设置") {
                    ArrowPreference(
                        title = "申请未授予的权限",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Privacy,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "向系统申请尚未授予的权限（如通知）",
                        onClick = requestPendingPermissions,
                    )
                    ArrowPreference(
                        title = "系统应用设置",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Settings,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "在系统设置中管理本应用的权限",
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
