package io.github.xinya28.Nh.ui.util

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.PopupPositionProvider as ComposePopupPositionProvider
import io.github.xinya28.Nh.ui.theme.LocalPopupMaterial
import io.github.xinya28.Nh.ui.theme.PopupMaterial
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.ListPopupColumn as MiuixListPopupColumn
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupVisuals
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.theme.MiuixTheme.isDynamicColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 纯色菜单与触发按钮之间的垂直间距。 */
private val MenuPopupGap = 6.dp

/** 纯色菜单面板距屏幕边缘的安全留白。 */
private val MenuPopupEdgeMargin = 12.dp

/** 纯色菜单面板的圆角，与 Miuix ListPopup 保持一致。 */
private val MenuPopupCornerRadius = 16.dp

/** 纯色菜单关闭淡出期间屏蔽二次点击。 */
private val LocalMenuInteractive = compositionLocalOf { true }

/**
 * 弹出菜单玻璃材质的着色层不透明度倍率。
 *
 * Miuix 默认的 popupViewGlass 叠了较高不透明度的白色 SoftLight/HardLight 层，
 * 配合 dynamicGlassMaterial 的 0.72 表面着色后偏「实」，背景透出很少。
 * 这里统一压低各着色层 alpha，只保留朦胧雾面与模糊，让背景透出来更通透。
 */
private const val MilletGlassLayerAlphaScale = 0.45f

/** 动态取色主题下玻璃表面着色（SrcOver 层）的不透明度，默认 0.72f 太实。 */
private const val MilletGlassDynamicTintAlpha = 0.42f

/** 压低单个着色层的不透明度，保留其混合模式（SoftLight/HardLight 等）与色相。 */
private fun GlassColorLayer.withAlphaScale(scale: Float): GlassColorLayer =
    copy(color = color.copy(alpha = color.alpha * scale))

/** 顶栏弹出菜单与设置下拉共用的通透玻璃材质参数。 */
@Composable
private fun rememberMilletGlassPopupVisuals(): GlassPopupVisuals {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val surfaceContainer = MiuixTheme.colorScheme.surfaceContainer
    val dynamicColor = isDynamicColor
    val material = remember(isDark, surfaceContainer, dynamicColor) {
        val base: GlassMaterial = GlassMaterials.popupViewGlass(isDark)
        val tintedThird = if (dynamicColor) {
            // 复刻库内 dynamicGlassMaterial：动态取色下用表面色 SrcOver 蒙层替换第三层，
            // 但不透明度从默认 0.72f 降到 0.42f，避免面板发白发实。
            GlassColorLayer(
                color = surfaceContainer.copy(alpha = MilletGlassDynamicTintAlpha),
                mode = GlassColorBlendMode.SrcOver,
            )
        } else {
            base.third!!.withAlphaScale(MilletGlassLayerAlphaScale)
        }
        base.copy(
            first = base.first!!.withAlphaScale(MilletGlassLayerAlphaScale),
            second = base.second!!.withAlphaScale(MilletGlassLayerAlphaScale),
            third = tintedThird,
        )
    }
    return GlassPopupDefaults.visuals(material = material)
}

/**
 * 顶栏按钮与其弹出菜单之间显式共享的锚点。
 *
 * 由 [rememberMenuAnchor] 创建，同时交给 [BarIconButton] 与其后的 [MilletListPopup]：
 * - 玻璃材质用它做「从按钮变形展开」的库内锚点；
 * - 纯色材质用它记录的窗口像素边界，把经典菜单面板对齐到按钮下缘。
 */
class MenuAnchor internal constructor(val glass: GlassPopupAnchor) {
    /** 按钮在窗口坐标系里的像素边界（纯色菜单定位用）。 */
    internal var bounds: Rect by mutableStateOf(Rect.Zero)

    /** 按钮当前的图标内容（玻璃菜单从按钮展开时的锚点内容）。 */
    internal var icon: @Composable () -> Unit by mutableStateOf({})
}

/** 创建一组「按钮 + 弹出菜单」共享的锚点。 */
@Composable
fun rememberMenuAnchor(): MenuAnchor {
    val glass = rememberGlassPopupAnchor()
    return remember(glass) { MenuAnchor(glass) }
}

/**
 * 弹出菜单：按 [LocalPopupMaterial] 分派玻璃菜单或经典纯色菜单。
 *
 * 调用方只需要提供 [anchor]，定位与收起行为由这里统一处理，不再依赖「紧跟在按钮之后调用」之类的约定。
 */
@Composable
fun MilletListPopup(
    show: Boolean,
    anchor: MenuAnchor,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when (LocalPopupMaterial.current) {
        PopupMaterial.Glass -> GlassListPopup(show, anchor, onDismissRequest, content)
        PopupMaterial.Solid -> SolidListPopup(show, anchor, onDismissRequest, content)
    }
}

/** 玻璃菜单：从触发按钮变形展开，收起时缩回按钮本身。 */
@Composable
private fun GlassListPopup(
    show: Boolean,
    anchor: MenuAnchor,
    onDismissRequest: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val mounted = remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) {
            mounted.value = true
        } else if (mounted.value) {
            // 留出收起弹簧动画时间后尽快卸载全屏拦截层，避免长期吞掉触摸。
            delay(480)
            mounted.value = false
        }
    }
    if (!mounted.value) return
    val popupBackdrop = LocalPopupMenuBackdrop.current
    // 挂载期间向根层申请整屏 backdrop 录制（收起动画结束卸载后自动释放）。
    PopupBackdropDemandEffect(popupBackdrop != null)
    // 玻璃弹窗是内联合成、按窗口坐标定位的，留在页面里会被顶栏、侧栏、底栏盖住，
    // 因此提升到根层 TopLayer 渲染。
    TopLayer {
        // 库的 updateTransition 首次组合即取目标值；先以关闭态挂载一帧，展开才会走动画。
        val entered = remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { entered.value = true }
        GlassTransformPopup(
            show = show && entered.value,
            onDismissRequest = { onDismissRequest?.invoke() },
            anchor = anchor.glass,
            backdrop = popupBackdrop,
            anchorContent = { anchor.icon() },
            visuals = rememberMilletGlassPopupVisuals(),
        ) {
            content()
        }
    }
}

/**
 * 纯色菜单：Miuix 风格的面板，带阴影与细边框区分卡片背景，用独立窗口（[Popup]）渲染。
 */
@Composable
private fun SolidListPopup(
    show: Boolean,
    anchor: MenuAnchor,
    onDismissRequest: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val mounted = remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) {
            mounted.value = true
        } else if (mounted.value) {
            // 留出收起淡出时间，结束后移除窗口。
            delay(200)
            mounted.value = false
        }
    }
    if (!mounted.value) return

    val density = LocalDensity.current
    val gapPx = with(density) { MenuPopupGap.roundToPx() }
    val edgeMarginPx = with(density) { MenuPopupEdgeMargin.roundToPx() }
    val positionProvider = remember(anchor, gapPx, edgeMarginPx) {
        AnchorWindowPositionProvider(anchor, gapPx, edgeMarginPx)
    }
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered.value = true }
    val fraction by animateFloatAsState(
        targetValue = if (show && entered.value) 1f else 0f,
        animationSpec = ListPopupDefaults.FractionAnimationSpec,
    )
    val alpha by animateFloatAsState(
        targetValue = if (show && entered.value) 1f else 0f,
        animationSpec = tween(durationMillis = if (show) 200 else 150),
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val panelShape = RoundedCornerShape(MenuPopupCornerRadius)

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = { onDismissRequest?.invoke() },
        properties = PopupProperties(focusable = show),
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    this.alpha = alpha
                    val scale = 0.15f + 0.85f * fraction
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(if (isRtl) 0f else 1f, 0f)
                }
                .shadow(
                    elevation = 10.dp,
                    shape = panelShape,
                    clip = false,
                )
                .clip(panelShape)
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .border(
                    width = 0.5.dp,
                    color = MiuixTheme.colorScheme.outline.copy(alpha = 0.28f),
                    shape = panelShape,
                ),
        ) {
            CompositionLocalProvider(LocalMenuInteractive provides show) {
                MiuixListPopupColumn { content() }
            }
        }
    }
}

/**
 * 纯色菜单定位：LTR 对齐按钮右缘下方，RTL 对齐按钮左缘下方，并保留屏幕边缘安全留白。
 */
private class AnchorWindowPositionProvider(
    private val anchor: MenuAnchor,
    private val gapPx: Int,
    private val edgeMarginPx: Int,
) : ComposePopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val bounds = anchor.bounds
        val hasBounds = bounds.width > 0f && bounds.height > 0f
        val rawX = if (layoutDirection == LayoutDirection.Rtl) {
            if (hasBounds) bounds.left.toInt() else anchorBounds.left
        } else {
            (if (hasBounds) bounds.right.toInt() else anchorBounds.right) - popupContentSize.width
        }
        val rawY = (if (hasBounds) bounds.bottom.toInt() else anchorBounds.bottom) + gapPx
        val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val maxY = (windowSize.height - popupContentSize.height - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        return IntOffset(
            x = rawX.coerceIn(edgeMarginPx.coerceAtMost(maxX), maxX),
            y = rawY.coerceIn(edgeMarginPx.coerceAtMost(maxY), maxY),
        )
    }
}

/**
 * 玻璃下拉设置项：行本身由 Miuix [BasicComponent] 绘制，展开后的玻璃面板通过 [TopLayer]
 * 提升到根层 [TopLayerHost] 渲染。
 *
 * 不能直接复用库的 `GlassDropdownPreference`：它用 `PopupLayout` 渲染在当前 Scaffold 的
 * overlay 内（仍在页面的 `layerBackdrop` 捕获范围内），面板会被录进自己采样的 backdrop 层，
 * 导致玻璃自采样后整体透明。这里把 `GlassDropdownPopup` 放到 [TopLayer]，位于捕获层之外，
 * 并用 [LocalPopupMenuBackdrop] 作为采样源。
 */
@Composable
fun MilletGlassDropdownPreference(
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
    var expanded by remember { mutableStateOf(false) }
    val mounted = remember { mutableStateOf(false) }
    var rowBounds by remember { mutableStateOf(Rect.Zero) }
    val actualEnabled = enabled && items.isNotEmpty()
    val hapticFeedback = LocalHapticFeedback.current
    val selectedValue = items.getOrNull(selectedIndex).orEmpty()
    val actionColor = if (actualEnabled) {
        MiuixTheme.colorScheme.onSurfaceVariantActions
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    }

    LaunchedEffect(actualEnabled) {
        if (!actualEnabled) expanded = false
    }

    BasicComponent(
        modifier = modifier.onGloballyPositioned { rowBounds = it.boundsInWindow() },
        title = title,
        summary = summary,
        startAction = startAction,
        bottomAction = bottomAction,
        insideMargin = insideMargin,
        endActions = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectedValue.isNotEmpty()) {
                    Text(
                        text = selectedValue,
                        modifier = Modifier.padding(end = 8.dp).weight(1f, fill = false),
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = actionColor,
                        textAlign = TextAlign.End,
                    )
                }
                DropdownArrowEndAction(actionColor = actionColor)
            }
        },
        onClick = {
            val next = !expanded
            expanded = next
            if (next) {
                mounted.value = true
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        },
        role = Role.DropdownList,
        holdDownState = mounted.value,
        enabled = actualEnabled,
    )

    if (!mounted.value) return
    val show = expanded && actualEnabled
    LaunchedEffect(show) {
        if (!show) {
            // 留出收起动画时间后卸载 TopLayer 覆盖层，避免长期吞掉触摸。
            delay(480)
            mounted.value = false
        }
    }
    val popupBackdrop = LocalPopupMenuBackdrop.current
    PopupBackdropDemandEffect(popupBackdrop != null)
    TopLayer {
        // 等行完成首次布局拿到窗口坐标后再挂载面板，避免动画从 (0,0) 起跳。
        if (show && rowBounds == Rect.Zero) return@TopLayer
        GlassDropdownPopup(
            show = show,
            onDismissRequest = { expanded = false },
            anchorBounds = rowBounds,
            backdrop = popupBackdrop,
            visuals = rememberMilletGlassPopupVisuals(),
        ) {
            items.forEachIndexed { index, item ->
                key(index) {
                    GlassPopupItem(
                        text = item,
                        selected = index == selectedIndex,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            onSelectedIndexChange(index)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

/** 菜单项：玻璃材质走库的玻璃菜单项，纯色材质走经典 Dropdown 项。 */
@Composable
fun MilletMenuItem(
    text: String,
    isSelected: Boolean = false,
    optionSize: Int = 1,
    index: Int = 0,
    onSelectedIndexChange: (Int) -> Unit,
) {
    val interactive = LocalMenuInteractive.current
    val guardedOnSelect: (Int) -> Unit = { idx ->
        if (interactive) onSelectedIndexChange(idx)
    }
    when (LocalPopupMaterial.current) {
        PopupMaterial.Glass -> GlassPopupItem(
            text = text,
            selected = isSelected,
            onClick = { guardedOnSelect(index) },
        )
        PopupMaterial.Solid -> DropdownImpl(
            text = text,
            optionSize = optionSize,
            isSelected = isSelected,
            index = index,
            onSelectedIndexChange = guardedOnSelect,
        )
    }
}
