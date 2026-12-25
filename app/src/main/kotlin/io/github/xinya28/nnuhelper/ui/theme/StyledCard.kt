package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** Miuix 风格卡片：圆角、描边、填充全部来自 Miuix token / colorScheme。 */
@Composable
fun StyledCard(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.Sink,
    showIndication: Boolean = true,
    holdDownState: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalUiStyle.current
    val shape = RoundedCornerShape(tokens.cardCorner)
    val scheme = MiuixTheme.colorScheme
    val fill = when {
        containerColor != Color.Unspecified -> containerColor
        tokens.cardFill != null -> tokens.cardFill
        else -> scheme.surfaceContainer
    }
    val contentCol = if (contentColor != Color.Unspecified) contentColor else scheme.onSurfaceContainer

    var mod = modifier
    if (tokens.cardShadow) {
        mod = mod.shadow(
            elevation = tokens.shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.50f else 0.14f),
        )
    }
    Box(modifier = mod) {
        val cardMod = Modifier.fillMaxWidth()
        val cardColors = CardColors(color = fill, contentColor = contentCol)
        if (onClick != null || onLongPress != null) {
            if (insideMargin != null) {
                Card(
                    modifier = cardMod,
                    cornerRadius = tokens.cardCorner,
                    insideMargin = insideMargin,
                    colors = cardColors,
                    pressFeedbackType = pressFeedbackType,
                    showIndication = showIndication,
                    holdDownState = holdDownState,
                    onClick = onClick ?: {},
                    onLongPress = onLongPress,
                    content = content,
                )
            } else {
                Card(
                    modifier = cardMod,
                    cornerRadius = tokens.cardCorner,
                    colors = cardColors,
                    pressFeedbackType = pressFeedbackType,
                    showIndication = showIndication,
                    holdDownState = holdDownState,
                    onClick = onClick ?: {},
                    onLongPress = onLongPress,
                    content = content,
                )
            }
        } else if (insideMargin != null) {
            Card(
                modifier = cardMod,
                cornerRadius = tokens.cardCorner,
                insideMargin = insideMargin,
                colors = cardColors,
                content = content,
            )
        } else {
            Card(
                modifier = cardMod,
                cornerRadius = tokens.cardCorner,
                colors = cardColors,
                content = content,
            )
        }
        if (tokens.cardBorderWidth > 0.dp) {
            val borderBrush = if (tokens.cardBorderBrush) {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (tokens.isDark) 0.55f else 0.92f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = if (tokens.isDark) 0.38f else 0.55f),
                    ),
                )
            } else {
                Brush.linearGradient(listOf(tokens.cardBorderColor, tokens.cardBorderColor))
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .border(tokens.cardBorderWidth, borderBrush, shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.05f else 0.10f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}
