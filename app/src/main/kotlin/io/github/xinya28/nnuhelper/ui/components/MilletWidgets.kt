package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CardDefaults
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import io.github.xinya28.nnuhelper.ui.theme.isMaterialStyle
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton as TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

/**
 * 照搬 millet component/MiuixWidgets.kt（去除 millet 私有 R / 文案工具依赖）：
 * FlatSquircleRowCard、ListLoadingIndicator、WarningCard、MilletDropdownPreference、MiuixConfirmDialog。
 * StatusTagMiuix 已在 MilletBars.kt。
 */
enum class WarningLevel { Error, Notice }

private val ListRowCardClipShape = RoundedCornerShape(CardDefaults.CornerRadius)
private val SharedSinkFeedback = SinkFeedback()

/** 高频列表项轻量圆角卡片（millet FlatSquircleRowCard）。 */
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

/** 列表加载中的居中指示器（millet ListLoadingIndicator）。 */
@Composable
fun ListLoadingIndicator(
    modifier: Modifier = Modifier,
    label: String? = "加载中…",
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isMaterialStyle) {
            androidx.compose.material3.CircularProgressIndicator(
                color = colorScheme.primary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp),
            )
        } else {
            InfiniteProgressIndicator(color = colorScheme.primary)
        }
        if (!label.isNullOrEmpty()) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

/** 提示 / 警告卡片（millet WarningCard）。 */
@Composable
fun WarningCard(
    message: String,
    modifier: Modifier = Modifier,
    level: WarningLevel = WarningLevel.Error,
    onClick: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val isDark = colorScheme.surface.red * 0.2126f + colorScheme.surface.green * 0.7152f +
        colorScheme.surface.blue * 0.0722f < 0.5f
    val containerColor = when (level) {
        WarningLevel.Error -> if (isDark) Color(0xFF310808) else Color(0xFFF8E2E2)
        WarningLevel.Notice -> if (isDark) Color(0xFF3E2F1B) else Color(0xFFFFF0DB)
    }
    val contentColor = when (level) {
        WarningLevel.Error -> Color(0xFFF72727)
        WarningLevel.Notice -> Color(0xFFF5A623)
    }
    StyledCard(
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        onClick = onClick,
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
                modifier = Modifier.weight(1f),
            )
            action?.invoke()
        }
    }
}

/** 设置项下拉（millet MilletDropdownPreference；本应用无玻璃弹窗材质，统一走 Miuix 经典下拉）。 */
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
    OverlayDropdownPreference(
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

/** 确认对话框（millet MiuixConfirmDialog，基于 Miuix OverlayDialog）。 */
@Composable
fun MiuixConfirmDialog(
    show: Boolean,
    title: String,
    message: String,
    confirmText: String = "确定",
    dismissText: String? = "取消",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        onDismissRequest = onDismiss,
        content = {
            Text(
                text = message,
                color = colorScheme.onSurfaceVariantSummary,
                fontSize = 14.sp,
            )
            Spacer(Modifier.size(18.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (dismissText != null) {
                    TextButton(
                        text = dismissText,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(16.dp))
                }
                TextButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    primary = true,
                )
            }
        },
    )
}
