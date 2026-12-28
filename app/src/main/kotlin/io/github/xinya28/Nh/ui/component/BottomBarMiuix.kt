package io.github.xinya28.Nh.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.milletMiuixBlurEffect
import io.github.xinya28.Nh.ui.theme.LocalFloatingBottomBarStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailState
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState

import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import androidx.compose.foundation.layout.offset

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val animatePageChanges: Boolean = true,
    private val onBeforeNavigate: (suspend () -> Unit)? = null,
    private val crossPageTransition: (suspend (from: Int, to: Int, jump: suspend () -> Unit) -> Unit)? = null,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                onBeforeNavigate?.invoke()
                val from = pagerState.currentPage
                // 跨多个 Tab（距离 > 1）只做出发页/目标页两页横向滑动过渡，不滑过、不绘制任何中间页，
                // 省去中间页逐帧 measure/layout/draw、背景录制与副作用激活；
                // 相邻 Tab（距离 ≤ 1）仍保留弹簧滑动。
                if (!animatePageChanges) {
                    pagerState.scrollToPage(targetIndex)
                } else if (kotlin.math.abs(targetIndex - from) > 1) {
                    val jump: suspend () -> Unit = { pagerState.scrollToPage(targetIndex) }
                    val transition = crossPageTransition
                    if (transition != null) {
                        transition(from, targetIndex, jump)
                    } else {
                        jump()
                    }
                } else {
                    pagerState.springAnimateToPage(targetIndex)
                }
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun syncPage() {
        // A cancelled navigation can leave isNavigating stuck true, after which every
        // sync is ignored and the rail keeps highlighting the previous tab forever.
        // If the pager already sits on the target page the navigation did finish: clear it.
        if (isNavigating && pagerState.currentPage == selectedPage) {
            isNavigating = false
        }
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }

    /** 当可见 Tab 列表动态增删导致页序重排时，取消进行中的翻页任务并立即对齐当前页下标。 */
    fun cancelAndSyncPage() {
        navJob?.cancel()
        navJob = null
        isNavigating = false
        if (selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    animatePageChanges: Boolean = true,
    onBeforeNavigate: (suspend () -> Unit)? = null,
    crossPageTransition: (suspend (from: Int, to: Int, jump: suspend () -> Unit) -> Unit)? = null,
): MainPagerState {
    return remember(pagerState, coroutineScope, animatePageChanges, onBeforeNavigate, crossPageTransition) {
        MainPagerState(
            pagerState = pagerState,
            coroutineScope = coroutineScope,
            animatePageChanges = animatePageChanges,
            onBeforeNavigate = onBeforeNavigate,
            crossPageTransition = crossPageTransition,
        )
    }
}

enum class BottomBarDestination(
    val iconOutline: ImageVector,
    val iconFill: ImageVector,
) {
    Home(
        MiuixIcons.Symbol.Desktop.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.HomeScreen.toImageVector(weight = SymbolWeights.Max),
    ),
    Components(
        MiuixIcons.Symbol.GridView.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.GridView.toImageVector(weight = SymbolWeights.Max),
    ),
    Schedule(
        MiuixIcons.Symbol.BookCourseSchedule.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.BookCourseSchedule.toImageVector(weight = SymbolWeights.Max),
    ),
    Settings(
        MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Max),
    );

    val label: String
        get() = AppStrings.get(
            when (this) {
                Home -> R.string.stg_tab_home
                Components -> R.string.main_tab_components
                Schedule -> R.string.main_tab_schedule
                Settings -> R.string.main_tab_settings
            }
        )

    fun icon(selected: Boolean): ImageVector = if (selected) iconFill else iconOutline

    companion object {
        /** Nh 主界面固定 4 个主 Tab：主页 / 组件 / 课程表 / 设置。 */
        fun visible(): List<BottomBarDestination> = entries.toList()

        fun resolvePageIndex(
            destinations: List<BottomBarDestination>,
            activeDestination: BottomBarDestination,
        ): Int = destinations.indexOf(activeDestination).let { if (it >= 0) it else 0 }
    }
}

/**
 * XMillet 底部导航栏（复刻 KernelSU BottomBarMiuix）：
 * - 悬浮模式：iOS 液态玻璃悬浮底栏 (FloatingBottomBar)，宽度随 Tab 数自适应；
 * - 经典模式：全宽 NavigationBar，始终为不透明底色，不参与背景模糊。
 * - 经典模式：全宽 NavigationBar；开启背景模糊时整块 textureBlur(surface 0.8)，与 miuix example 一致。
 */
@Composable
fun BoxScope.BottomBarMiuix(
    mainState: MainPagerState,
    blurBackdrop: LayerBackdrop?,
    backdrop: Backdrop,
    destinations: List<BottomBarDestination> = BottomBarDestination.entries,
    modifier: Modifier = Modifier,
) {
    val enableBlur = LocalEnableBlur.current
    val floatingBottomBarStyle = LocalFloatingBottomBarStyle.current

    val items = remember(destinations) {
        destinations.map { destination ->
            NavigationItem(
                label = destination.label,
                icon = destination.icon(false),
            )
        }
    }
    // 5 个 Tab 时收窄：5×60 + 8 + 2×16 = 340dp，紧凑屏 (360dp) 也有余量且不挤压文字；4 个 Tab 保持原尺寸
    val dense = items.size >= 5
    val itemMinWidth = if (dense) 60.dp else 68.dp
    val sideMargin = if (dense) 16.dp else 28.dp
    val safeSelectedIndex = mainState.selectedPage.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    when (floatingBottomBarStyle) {
        0 -> {
            val barColor = colorScheme.surface
            Box(
                modifier = modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(barColor)
                    // 吞掉底栏空白处的点击，避免穿透到下方列表
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                NavigationBar(color = barColor) {
                    destinations.forEachIndexed { index, destination ->
                        NavigationBarItem(
                            selected = safeSelectedIndex == index,
                            onClick = { mainState.animateToPage(index) },
                            icon = destination.icon(safeSelectedIndex == index),
                            label = destination.label,
                        )
                    }
                }
            }
        }

        1 -> {
            // 同 miuix example 的 Glass 悬浮底栏：GlassNavigationBar 自带液态玻璃材质、描边、阴影与底部 insets
            // 列表项身份保持稳定：GlassNavigationBar 内部以 key(item) 复用条目，
            // 若随 selectedIndex 替换 icon 会让旧/新选中项整块销毁重建，切 Tab 首帧重组骤增。
            // 这里 icon 固定描边样式，选中填充图标由稳定 item 的 badge 槽原位叠加绘制
            // （BadgedBox 对 25dp 内容定位为 +13dp/-11dp，这里反向偏移回图标原点）。
            val glassLabels = remember(destinations) { destinations.map { it.label } }
            val glassItems = remember(destinations, glassLabels, mainState) {
                destinations.mapIndexed { index, destination ->
                    val outline = destination.icon(false)
                    val fill = destination.icon(true)
                    GlassNavigationItem(
                        icon = outline,
                        label = glassLabels[index],
                        badge = {
                            val selected = mainState.selectedPage == index
                            Box(modifier = Modifier.size(25.dp)) {
                                if (selected) {
                                    val tint = if (MiuixTheme.isDynamicColor) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onBackground
                                    }
                                    Icon(
                                        imageVector = fill,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier
                                            .size(25.dp)
                                            .offset(x = (-13).dp, y = 11.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
            Box(
                modifier = modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                GlassNavigationBar(
                    items = glassItems,
                    selectedIndex = safeSelectedIndex,
                    onSelect = { mainState.animateToPage(it) },
                    // 统一模糊开关：关闭背景模糊时不再采样背景，玻璃底栏回退为纯色底
                    backdrop = if (enableBlur && isRuntimeShaderSupported()) backdrop else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                )
            }
        }

        else -> {
            val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                24.dp

            FloatingBottomBar(
                modifier = modifier
                    .align(Alignment.BottomCenter)
                    .pointerInput(Unit) {
                        detectTapGestures { }
                    }
                    .padding(start = sideMargin, end = sideMargin, bottom = bottomPadding),
                selectedIndex = safeSelectedIndex,
                onSelected = { mainState.animateToPage(it) },
                backdrop = backdrop,
                tabsCount = items.size,
                isBlurEnabled = enableBlur && isRuntimeShaderSupported(),
                liquidGlass = enableBlur && isRuntimeShaderSupported(),
            ) { activateTab ->
                items.forEachIndexed { index, item ->
                    val destination = destinations[index]
                    FloatingBottomBarItem(
                        selected = safeSelectedIndex == index,
                        onClick = { activateTab(index) },
                        modifier = Modifier.defaultMinSize(minWidth = itemMinWidth)
                    ) {
                        Icon(
                            imageVector = destination.icon(safeSelectedIndex == index),
                            contentDescription = destination.label,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = destination.label,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 宽屏侧栏：平板/横屏手机上替代 [BottomBarMiuix] 的左侧导航栏。
 *
 * 材质跟随「悬浮底栏」设置，不另设开关：
 * - 关闭（经典）→ basic 的 [NavigationRail]，实底 + 分隔线；
 * - Miuix 玻璃 / iOS 液态玻璃 → [GlassNavigationRail]，折叠胶囊与展开面板之间 morph，
 *   并在「背景模糊」打开时采样页面背景。
 *
 * 展开/收起由外部持有的 [state] 驱动：rail 内部用同一个弹簧进度同时插值宽度与条目形变，
 * 外层也从它的 `isExpanded` 取让位进度，二者落在同一条时间线上。
 *
 * @param state 侧栏开合状态；展开态下侧栏自带收起按钮，不再额外叠一个。
 */
@Composable
fun MiuixBasicNavigationRail(
    mainState: MainPagerState,
    destinations: List<BottomBarDestination>,
    state: NavigationRailState,
    modifier: Modifier = Modifier,
    // 模糊关闭时的侧栏底色：略带透明，让切换 tab 时从侧栏下方滑过的内容透出来
    // （玻璃组件在 backdrop == null 时会退回不透明 surfaceContainer，透不出来）。
    containerColor: Color = Color.Unspecified,
    // 高斯模糊：整列套 textureBlur，页面内容被模糊后透出；
    // 为 null 时不绘制（关闭模糊，或渐进式改走玻璃侧栏）。
    blurBackdrop: LayerBackdrop? = null,
) {
    if (destinations.isEmpty()) return
    // Rail selection follows the pager's real settled page so an interrupted navigation cannot freeze it.
    val safeSelectedIndex = mainState.selectedPage.coerceIn(0, destinations.size - 1)
    // 实底侧栏：占一列、自带分隔线，展开/收起由外部状态驱动
    NavigationRail(
        modifier = if (blurBackdrop != null) {
            modifier.then(
                Modifier.milletMiuixBlurEffect(
                    backdrop = blurBackdrop,
                    enabled = true,
                    blurRadius = 25f,
                    shape = RectangleShape,
                )
            )
        } else {
            modifier
        },
        state = state,
        // 上游内置展开/收起按钮的无障碍文案是英文，这里按界面语言覆盖。
        expandContentDescription = stringResource(R.string.stg_expand_sidebar),
        collapseContentDescription = stringResource(R.string.stg_collapse_sidebar),
        color = if (blurBackdrop != null) {
            Color.Transparent
        } else if (containerColor == Color.Unspecified) {
            colorScheme.surfaceContainer.copy(alpha = 0.88f)
        } else {
            containerColor
        },
    ) {
        destinations.forEachIndexed { index, destination ->
            // miuix 的 NavigationRailItem 用 rememberVectorPainter 缓存图标，只替换 ImageVector 时
            // 绘制不会失效（选中项会一直停在首次组合时的图标上）。用选中态作 key 强制重建该行。
            androidx.compose.runtime.key(index, safeSelectedIndex == index) {
                NavigationRailItem(
                    selected = safeSelectedIndex == index,
                    onClick = { mainState.animateToPage(index) },
                    icon = destination.icon(safeSelectedIndex == index),
                    label = destination.label,
                )
            }
        }
    }
}

/**
 * 玻璃侧栏：作为覆盖层叠在页面之上，折叠后变成顶部居中的胶囊，由 [state] 的
 * progress 驱动页面让位（页面侧在布局阶段读取，避免逐帧重组）。
 */
@Composable
fun MiuixGlassNavigationRail(
    mainState: MainPagerState,
    backdrop: LayerBackdrop?,
    destinations: List<BottomBarDestination>,
    state: GlassNavigationRailState,
    modifier: Modifier = Modifier,
) {
    if (destinations.isEmpty()) return
    val enableBlur = LocalEnableBlur.current
    // Rail selection follows the pager's real settled page so an interrupted navigation cannot freeze it.
    val safeSelectedIndex = mainState.selectedPage.coerceIn(0, destinations.size - 1)
    // 与底栏一致：只有开启背景模糊且设备支持 RuntimeShader 时才采样，否则玻璃退化为纯色底
    val sampleBackdrop = if (enableBlur && isRuntimeShaderSupported()) backdrop else null
    // Rebuilt on every recomposition on purpose: memoizing the list on
    // (destinations, selectedIndex) left the fill/outline icons stale on some devices.
    val glassItems = destinations.mapIndexed { index, destination ->
        GlassNavigationItem(
            icon = destination.icon(safeSelectedIndex == index),
            label = destination.label,
        )
    }
    // 库内每个 item 用 rememberVectorPainter(item.icon) 缓存绘制，仅替换 ImageVector 不会失效；
    // 以选中索引为 key 重建整个 rail，保证选中/未选中的填充图标真正重绘。
    androidx.compose.runtime.key(safeSelectedIndex) {
    GlassNavigationRail(
        items = glassItems,
        selectedIndex = safeSelectedIndex,
        onSelect = { mainState.animateToPage(it) },
        backdrop = sampleBackdrop,
        state = state,
        modifier = modifier,
        expandedWidth = GlassNavigationRailDefaults.ExpandedWidth,
        // 与底栏一致：选中项用 primary 上色。库默认在非动态色下取 onSurface，
        // 选中与未选中只差字重，肉眼几乎看不出变化。
        selectedColor = colorScheme.primary,
    )
    }
}
