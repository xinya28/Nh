package io.github.xinya28.nnuhelper.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import io.github.xinya28.nnuhelper.BuildConfig
import io.github.xinya28.nnuhelper.debug.AppLogger
import io.github.xinya28.nnuhelper.ui.components.AnimatedItem
import io.github.xinya28.nnuhelper.ui.components.AnimatedNotice
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsGroup
import io.github.xinya28.nnuhelper.ui.components.StyleButton as Button
import io.github.xinya28.nnuhelper.ui.components.StyleDropdownPreference
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton as TextButton
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private fun logLineColor(level: AppLogger.Level): Color = when (level) {
    AppLogger.Level.ERROR -> Color(0xFFD32F2F)
    AppLogger.Level.WARN -> Color(0xFFEF6C00)
    AppLogger.Level.INFO -> Color(0xFF1976D2)
    AppLogger.Level.DEBUG -> Color(0xFF388E3C)
    AppLogger.Level.VERBOSE -> Color(0xFF757575)
    AppLogger.Level.OFF -> Color(0xFF757575)
}

/**
 * 调试页：日志等级（关闭 / 错误 / 警告 / 信息 / 调试 / 详细）、实时日志、导出 / 分享 / 清空日志。
 */
@Composable
fun DebugScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("debug_prefs", android.content.Context.MODE_PRIVATE) }
    var level by remember {
        mutableStateOf(AppLogger.Level.fromKey(prefs.getString("log_level", AppLogger.Level.INFO.key)))
    }
    var notice by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val logs by AppLogger.entries.collectAsState()
    val scope = rememberCoroutineScope()

    val scrollBehavior = MiuixScrollBehavior()
    PageStyleBackdrop()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val dark = LocalUiStyle.current.isDark

    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "调试",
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
                MiuixSettingsGroup(title = "日志") {
                    val levels = AppLogger.Level.entries
                    StyleDropdownPreference(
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
                            onClick = {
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
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (busy) "正在导出…" else "导出日志")
                        }
                        Button(
                            onClick = {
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
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("分享日志")
                        }
                    }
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
                        TextButton(
                            text = "刷新列表",
                            onClick = { notice = "共 ${logs.size} 条日志" },
                        )
                    }
                }
            }

            AnimatedNotice(visible = notice != null) {
                if (notice != null) {
                    StyledCard(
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
                    DebugInfoRow("界面样式", LocalUiStyle.current.style.label + if (dark) " · 深色" else " · 浅色")
                }
            }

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
                                    color = if (LocalUiStyle.current.style == UiStyle.Material) {
                                        MiuixTheme.colorScheme.onSurfaceContainer
                                    } else {
                                        logLineColor(entry.level)
                                    },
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

@Composable
private fun DebugInfoRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
        )
    }
}
