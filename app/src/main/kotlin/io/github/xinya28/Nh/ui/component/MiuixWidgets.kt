package io.github.xinya28.Nh.ui.component
import androidx.activity.compose.BackHandler

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.theme.LocalPopupMaterial
import io.github.xinya28.Nh.ui.theme.PopupMaterial
import io.github.xinya28.Nh.ui.theme.isInDarkTheme
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import io.github.xinya28.Nh.ui.util.MilletGlassDropdownPreference
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.isDynamicColor
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

enum class WarningLevel {
    Error,
    Notice
}

private val StatusTagShape = RoundedCornerShape(4.dp)
private val StatusTagDefaultPadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp)
private val ListRowCardClipShape = RoundedCornerShape(CardDefaults.CornerRadius)
private val SharedSinkFeedback = SinkFeedback()

/**
 * 面向高频重复列表项（进程列表 / 应用策略 / 模板用户 / 云白名单）的轻量圆角卡片：
 *
 * 标准 Miuix `Card` 内部调用 `squircleSurface`（离屏 FBO + AGSL DstIn 蒙版），
 * 逐行 `squircleBackground` 在 OpenGL Skia 上也会按卡片触发多次自定义 RuntimeShader 程序切换。
 * 列表项改用纯硬件批处理的 `RoundedCornerShape(16.dp)` 背景与按压下沉反馈，消除同屏 20+ 卡片时的渲染命令提交尖峰。
 */
@Composable
fun FlatSquircleRowCard(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerColor = colorScheme.surfaceContainer
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val indication = LocalIndication.current
        Column(
            modifier = modifier
                .pressable(
                    interactionSource = interactionSource,
                    indication = SharedSinkFeedback,
                    delay = null,
                )
                .clip(ListRowCardClipShape)
                .background(containerColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = indication,
                    onClick = onClick,
                )
                .padding(insideMargin),
            content = content,
        )
    } else {
        Column(
            modifier = modifier
                .background(containerColor, ListRowCardClipShape)
                .padding(insideMargin),
            content = content,
        )
    }
}

/**
 * 等待 `NavDisplay` 进场滑移基本落定后再一次性呈现应用列表，避免首帧同步组合整屏重型应用卡片
 * 阻塞滑入动画，同时避免用固定高度骨架占位替换变高卡片时产生纵向高度波动。
 *
 * 首次展开后状态保持为 `true`，后续搜索、切换分类或从更深子页返回均即时展示。
 */
@Composable
fun rememberTransitionSettledListReady(): Boolean {
    val transitionScope = LocalNavTransitionScope.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(transitionScope) {
        if (ready) return@LaunchedEffect
        // 留出首帧让 NavDisplay 的 animateTopTo 启动，随后在滑移落定（剩余位移 < 2%）时立即展开；
        // 附加 450ms 超时兜底，防止异常打断或无转场宿主导致列表长期空白。
        withFrameNanos { }
        withTimeoutOrNull(450L) {
            snapshotFlow { !transitionScope.isRunning && abs(transitionScope.relativeDepth) < 0.02f }
                .first { it }
        }
        ready = true
    }
    return ready
}

/** 与 [rememberTransitionSettledListReady] 配合的短时长透明度渐入（只读于 `graphicsLayer` 绘制阶段，零重组）。 */
@Composable
fun rememberListRevealAlpha(ready: Boolean): State<Float> = animateFloatAsState(
    targetValue = if (ready) 1f else 0f,
    animationSpec = tween(durationMillis = 120),
    label = "ListRevealAlpha",
)

/**
 * 列表首次加载或页面转场期间展示的轻量级居中绕圈指示器。
 */
@Composable
fun ListLoadingIndicator(
    modifier: Modifier = Modifier,
    label: String? = stringResource(R.string.stg_loading),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InfiniteProgressIndicator(color = colorScheme.primary)
        if (!label.isNullOrEmpty()) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
fun StatusTagMiuix(
    label: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = colorScheme.primary.copy(alpha = 0.85f),
    contentColor: Color = colorScheme.onPrimary,
    fontSize: androidx.compose.ui.unit.TextUnit = 8.sp,
    paddingValues: PaddingValues = StatusTagDefaultPadding,
    // 非 null 时画描边而不填充实底，用于把「次要/依附性」标签和「强调」标签区分开
    borderColor: Color? = null
) {
    Box(
        modifier = modifier
            .background(color = backgroundColor, shape = StatusTagShape)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, StatusTagShape)
                else Modifier
            )
    ) {
        Text(
            modifier = Modifier.padding(paddingValues),
            text = label,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight(750),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun WarningCard(
    message: String,
    modifier: Modifier = Modifier,
    level: WarningLevel = WarningLevel.Error,
    onClick: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val isDark = isInDarkTheme()
    val containerColor = when {
        isDynamicColor -> when (level) {
            WarningLevel.Error -> colorScheme.errorContainer
            WarningLevel.Notice -> colorScheme.tertiaryContainer
        }
        isDark -> when (level) {
            WarningLevel.Error -> Color(0xFF310808)
            WarningLevel.Notice -> Color(0xFF3E2F1B)
        }
        else -> when (level) {
            WarningLevel.Error -> Color(0xFFF8E2E2)
            WarningLevel.Notice -> Color(0xFFFFF0DB)
        }
    }
    val contentColor = when {
        isDynamicColor -> when (level) {
            WarningLevel.Error -> colorScheme.onErrorContainer
            WarningLevel.Notice -> colorScheme.onTertiaryContainer
        }
        else -> when (level) {
            WarningLevel.Error -> Color(0xFFF72727)
            WarningLevel.Notice -> Color(0xFFF5A623)
        }
    }

    Card(
        modifier = modifier,
        onClick = { onClick?.invoke() },
        colors = CardDefaults.defaultColors(
            color = containerColor,
            contentColor = contentColor,
        ),
        showIndication = onClick != null,
        pressFeedbackType = PressFeedbackType.Sink
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            action?.invoke()
        }
    }
}

/**
 * 设置项下拉：按 [LocalPopupMaterial] 分派玻璃下拉菜单或 Miuix 经典下拉菜单。
 *
 * 玻璃档由 [MilletGlassDropdownPreference] 提升到根层 TopLayer 渲染（位于页面
 * layerBackdrop 捕获范围之外），并从 [LocalPopupMenuBackdrop] 取当前页面采样；
 * 纯色档不采样背景，直接走 `OverlayDropdownPreference`，调用方无需再传 backdrop。
 */
@Composable
fun MilletDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: @Composable (() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    enabled: Boolean = true,
) {
    when (LocalPopupMaterial.current) {
        PopupMaterial.Glass -> MilletGlassDropdownPreference(
            title = title,
            items = items,
            selectedIndex = selectedIndex,
            onSelectedIndexChange = onSelectedIndexChange,
            modifier = modifier,
            summary = summary,
            startAction = startAction,
            bottomAction = bottomAction,
            insideMargin = insideMargin,
            enabled = enabled,
        )

        PopupMaterial.Solid -> OverlayDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            modifier = modifier,
            summary = summary,
            startAction = startAction,
            bottomAction = bottomAction,
            insideMargin = insideMargin,
            enabled = enabled,
            onSelectedIndexChange = onSelectedIndexChange,
        )
    }
}

@Composable
fun MiuixConfirmDialog(
    show: Boolean,
    title: String,
    message: String,
    confirmText: String = stringResource(R.string.stg_confirm),
    dismissText: String? = stringResource(R.string.stg_cancel),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!show) return
    // miuix OverlayDialog 真机不显示：改为页内遮罩 + Miuix Card（与 DebugScreen/ScheduleScreen 保持一致）
    BackHandler { onDismiss() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onDismiss() },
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
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = message,
                    color = colorScheme.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (dismissText != null) {
                        TextButton(
                            text = dismissText,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TextButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
