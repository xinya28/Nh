package io.github.xinya28.nnuhelper.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.net.NetworkDiagCard
import io.github.xinya28.nnuhelper.net.NetworkMode
import io.github.xinya28.nnuhelper.ui.components.AnimatedExpand
import io.github.xinya28.nnuhelper.ui.components.AnimatedItem
import io.github.xinya28.nnuhelper.ui.components.AnimatedNotice
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsGroup
import io.github.xinya28.nnuhelper.ui.components.StyleArrowPreference as ArrowPreference
import io.github.xinya28.nnuhelper.ui.components.StyleRadioButtonPreference as RadioButtonPreference
import io.github.xinya28.nnuhelper.ui.components.StyleSectionTitle as SmallTitle
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
import io.github.xinya28.nnuhelper.widget.ElectricWidgetProvider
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
        "当前桌面不支持直接添加，请长按桌面空白处 → 添加小部件 → 搜索「电费」"
    } else {
        val provider = ComponentName(context, ElectricWidgetProvider::class.java)
        val ok = mgr.requestPinAppWidget(provider, null, null)
        if (ok) "已请求添加到桌面；如未弹出确认，请长按桌面空白处 → 添加小部件 → 选择「电费」"
        else "请在桌面长按空白处 → 添加小部件 → 找到「电费」"
    }
} catch (e: Exception) {
    "请在桌面长按空白处 → 添加小部件 → 找到「电费」"
}

/** 其他设置二级页：接口、校园 VPN、网络模式/诊断、电费小组件、存储与启动引导。 */
@Composable
fun OtherSettingsScreen(
    onBack: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenVpn: () -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    var networkMode by remember { mutableStateOf(NetworkMode.load(context)) }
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
                    title = "其他",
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
            // ---------- 接口与网络 ----------
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = "接口与网络") {
                    ArrowPreference(
                        title = "接口设置",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Settings,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "全局 / 电费 / 校园卡 / 课表接口配置与导入导出",
                        onClick = onOpenApi,
                    )
                    ArrowPreference(
                        title = "校园 VPN",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Privacy,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "连接前检测与内网可达性",
                        onClick = onOpenVpn,
                    )
                }
            }

            AnimatedItem(index = 1) {
                MiuixSettingsGroup(title = "网络模式") {
                    NetworkMode.entries.forEach { mode ->
                        RadioButtonPreference(
                            title = mode.label,
                            summary = mode.summary,
                            selected = networkMode == mode,
                            onClick = {
                                networkMode = mode
                                NetworkMode.save(context, mode)
                            },
                        )
                    }
                }
            }

            AnimatedItem(index = 2) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SmallTitle("网络诊断")
                    NetworkDiagCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                }
            }

            // ---------- 小组件 ----------
            AnimatedItem(index = 3) {
                MiuixSettingsGroup(title = "小组件") {
                    ArrowPreference(
                        title = "添加电费小组件到桌面",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "在桌面显示宿舍剩余电量，支持点击刷新与低电量变色",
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
                        title = "小组件使用说明",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Info,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (showWidgetHelp) "点击收起" else "点击查看添加方法与说明",
                        onClick = { showWidgetHelp = !showWidgetHelp },
                    )
                    AnimatedExpand(visible = showWidgetHelp) {
                        Text(
                            text = "• 点击「添加电费小组件到桌面」后，按系统弹窗确认即可钉到桌面。\n" +
                                "• 若桌面不支持直接添加：长按桌面空白处 → 添加小部件 → 找到「电费」。\n" +
                                "• 小组件每 30 分钟自动刷新，也可点击右上角刷新图标立即刷新。\n" +
                                "• 首次使用前请在「电费」页选择宿舍房间。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 4.dp),
                        )
                    }
                }
            }

            // ---------- 存储 ----------
            AnimatedItem(index = 4) {
                MiuixSettingsGroup(title = "存储") {
                    ArrowPreference(
                        title = "清除缓存",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Refresh,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "当前缓存占用 ${cacheBytes?.let { formatBytesLocal(it) } ?: "计算中…"}",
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
                                cacheFeedback = "已清除 ${formatBytesLocal(before - after)} 缓存（剩余 ${formatBytesLocal(after)}），账号与设置不受影响"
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

            // ---------- 启动引导 ----------
            AnimatedItem(index = 5) {
                MiuixSettingsGroup(title = "启动引导") {
                    ArrowPreference(
                        title = "重新体验启动引导",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Refresh,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = "再次查看欢迎页、外观、隐私与权限引导",
                        onClick = onReplayOnboarding,
                    )
                }
            }
        }
    }
}
