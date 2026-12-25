package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.material3.NavigationBar as M3NavigationBar
import androidx.compose.material3.NavigationBarItem as M3NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults as M3NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail as M3NavigationRail
import androidx.compose.material3.NavigationRailItem as M3NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults as M3NavigationRailItemDefaults
import androidx.compose.material3.Text as M3Text
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.springAnimateToPage

/**
 * 照搬 millet component/BottomBarMiuix.kt 的 [MainPagerState] 与底栏目的地定义。
 * 4 个主 Tab：主页 / 课表 / 校园卡 / 电费；图标按选中态切换细线 / 实心字重。
 */
enum class MilletTab(
    val label: String,
    val iconOutline: ImageVector,
    val iconFill: ImageVector,
) {
    Home(
        "主页",
        MiuixIcons.Symbol.Desktop.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.HomeScreen.toImageVector(weight = SymbolWeights.Max),
    ),
    Schedule(
        "课表",
        MiuixIcons.Symbol.BookCourseSchedule.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.BookCourseSchedule.toImageVector(weight = SymbolWeights.Max),
    ),
    CampusCard(
        "校园卡",
        MiuixIcons.Symbol.BankCard.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.Wallet.toImageVector(weight = SymbolWeights.Max),
    ),
    Electricity(
        "电费",
        MiuixIcons.Symbol.Power.toImageVector(weight = SymbolWeights.Regular),
        MiuixIcons.Symbol.Power.toImageVector(weight = SymbolWeights.Max),
    );

    fun icon(selected: Boolean): ImageVector = if (selected) iconFill else iconOutline
}

class MilletPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val animatePageChanges: Boolean = true,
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
                if (animatePageChanges) pagerState.springAnimateToPage(targetIndex)
                else pagerState.scrollToPage(targetIndex)
            } finally {
                if (navJob === myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) selectedPage = pagerState.currentPage
                }
            }
        }
    }

    fun syncPage() {
        if (isNavigating && pagerState.currentPage == selectedPage) isNavigating = false
        if (!isNavigating && selectedPage != pagerState.currentPage) selectedPage = pagerState.currentPage
    }
}

@Composable
fun rememberMilletPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    animatePageChanges: Boolean = true,
): MilletPagerState = remember(pagerState, coroutineScope, animatePageChanges) {
    MilletPagerState(pagerState, coroutineScope, animatePageChanges)
}

/**
 * 照搬 millet BottomBarMiuix 默认档（浮动底栏 = Miuix 风格，GlassNavigationBar 液态玻璃胶囊）：
 * 始终用 GlassNavigationBar 渲染；背景模糊开启且设备支持 RuntimeShader 时采样页面内容做玻璃，
 * 否则 backdrop 传 null 退回纯色玻璃底。底栏为覆盖层（与 millet 一致，内容在其下方滚动）。
 */
@Composable
fun BoxScope.MilletBottomBar(
    mainState: MilletPagerState,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
    destinations: List<MilletTab> = MilletTab.entries,
) {
    // Material 样式：严格使用 Material 3 NavigationBar（80dp、surfaceContainer、胶囊指示器、无玻璃 / 无模糊）。
    if (LocalUiStyle.current.style == UiStyle.Material) {
        val safe = mainState.selectedPage.coerceIn(0, (destinations.size - 1).coerceAtLeast(0))
        Box(
            modifier = modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            MaterialNavigationBar(
                destinations = destinations,
                selected = safe,
                onSelect = { mainState.animateToPage(it) },
            )
        }
        return
    }
    val enableBlur = LocalEnableBlur.current
    val safeSelected = mainState.selectedPage.coerceIn(0, (destinations.size - 1).coerceAtLeast(0))
    // labels 按 destinations 记住，避免每次重组都新建 List 导致下面的 remember 失效、图标每次重建
    val labels = remember(destinations) { destinations.map { it.label } }
    val glassItems = remember(destinations, safeSelected, labels) {
        destinations.mapIndexed { index, tab ->
            GlassNavigationItem(
                icon = tab.icon(safeSelected == index),
                label = labels[index],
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
            selectedIndex = safeSelected,
            onSelect = { mainState.animateToPage(it) },
            backdrop = if (enableBlur && isRuntimeShaderSupported()) backdrop else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        )
    }
}

/**
 * 宽屏侧栏（照搬 millet BottomBarMiuix.kt 的 MiuixBasicNavigationRail / MiuixGlassNavigationRail）：
 * 平板 / 横屏手机（宽度 ≥ 600dp）替代悬浮底栏；材质跟随 Miuix 玻璃语义（背景模糊开启时采样页面）。
 */
@Composable
fun MiuixGlassNavigationRail(
    mainState: MilletPagerState,
    backdrop: LayerBackdrop?,
    destinations: List<MilletTab> = MilletTab.entries,
    state: GlassNavigationRailState,
    modifier: Modifier = Modifier,
) {
    if (destinations.isEmpty()) return
    // Material 样式：使用 Material 3 NavigationRail（80dp、surfaceContainer 实色、无玻璃）。
    if (LocalUiStyle.current.style == UiStyle.Material) {
        val safe = mainState.selectedPage.coerceIn(0, destinations.size - 1)
        M3NavigationRail(
            modifier = modifier,
            containerColor = M3MaterialTheme.colorScheme.surfaceContainer,
        ) {
            destinations.forEachIndexed { index, tab ->
                M3NavigationRailItem(
                    selected = safe == index,
                    onClick = { mainState.animateToPage(index) },
                    icon = {
                        Icon(
                            imageVector = tab.icon(safe == index),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    label = {
                        M3Text(
                            text = tab.label,
                            style = M3MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = M3NavigationRailItemDefaults.colors(
                        selectedIconColor = M3MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedTextColor = M3MaterialTheme.colorScheme.onSurface,
                        indicatorColor = M3MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = M3MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = M3MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
        return
    }
    val enableBlur = LocalEnableBlur.current
    val colorScheme = MiuixTheme.colorScheme
    val safeSelected = mainState.selectedPage.coerceIn(0, destinations.size - 1)
    val sampleBackdrop = if (enableBlur && isRuntimeShaderSupported()) backdrop else null
    val glassItems = destinations.mapIndexed { index, tab ->
        GlassNavigationItem(
            icon = tab.icon(safeSelected == index),
            label = tab.label,
        )
    }
    // 库内 item 用 rememberVectorPainter 缓存绘制，以选中索引为 key 重建保证图标重绘
    androidx.compose.runtime.key(safeSelected) {
        GlassNavigationRail(
            items = glassItems,
            selectedIndex = safeSelected,
            onSelect = { mainState.animateToPage(it) },
            backdrop = sampleBackdrop,
            state = state,
            modifier = modifier,
            expandedWidth = GlassNavigationRailDefaults.ExpandedWidth,
            selectedColor = colorScheme.primary,
        )
    }
}

@Composable
fun MiuixBasicNavigationRail(
    mainState: MilletPagerState,
    destinations: List<MilletTab> = MilletTab.entries,
    state: NavigationRailState,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    blurBackdrop: LayerBackdrop? = null,
) {
    if (destinations.isEmpty()) return
    val colorScheme = MiuixTheme.colorScheme
    val safeSelected = mainState.selectedPage.coerceIn(0, destinations.size - 1)
    NavigationRail(
        modifier = if (blurBackdrop != null) {
            modifier.milletMiuixBlurEffect(
                backdrop = blurBackdrop,
                enabled = true,
                blurRadius = 25f,
                shape = RectangleShape,
            )
        } else modifier,
        state = state,
        expandContentDescription = "展开侧栏",
        collapseContentDescription = "收起侧栏",
        color = when {
            blurBackdrop != null -> Color.Transparent
            containerColor == Color.Unspecified -> colorScheme.surfaceContainer.copy(alpha = 0.88f)
            else -> containerColor
        },
    ) {
        destinations.forEachIndexed { index, tab ->
            androidx.compose.runtime.key(index, safeSelected == index) {
                NavigationRailItem(
                    selected = safeSelected == index,
                    onClick = { mainState.animateToPage(index) },
                    icon = tab.icon(safeSelected == index),
                    label = tab.label,
                )
            }
        }
    }
}

/** 经典实底底栏（玻璃底栏不可用时的降级，等价 millet BottomBarMiuix 档位 0）。 */
@Composable
fun BoxScope.MilletClassicBottomBar(
    mainState: MilletPagerState,
    modifier: Modifier = Modifier,
    destinations: List<MilletTab> = MilletTab.entries,
) {
    val barColor = MiuixTheme.colorScheme.surface
    val safeSelected = mainState.selectedPage.coerceIn(0, (destinations.size - 1).coerceAtLeast(0))
    Box(
        modifier = modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(barColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        NavigationBar(color = barColor) {
            destinations.forEachIndexed { index, tab ->
                NavigationBarItem(
                    selected = safeSelected == index,
                    onClick = { mainState.animateToPage(index) },
                    icon = tab.icon(safeSelected == index),
                    label = tab.label,
                )
            }
        }
    }
}

/** Material 3 底部导航栏：标准 80dp NavigationBar，胶囊指示器 + labelMedium 始终显示。 */
@Composable
private fun MaterialNavigationBar(
    destinations: List<MilletTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = M3MaterialTheme.colorScheme
    M3NavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = scheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        destinations.forEachIndexed { index, tab ->
            M3NavigationBarItem(
                selected = selected == index,
                onClick = { onSelect(index) },
                icon = {
                    Icon(
                        imageVector = tab.icon(selected == index),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                },
                label = {
                    M3Text(
                        text = tab.label,
                        style = M3MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                },
                colors = M3NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.onSecondaryContainer,
                    selectedTextColor = scheme.onSurface,
                    indicatorColor = scheme.secondaryContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
    }
}
