package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardDefaults as M3CardDefaults
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 按当前 [LocalUiStyle] 渲染的 Miuix Card：圆角、阴影、描边、半透明填充都来自 token。 */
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
    if (tokens.style == UiStyle.Material) {
        Material3StyledCard(
            modifier = modifier,
            insideMargin = insideMargin,
            containerColor = containerColor,
            contentColor = contentColor,
            onClick = onClick,
            content = content,
        )
        return
    }
    val shape = RoundedCornerShape(tokens.cardCorner)
    val scheme = MiuixTheme.colorScheme
    val fill = when {
        containerColor != Color.Unspecified -> containerColor
        tokens.cardFill != null -> tokens.cardFill
        else -> scheme.surfaceContainer
    }
    val contentCol = if (contentColor != Color.Unspecified) contentColor else scheme.onSurfaceContainer
    // 无背景可采样：不再走真实毛玻璃分支，统一用半透明填充 + 高光描边 + 阴影降级表现。
    val useGlass = false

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
        val cardColors = if (useGlass) {
            CardColors(color = Color.Transparent, contentColor = contentCol)
        } else {
            CardColors(color = fill, contentColor = contentCol)
        }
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

/** 预览缩略图背景：纯色（无渐变 / 无光斑）。 */

/** 样式缩略预览卡片（用于外观 / 界面样式选择）。 */
@Composable
fun StylePreviewCard(
    style: UiStyle,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = UiStyleTokens.forStyle(style, isDark)
    val colors = styleColors(style, isDark)
    val shape = RoundedCornerShape(tokens.cardCorner)
    val innerShape = RoundedCornerShape(tokens.cardCorner * 0.55f)

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (tokens.cardBorderWidth > 0.dp) tokens.cardBorderColor else colors.outline.copy(alpha = 0.35f),
                shape = shape,
            ),
    ) {
        // 纯色背景层
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(tokens.backgroundTop),
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部标题条
            Box(
                modifier = Modifier
                    .padding(start = 10.dp, top = 10.dp)
                    .size(width = 42.dp, height = 7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.onBackground.copy(alpha = 0.82f)),
            )
            Spacer(Modifier.height(8.dp))
            // 内层卡片
            Box(modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth()) {
                val innerFill = if (tokens.glass) {
                    tokens.cardFill ?: colors.surfaceContainer
                } else {
                    colors.surfaceContainer
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerShape)
                        .background(innerFill)
                        .border(
                            width = if (tokens.cardBorderWidth > 0.dp) 1.dp else 0.dp,
                            color = if (tokens.cardBorderWidth > 0.dp) tokens.cardBorderColor else Color.Transparent,
                            shape = innerShape,
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 46.dp, height = 5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.onSurfaceContainer.copy(alpha = 0.75f)),
                    )
                    Box(
                        Modifier
                            .size(width = 64.dp, height = 4.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.onSurfaceContainer.copy(alpha = 0.35f)),
                    )
                    val btnShape = if (tokens.buttonCapsule) RoundedCornerShape(50) else RoundedCornerShape(6.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .size(width = 30.dp, height = 10.dp)
                                .clip(btnShape)
                                .background(colors.primary),
                        )
                        if (style == UiStyle.Material) {
                            Box(
                                Modifier
                                    .size(width = 22.dp, height = 10.dp)
                                    .clip(btnShape)
                                    .background(colors.secondaryContainer),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            // 底部导航条
            Box(
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.onBackground.copy(alpha = 0.12f)),
            )
        }
    }
}

/** 当前样式实时演示面板（外观页用）：真实应用卡片圆角 / 阴影 / 高光描边 / 按钮形状 / 配色。 */
@Composable
fun StyleShowcase(modifier: Modifier = Modifier) {
    val tokens = LocalUiStyle.current
    val scheme = MiuixTheme.colorScheme
    val titleWeight = if (tokens.heavyTitle) FontWeight.Bold else FontWeight.SemiBold
    val btnShape = if (tokens.buttonCapsule) RoundedCornerShape(50) else RoundedCornerShape(10.dp)
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "当前样式 · ${tokens.style.label}",
            fontSize = 15.sp,
            fontWeight = titleWeight,
            color = scheme.onBackground,
        )
        StyledCard(insideMargin = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "样式实时预览",
                    fontSize = 20.sp,
                    fontWeight = titleWeight,
                    color = scheme.onSurfaceContainer,
                )
                Text(
                    text = "圆角、卡片材质、阴影、主色与按钮形状都会随样式切换而改变。",
                    fontSize = 13.sp,
                    color = scheme.onSurfaceContainerVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(btnShape)
                            .background(scheme.primary)
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text("主要按钮", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = scheme.onPrimary)
                    }
                    Box(
                        modifier = Modifier
                            .clip(btnShape)
                            .background(scheme.primaryContainer)
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text("次要按钮", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = scheme.onPrimaryContainer)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(scheme.dividerLine))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("卡片圆角", "${tokens.cardCorner.value.toInt()} dp", Modifier.weight(1f))
                    StatChip("主色", when (tokens.style) {
                        UiStyle.Miuix -> "蓝"
                        UiStyle.Material -> "紫"
                    }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.secondaryContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, fontSize = 12.sp, color = scheme.onSecondaryContainer.copy(alpha = 0.75f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSecondaryContainer)
    }
}

/**
 * Material 3 卡片：使用官方 `Card`（filled card）：
 * - 容器色 surfaceContainerHighest，内容色 onSurface；
 * - 形状为 M3 medium（12dp）；
 * - 点击使用 M3 默认 ripple（不再使用 Miuix Sink / Tilt 按压反馈）。
 */
@Composable
private fun Material3StyledCard(
    modifier: Modifier,
    insideMargin: PaddingValues?,
    containerColor: Color,
    contentColor: Color,
    onClick: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = M3MaterialTheme.colorScheme
    val fill = if (containerColor != Color.Unspecified) containerColor else scheme.surfaceContainerHighest
    val contentCol = if (contentColor != Color.Unspecified) contentColor else scheme.onSurface
    val colors = M3CardDefaults.cardColors(containerColor = fill, contentColor = contentCol)
    val shape = M3MaterialTheme.shapes.medium
    val inner: @Composable ColumnScope.() -> Unit = {
        CompositionLocalProvider(LocalContentColor provides contentCol) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (insideMargin != null) Modifier.padding(insideMargin) else Modifier),
                content = content,
            )
        }
    }
    if (onClick != null) {
        M3Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            content = inner,
        )
    } else {
        M3Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            content = inner,
        )
    }
}
