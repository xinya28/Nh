package io.github.xinya28.Nh.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.ui.util.AnimatedItem
import top.yukonga.miuix.kmp.basic.BasicComponent
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Button as Button
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.isInDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.Card

private fun logLineColor(level: AppLogger.Level): Color = when (level) {
    AppLogger.Level.ERROR -> Color(0xFFD32F2F)
    AppLogger.Level.WARN -> Color(0xFFEF6C00)
    AppLogger.Level.INFO -> Color(0xFF1976D2)
    AppLogger.Level.DEBUG -> Color(0xFF388E3C)
    AppLogger.Level.VERBOSE -> Color(0xFF757575)
    AppLogger.Level.OFF -> Color(0xFF757575)
}

/**
 * 调试页（debug）：日志等级（关闭 / 错误 / 警告 / 信息 / 调试 / 详细）、实时日志、导出 / 分享 / 清空日志。
 * release 下为精简诊断日志页：隐藏日志等级与最近日志列表，保留安全提示、导出 / 分享 / 清空与系统信息；日志记录行为不变。
 */
@Composable
fun DebugScreen(onBack: () -> Unit) {
    val logOnly = !BuildConfig.DEBUG
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("debug_prefs", android.content.Context.MODE_PRIVATE) }
    var level by remember {
        mutableStateOf(AppLogger.Level.fromKey(prefs.getString("log_level", AppLogger.Level.INFO.key)))
    }
    var notice by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    // 导出/分享前确认弹层目标：null / "export" / "share"
    var confirmAction by remember { mutableStateOf<String?>(null) }
    val logs by AppLogger.entries.collectAsState()
    val scope = rememberCoroutineScope()

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    val dark = isInDarkTheme()

    val doExport: () -> Unit = {
        if (!busy) {
            busy = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { AppLogger.exportToDownloads(context) }
                        .getOrElse { "导出失败：${it.message ?: it.javaClass.simpleName}" }
                }
                busy = false
                notice = "日志已导出到 $result"
            }
        }
    }
    val doShare: () -> Unit = {
        runCatching {
            scope.launch {
                val file = withContext(Dispatchers.IO) { AppLogger.writeShareFile(context) }
                val uri = FileProvider.getUriForFile(
                    context,
                    context.packageName + ".fileprovider",
                    file,
                )
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "NNU Helper 诊断日志")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, "分享日志"))
            }
        }.onFailure { notice = "分享失败：${it.message}" }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = if (logOnly) "诊断日志" else "调试",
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
                .padding(top = 4.dp, bottom = bottomInset + 28.dp),
        ) {
            AnimatedItem(index = 0) {
                Column {
                    WarningCard(
                        message = "日志可能包含账号、学号、设备与网络等敏感信息，已自动脱敏处理；导出或分享前请确认内容已遮盖个人信息，切勿公开发布或发送给不可信对象。",
                        level = WarningLevel.Notice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = 4.dp, bottom = 8.dp),
                    )
                if (!logOnly) {
                    MiuixSettingsGroup(title = "日志") {
                        val levels = AppLogger.Level.entries
                        MilletDropdownPreference(
                            title = "日志等级",
                            summary = "控制写入应用内日志与文件的详细程度（当前：${level.label}）",
                            items = levels.map { it.label },
                            selectedIndex = levels.indexOf(level).coerceAtLeast(0),
                            onSelectedIndexChange = { idx ->
                                levels.getOrNull(idx)?.let { picked ->
                                    level = picked
                                    AppLogger.setLevel(context, picked)
                                    notice = "日志等级已设为「${picked.label}」"
                                }
                            },
                        )
                    }
                }
                }
            }

            AnimatedItem(index = 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { if (!busy) confirmAction = "export" },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (busy) "正在导出…" else "导出日志")
                        }
                        Button(
                            onClick = { if (!busy) confirmAction = "share" },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("分享日志")
                        }
                    }
                    Text(
                        text = "导出/分享前会再确认一次；日志已自动脱敏，但仍请检查并谨慎分享。",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(
                            text = "清空日志",
                            onClick = {
                                AppLogger.clear(context)
                                notice = "已清空应用日志"
                            },
                        )
                        if (!logOnly) {
                            TextButton(
                                text = "刷新列表",
                                onClick = { notice = "共 ${logs.size} 条日志" },
                            )
                        }
                    }
                }
            }

            AnimatedNotice(visible = notice != null) {
                if (notice != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = 4.dp),
                    ) {
                        Text(
                            text = notice.orEmpty(),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                        )
                    }
                }
            }

            AnimatedItem(index = 2) {
                MiuixSettingsGroup(title = "系统信息") {
                    DebugInfoRow("应用版本", "${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_TYPE}")
                    DebugInfoRow("设备", "${Build.MANUFACTURER} ${Build.MODEL}")
                    DebugInfoRow("系统", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    DebugInfoRow("日志文件", AppLogger.logFile(context).absolutePath)
                    DebugInfoRow("外观", if (dark) "深色" else "浅色")
                }
            }

            if (!logOnly) {
            AnimatedItem(index = 3) {
                MiuixSettingsGroup(title = "最近日志（${logs.size} 条）") {
                    if (logs.isEmpty()) {
                        Text(
                            text = "暂无日志。调整日志等级或操作应用后会显示在这里。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            logs.takeLast(80).reversed().forEach { entry ->
                                Text(
                                    text = "${entry.level.label}/${entry.tag}  ${entry.message}",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (entry.level == AppLogger.Level.ERROR) FontWeight.Medium else FontWeight.Normal,
                                    color = logLineColor(entry.level),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

        // 页内确认遮罩：miuix 无对应可用组件（Miuix OverlayDialog 真机不显示），Foundation 最小封装
        if (confirmAction != null) {
            val isExport = confirmAction == "export"
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { confirmAction = null },
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (isExport) "导出日志？" else "分享日志？",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "日志可能包含账号、学号、设备与网络等敏感信息（已自动脱敏）。请确认内容不含你不想公开的个人信息，不要公开发布或发送给不可信对象。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { confirmAction = null },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = if (isExport) "继续导出" else "继续分享",
                                onClick = {
                                    val action = confirmAction
                                    confirmAction = null
                                    if (action == "export") doExport() else if (action == "share") doShare()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugInfoRow(label: String, value: String) {
    BasicComponent(title = label, summary = value)
}
