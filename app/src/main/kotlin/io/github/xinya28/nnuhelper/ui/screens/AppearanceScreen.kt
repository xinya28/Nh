package io.github.xinya28.nnuhelper.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.ui.Appearance
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.StyleIconButton
import io.github.xinya28.nnuhelper.ui.components.StyleSectionTitle as SmallTitle
import io.github.xinya28.nnuhelper.ui.components.StyleSwitchPreference
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton
import io.github.xinya28.nnuhelper.ui.components.StyleRadioButtonPreference as RadioButtonPreference
import io.github.xinya28.nnuhelper.ui.components.AnimatedExpand
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val HELP_SYSTEM = "system"
private const val HELP_MONET = "monet"
private const val HELP_STYLE = "style"

/**
 * 「主题设置」二级页：仿 KernelSU 主题设置页（Miuix）结构。
 * 顶部两张浅色 / 深色主题预览卡，下面是跟随系统 / Monet 开关，
 * 再往下是界面样式（Miuix / Material）。
 * 页面不常驻说明文字：右上角「?」打开说明层，各项右侧小问号展开当前项说明。
 */
@Composable
fun AppearanceScreen(
    state: AppState,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface

    val systemDark = isSystemInDarkTheme()
    val darkNow = when (state.appearance) {
        Appearance.Light -> false
        Appearance.Dark -> true
        Appearance.System, Appearance.Monet -> systemDark
    }

    var showHelpDialog by rememberSaveable { mutableStateOf(false) }
    var expandedHelp by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "主题设置",
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { scrollBehavior.state.collapsedFraction > 0f },
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                    actions = {
                        MilletBarIconButton(
                            icon = MiuixIcons.Symbol.Help.toImageVector(),
                            contentDescription = "主题设置说明",
                            onClick = { showHelpDialog = true },
                        )
                    },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = 28.dp,
                ),
                overscrollEffect = null,
            ) {
                item(key = "previews") {
                    ThemeModePreviews(
                        isDark = darkNow,
                        onSelectLight = { state.updateAppearance(Appearance.Light) },
                        onSelectDark = { state.updateAppearance(Appearance.Dark) },
                    )
                }

                item(key = "mode") {
                    StyledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        HelpableRow(
                            helpKey = HELP_SYSTEM,
                            helpText = "跟随系统的深浅色设置自动切换浅色 / 深色界面。关闭后使用当前实际明暗对应的固定模式。",
                            expandedHelp = expandedHelp,
                            onToggleHelp = { key -> expandedHelp = if (expandedHelp == key) null else key },
                        ) {
                            StyleSwitchPreference(
                                title = "跟随系统",
                                checked = state.appearance == Appearance.System,
                                onCheckedChange = { follow ->
                                    state.updateAppearance(
                                        if (follow) Appearance.System
                                        else if (darkNow) Appearance.Dark else Appearance.Light,
                                    )
                                },
                            )
                        }

                        HelpableRow(
                            helpKey = HELP_MONET,
                            helpText = "从系统壁纸提取主题色（Android 12 及以上）。关闭后回到浅色 / 深色固定模式。",
                            expandedHelp = expandedHelp,
                            onToggleHelp = { key -> expandedHelp = if (expandedHelp == key) null else key },
                        ) {
                            StyleSwitchPreference(
                                title = "启用 Monet 颜色",
                                checked = state.appearance == Appearance.Monet,
                                onCheckedChange = { monet ->
                                    state.updateAppearance(
                                        if (monet) Appearance.Monet
                                        else if (systemDark) Appearance.Dark else Appearance.Light,
                                    )
                                },
                            )
                        }
                    }
                }

                item(key = "style") {
                    SmallTitle(text = "界面样式")
                    StyledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        HelpableRow(
                            helpKey = HELP_STYLE,
                            helpText = "Miuix：HyperOS / 小米风格；Material：Material 3 设计。切换后立即生效并自动保存。",
                            expandedHelp = expandedHelp,
                            onToggleHelp = { key -> expandedHelp = if (expandedHelp == key) null else key },
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                UiStyle.entries.forEach { style ->
                                    RadioButtonPreference(
                                        title = style.label,
                                        summary = when (style) {
                                            UiStyle.Miuix -> "HyperOS / 小米风格"
                                            UiStyle.Material -> "Material 3 设计"
                                        },
                                        selected = state.uiStyle == style,
                                        onClick = { state.setUiStyle(style) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showHelpDialog) {
                AppearanceHelpOverlay(onDismiss = { showHelpDialog = false })
            }
        }
    }
}

/** 顶部并排两张主题预览卡（浅色 / 深色）。 */
@Composable
private fun ThemeModePreviews(
    isDark: Boolean,
    onSelectLight: () -> Unit,
    onSelectDark: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 12.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemePreviewCard(
            title = "浅色",
            dark = false,
            selected = !isDark,
            onClick = onSelectLight,
            modifier = Modifier.weight(1f),
        )
        ThemePreviewCard(
            title = "深色",
            dark = true,
            selected = isDark,
            onClick = onSelectDark,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    dark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = colorScheme.primary
    val outerShape = RoundedCornerShape(22.dp)
    val illustrationShape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(outerShape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(illustrationShape)
                .border(
                    width = 3.dp,
                    color = if (selected) accent else Color.Transparent,
                    shape = illustrationShape,
                )
                .padding(4.dp),
        ) {
            ThemeIllustration(
                dark = dark,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
            )
        }
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            color = if (selected) accent else colorScheme.onSurfaceSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

/** Canvas 手绘主题预览插图（照 KernelSU ThemeModeIllustration：渐变背景 + 两块圆角面板 + 面板横线）。 */
@Composable
private fun ThemeIllustration(
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val gradient = remember(dark) {
        if (dark) {
            Brush.verticalGradient(listOf(Color(0xFF2A2D36), Color(0xFF131418)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF5B86F5), Color(0xFF7CC4FA)))
        }
    }
    val panelColor = remember(dark) {
        if (dark) listOf(Color(0xFF373C4A), Color(0xFF23262E))
        else listOf(Color(0xFFFFFFFF), Color(0xFFE7EEFF))
    }
    val lineColor = remember(dark) {
        if (dark) Color.White.copy(alpha = 0.38f)
        else Color(0xFF3B5BC0).copy(alpha = 0.55f)
    }
    Canvas(modifier = modifier) {
        drawRect(brush = gradient)

        val unitX = size.width / 680f
        val unitY = size.height / 680f
        val cornerUnit = minOf(unitX, unitY)
        repeat(2) { panel ->
            val top = 148f + 208f * panel
            drawRoundRect(
                color = panelColor[panel],
                topLeft = Offset(48f * unitX, top * unitY),
                size = Size(584f * unitX, 176f * unitY),
                cornerRadius = CornerRadius(44f * cornerUnit),
            )
            repeat(2) { line ->
                drawRoundRect(
                    color = lineColor,
                    topLeft = Offset(112f * unitX, (top + 52f + 48f * line) * unitY),
                    size = Size((if (line == 0) 460f else 312f) * unitX, 24f * unitY),
                    cornerRadius = CornerRadius(12f * cornerUnit),
                )
            }
        }
    }
}

/** 设置行 + 右侧小问号按钮，点击在当前行下方展开 / 收起一行小字说明。 */
@Composable
private fun HelpableRow(
    helpKey: String,
    helpText: String,
    expandedHelp: String?,
    onToggleHelp: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
            StyleIconButton(
                onClick = { onToggleHelp(helpKey) },
                modifier = Modifier.padding(end = 4.dp),
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.Help.toImageVector(),
                    contentDescription = if (expandedHelp == helpKey) "收起说明" else "查看说明",
                    tint = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        AnimatedExpand(visible = expandedHelp == helpKey) {
            Text(
                text = helpText,
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        }
    }
}

/** 页内「关于主题设置」说明层（不使用 Miuix OverlayDialog）。点遮罩关闭，点卡片不穿透。 */
@Composable
private fun AppearanceHelpOverlay(onDismiss: () -> Unit) {
    val scrimInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        StyledCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = "关于主题设置",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                HelpParagraph(
                    title = "浅色 / 深色",
                    text = "固定使用浅色或深色界面，点击顶部预览卡直接切换。",
                    modifier = Modifier.padding(top = 14.dp),
                )
                HelpParagraph(
                    title = "跟随系统",
                    text = "随系统深浅色设置自动切换。",
                    modifier = Modifier.padding(top = 10.dp),
                )
                HelpParagraph(
                    title = "Monet 颜色",
                    text = "从系统壁纸提取主题色，需要 Android 12 及以上。",
                    modifier = Modifier.padding(top = 10.dp),
                )
                HelpParagraph(
                    title = "界面样式",
                    text = "Miuix 为 HyperOS / 小米风格；Material 为 Material 3 设计。",
                    modifier = Modifier.padding(top = 10.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    StyleTextButton(
                        text = "知道了",
                        onClick = onDismiss,
                        primary = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpParagraph(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
        )
        Text(
            text = text,
            fontSize = 13.sp,
            color = colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
