package io.github.xinya28.nnuhelper.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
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
import io.github.xinya28.nnuhelper.ui.components.AnimatedItem
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsGroup
import io.github.xinya28.nnuhelper.ui.components.StyleArrowPreference as ArrowPreference
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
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
        val granted = context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
        val label = when (perm) {
            Manifest.permission.INTERNET -> "网络访问（INTERNET）"
            Manifest.permission.ACCESS_NETWORK_STATE -> "读取网络状态（ACCESS_NETWORK_STATE）"
            Manifest.permission.POST_NOTIFICATIONS -> "发送通知（POST_NOTIFICATIONS）"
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
                    title = "隐私与权限",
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
                            "• 权限仅用于对应功能：网络访问用于查询课表、校园卡与电费；通知权限用于上课、余额与低电量提醒；桌面小组件权限用于电费小组件。",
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
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
