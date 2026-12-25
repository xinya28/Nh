package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.TopAppBar as M3TopAppBar
import androidx.compose.material3.TopAppBarDefaults as M3TopAppBarDefaults
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableProgressiveBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 由 [BlurredBar] 下发给顶栏的背景采样源；为 null 时顶栏退回纯色/渐变带。 */
val LocalBarBackdrop = compositionLocalOf<Backdrop?> { null }

/** 顶栏是否处于浮起态（渐进模糊 + 内容已滚过顶部）。 */
private val LocalBarGlassFloating = compositionLocalOf { false }

private val MilletTopAppBarActionSpacing = 8.dp

/**
 * 照搬 XMillet util/GlassBars.kt 完整版 [MilletTopAppBar]：
 * - 渐进式模糊开启且有采样源（[LocalBarBackdrop]）且设备支持 RuntimeShader：
 *   progressiveBlur = true，背景自顶部向下渐隐模糊，滚动后按钮浮起圆形玻璃；
 * - 否则外层 [BlurredBar] 铺整块毛玻璃或回退纯色色带（API 26~30 自动降级）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilletTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    expandable: Boolean = true,
    largeTitle: String = title,
    subtitle: String = "",
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
    bandless: Boolean = false,
    contentScrolledSignal: (() -> Boolean)? = null,
) {
    // Material 样式：严格使用 Material 3 的 TopAppBar（64dp，surface 实色，无毛玻璃 / 大标题折叠）。
    if (LocalUiStyle.current.style == UiStyle.Material) {
        M3TopAppBar(
            title = {
                M3Text(
                    text = title,
                    style = M3MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
            },
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            colors = M3TopAppBarDefaults.topAppBarColors(
                containerColor = M3MaterialTheme.colorScheme.surface,
                scrolledContainerColor = M3MaterialTheme.colorScheme.surfaceContainer,
                titleContentColor = M3MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = M3MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = M3MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        return
    }
    val backdrop = LocalBarBackdrop.current
    val enableProgressiveBlur = LocalEnableProgressiveBlur.current
    val progressive = enableProgressiveBlur && backdrop != null && isRuntimeShaderSupported()
    val blurEnabled = LocalEnableBlur.current
    val surface = MiuixTheme.colorScheme.surface
    val band: Brush = when {
        bandless && !progressive -> SolidColor(Color.Transparent)
        bandless -> GlassTopAppBarDefaults.bandBrush(surface)
        !blurEnabled -> SolidColor(if (color.isSpecified) color else surface)
        progressive -> GlassTopAppBarDefaults.bandBrush(surface)
        color == Color.Transparent -> SolidColor(Color.Transparent)
        color.isSpecified -> GlassTopAppBarDefaults.bandBrush(color)
        else -> GlassTopAppBarDefaults.bandBrush(surface)
    }
    val scrollState = scrollBehavior?.state
    // 把「内容是否滚过顶部」收敛成 Boolean 派生状态：只有布尔值翻转才重组顶栏，
    // 避免滚动时每个滚动帧都因读取 collapsedFraction 而重组整个顶栏 / 玻璃层。
    val signalState = rememberUpdatedState(contentScrolledSignal)
    val contentScrolledState = remember(scrollState) {
        derivedStateOf {
            val signal = signalState.value
            if (signal != null) {
                signal()
            } else {
                val state = scrollState
                state != null && (state.collapsedFraction > 0f || state.overscrollOffset < -1f)
            }
        }
    }
    val contentScrolled = contentScrolledState.value
    val floating = progressive && contentScrolled
    CompositionLocalProvider(LocalBarGlassFloating provides floating) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = floating,
            modifier = modifier,
            expandable = expandable,
            progressiveBlur = progressive,
            backdrop = backdrop?.takeIf { progressive },
            largeTitle = largeTitle,
            subtitle = subtitle,
            scrollBehavior = scrollBehavior,
            bandBrush = band,
            bandOverhang = if (band is SolidColor) 0.dp else GlassTopAppBarDefaults.BandOverhang,
            alpha = if (progressive) 1f else 0f,
            stroke = if (progressive) GlassTopAppBarDefaults.buttonStroke() else null,
            buttonShadow = if (progressive) GlassShadows.Regular else null,
            defaultWindowInsetsPadding = defaultWindowInsetsPadding,
            navigationIcon = navigationIcon,
            actions = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MilletTopAppBarActionSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            },
            bottomContent = bottomContent,
        )
    }
}

/** 照搬 millet util/GlassBars.kt 的 [MilletSmallTopAppBar]：不可折叠小标题版（OOBE 引导页顶栏）。 */
@Composable
fun MilletSmallTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    subtitle: String = "",
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = true,
    contentScrolledSignal: () -> Boolean,
) = MilletTopAppBar(
    title = title,
    modifier = modifier,
    color = color,
    expandable = false,
    subtitle = subtitle,
    navigationIcon = navigationIcon,
    actions = actions,
    scrollBehavior = scrollBehavior,
    defaultWindowInsetsPadding = defaultWindowInsetsPadding,
    contentScrolledSignal = contentScrolledSignal,
)

/** 照搬 millet BarIconButton：顶栏玻璃圆形图标按钮（28dp 图标）。 */
@Composable
fun MilletBarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    if (LocalUiStyle.current.style == UiStyle.Material) {
        M3IconButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier,
            enabled = enabled,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (tint == MiuixTheme.colorScheme.onSurface) {
                    M3MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    tint
                },
                modifier = Modifier.size(24.dp),
            )
        }
        return
    }
    GlassIconButton(onClick = { if (enabled) onClick() }, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}

private val StatusTagShape = RoundedCornerShape(4.dp)
private val StatusTagDefaultPadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp)

/** 照搬 millet component/MiuixWidgets.kt 的 StatusTagMiuix：状态卡内的小徽标标签。 */
@Composable
fun StatusTagMiuix(
    label: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f),
    contentColor: Color = MiuixTheme.colorScheme.onPrimary,
    fontSize: TextUnit = 8.sp,
    paddingValues: PaddingValues = StatusTagDefaultPadding,
    borderColor: Color? = null,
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
            softWrap = false,
        )
    }
}
