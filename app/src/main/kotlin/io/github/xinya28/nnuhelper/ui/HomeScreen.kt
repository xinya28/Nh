package io.github.xinya28.nnuhelper.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletBottomBar
import io.github.xinya28.nnuhelper.ui.components.MiuixGlassNavigationRail
import io.github.xinya28.nnuhelper.ui.components.MilletTab
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.components.MilletPagerState
import io.github.xinya28.nnuhelper.ui.components.rememberMilletPagerState
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.screens.AboutScreen
import io.github.xinya28.nnuhelper.ui.screens.AccountScreen
import io.github.xinya28.nnuhelper.ui.screens.ApiSettingsScreen
import io.github.xinya28.nnuhelper.ui.screens.AppearanceScreen
import io.github.xinya28.nnuhelper.ui.screens.CampusCardScreen
import io.github.xinya28.nnuhelper.ui.screens.DebugScreen
import io.github.xinya28.nnuhelper.ui.screens.DashboardScreen
import io.github.xinya28.nnuhelper.ui.screens.ElectricityScreen
import io.github.xinya28.nnuhelper.ui.screens.NotificationSettingsScreen
import io.github.xinya28.nnuhelper.ui.screens.OtherSettingsScreen
import io.github.xinya28.nnuhelper.ui.screens.PrivacyPermissionsScreen
import io.github.xinya28.nnuhelper.ui.screens.ScheduleScreen
import io.github.xinya28.nnuhelper.ui.screens.SettingsScreen
import io.github.xinya28.nnuhelper.ui.screens.VpnScreen
import io.github.xinya28.nnuhelper.ui.screens.WaterCodeScreen
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec

/** 页面路由：照 KernelSU Miuix 版 navigation3/Route 的 NavKey data object 写法。 */
private sealed interface HomeRoute : NavKey {
    data object Home : HomeRoute
    data object Settings : HomeRoute
    data object Account : HomeRoute
    data object Notifications : HomeRoute
    data object Privacy : HomeRoute
    data object Other : HomeRoute
    data object Water : HomeRoute
    data object Appearance : HomeRoute
    data object Vpn : HomeRoute
    data object Api : HomeRoute
    data object About : HomeRoute
    data object Debug : HomeRoute
}

private fun HomeRoute.key(): String = when (this) {
    HomeRoute.Home -> "home"
    HomeRoute.Settings -> "settings"
    HomeRoute.Account -> "account"
    HomeRoute.Notifications -> "notifications"
    HomeRoute.Privacy -> "privacy"
    HomeRoute.Other -> "other"
    HomeRoute.Water -> "water"
    HomeRoute.Appearance -> "appearance"
    HomeRoute.Vpn -> "vpn"
    HomeRoute.Api -> "api"
    HomeRoute.About -> "about"
    HomeRoute.Debug -> "debug"
}

private fun homeRouteOf(key: String): HomeRoute = when (key) {
    "settings" -> HomeRoute.Settings
    "account" -> HomeRoute.Account
    "notifications" -> HomeRoute.Notifications
    "privacy" -> HomeRoute.Privacy
    "other" -> HomeRoute.Other
    "water" -> HomeRoute.Water
    "appearance" -> HomeRoute.Appearance
    "vpn" -> HomeRoute.Vpn
    "api" -> HomeRoute.Api
    "about" -> HomeRoute.About
    "debug" -> HomeRoute.Debug
    else -> HomeRoute.Home
}

private val HomeBackStackSaver = listSaver<SnapshotStateList<NavKey>, String>(
    save = { stack -> stack.map { (it as HomeRoute).key() } },
    restore = { keys -> keys.map { homeRouteOf(it) as NavKey }.toMutableStateList() },
)

/**
 * 首页外壳（照搬 millet MainPage.kt + BottomBarMiuix）：
 * - 主 Tab 4 页 HorizontalPager（主页 / 课表 / 校园卡 / 电费）
 * - 顶栏 BlurredBar + MilletTopAppBar 渐进模糊
 * - 底栏 MilletBottomBar（GlassNavigationBar 悬浮玻璃胶囊，覆盖在内容之上，页面底部留出 96dp）
 * - 二级页 NavDisplay + NavTransitions.MiuixDefault
 */
@Composable
fun HomeScreen(
    state: AppState,
    onReplayOnboarding: () -> Unit,
) {
    val backStack = rememberSaveable(saver = HomeBackStackSaver) {
        mutableStateListOf<NavKey>(HomeRoute.Home)
    }

    fun push(route: HomeRoute) {
        if (route !in backStack) backStack.add(route)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun popToHome() {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    var tabRequest by remember { mutableStateOf<Int?>(null) }
    val materialShell = LocalUiStyle.current.style == UiStyle.Material
    val navCornerRadius = rememberNavSystemCornerRadius()

    NavDisplay(
        backStack = backStack,
        modifier = Modifier.fillMaxSize(),
        onBack = { pop() },
        // Material 样式：不使用 Miuix 的圆角裁切 / 压暗效果（Material 转场不压暗背景）。
        effects = if (materialShell) NavDisplayEffects.None else NavDisplayEffects(cornerClipRadius = navCornerRadius),
    ) {
        entry<HomeRoute.Home> {
            HomeTabs(
                state = state,
                tabRequest = tabRequest,
                onTabRequestConsumed = { tabRequest = null },
                onOpenSettings = { push(HomeRoute.Settings) },
                onOpenApi = { push(HomeRoute.Api) },
                onOpenWater = { push(HomeRoute.Water) },
            )
        }

        entry<HomeRoute.Settings>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            SettingsScreen(
                state = state,
                onBack = { pop() },
                onOpenAccount = { push(HomeRoute.Account) },
                onOpenAppearance = { push(HomeRoute.Appearance) },
                onOpenNotifications = { push(HomeRoute.Notifications) },
                onOpenPrivacy = { push(HomeRoute.Privacy) },
                onOpenOther = { push(HomeRoute.Other) },
                onOpenAbout = { push(HomeRoute.About) },
                onOpenDebug = { push(HomeRoute.Debug) },
                onReplayOnboarding = {
                    popToHome()
                    onReplayOnboarding()
                },
            )
        }

        entry<HomeRoute.Account>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            AccountScreen(
                state = state,
                onBack = { pop() },
                onReplayOnboarding = {
                    popToHome()
                    onReplayOnboarding()
                },
            )
        }

        entry<HomeRoute.Notifications>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            NotificationSettingsScreen(state = state, onBack = { pop() })
        }

        entry<HomeRoute.Privacy>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            PrivacyPermissionsScreen(onBack = { pop() })
        }

        entry<HomeRoute.Other>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            OtherSettingsScreen(
                onBack = { pop() },
                onOpenApi = { push(HomeRoute.Api) },
                onOpenVpn = { push(HomeRoute.Vpn) },
                onReplayOnboarding = {
                    popToHome()
                    onReplayOnboarding()
                },
            )
        }

        entry<HomeRoute.About>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            AboutScreen(onBack = { pop() })
        }

        entry<HomeRoute.Debug>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            DebugScreen(onBack = { pop() })
        }

        entry<HomeRoute.Appearance>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            AppearanceScreen(state = state, onBack = { pop() })
        }

        entry<HomeRoute.Vpn>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            VpnScreen(state = state, onBack = { pop() })
        }

        entry<HomeRoute.Api>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            ApiSettingsScreen(onBack = { pop() })
        }

        entry<HomeRoute.Water>(swipeDismiss = NavSwipeDirection.LeftToRight) {
            WaterCodeScreen(
                onBack = { pop() },
                onOpenCampusCard = {
                    tabRequest = 2
                    pop()
                },
            )
        }
    }
}

@Composable
private fun HomeTabs(
    state: AppState,
    tabRequest: Int? = null,
    onTabRequestConsumed: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenWater: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { MilletTab.entries.size })
    val scope = rememberCoroutineScope()
    val mainState = rememberMilletPagerState(pagerState, scope)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { mainState.syncPage() }
    }
    LaunchedEffect(tabRequest) {
        if (tabRequest != null && tabRequest in MilletTab.entries.indices) {
            pagerState.scrollToPage(tabRequest)
            mainState.syncPage()
            onTabRequestConsumed()
        }
    }
    val materialStyle = LocalUiStyle.current.style == UiStyle.Material
    // 每个主 Tab 页独立的滚动行为：Miuix 顶栏属于各页自身（位于 Pager 页面层内，随页面滑动），
    // 不能共用同一份 ScrollBehavior（否则一页滚动折叠后切到新页标题状态错乱、内容与标题重叠）。
    val homeScrollBehavior = MiuixScrollBehavior()
    val cardScrollBehavior = MiuixScrollBehavior()
    val electricScrollBehavior = MiuixScrollBehavior()
    // 照搬 millet MainPage/HomeScreenMiuix：内容采样源 + BlurredBar 渐进模糊顶栏 + 玻璃底栏
    // Material 样式下 LocalEnableBlur 已为 false → backdrop 为 null，自动退化为纯色实底 M3 栏。
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    // 电费选宿舍二级页打开时隐藏底部导航与主顶栏（由二级页自绘 MilletTopAppBar）
    var electricPickerOpen by remember { mutableStateOf(false) }
    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    val bottomNavPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() + 96.dp
    // 顶栏高度在非课表页测得后保持不变：避免切换 Tab 时（课表页隐藏共用顶栏）Scaffold 顶部内边距变化
    // 导致 Pager 内所有页面重新组合 / 重排 → 切页动画掉帧。
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    // Miuix 各页顶栏展开态高度（同结构同高度，取最大值；只增不减）
    var miuixTopHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val stableTopPadding = with(density) { topBarHeightPx.toDp() }
    val miuixTopPadding = with(density) { miuixTopHeightPx.toDp() }
    val pageTopPadding = if (materialStyle) stableTopPadding else miuixTopPadding

    PageStyleBackdrop()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showRail = maxWidth >= 600.dp
        val boxMaxWidth = maxWidth
        val glassRailState = rememberGlassNavigationRailState(initialExpanded = true)
        // 只有宽屏（≥600dp）才渲染侧栏，窄屏不再额外录制一层整页 LayerBackdrop（省一半 GPU 采样/录制开销）
        val railBackdrop = if (showRail) rememberBlurBackdrop(LocalEnableBlur.current) else null
        val railInset by animateDpAsState(
            targetValue = when {
                !showRail -> 0.dp
                materialStyle -> 80.dp
                glassRailState.expanded -> GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth
                else -> 0.dp
            },
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 400f),
            label = "railInset",
        )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (railBackdrop != null) Modifier.layerBackdrop(railBackdrop) else Modifier),
    ) {
        // 顶栏改为覆盖层（不再放进 Scaffold 的 topBar 槽位）：
        // 放进槽位时，切到课表页（隐藏共用顶栏）会让 Scaffold 内容区高度变化 → Pager 与全部 4 页重新测量
        // → 切页动画首帧 ~10ms 掉帧。覆盖层不参与内容测量，Pager 尺寸恒定。
        Scaffold(
            modifier = Modifier.fillMaxSize().padding(start = railInset),
            containerColor = MiuixTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars
                .add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal),
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    // 4 个主 Tab 全部预组合：避免点底栏跨页切换时在动画帧内临时组合页面导致掉帧
                    beyondViewportPageCount = MilletTab.entries.size,
                    flingBehavior = pagerFlingBehavior,
                    pageNestedScrollConnection = PagerDefaults.pageNestedScrollConnection(
                        state = pagerState,
                        orientation = Orientation.Horizontal,
                    ),
                ) { page ->
                    when (page) {
                        0 -> DashboardScreen(
                            scrollBehavior = homeScrollBehavior,
                            topContentPadding = pageTopPadding,
                            bottomContentPadding = bottomNavPadding,
                            state = state,
                            onOpenSettings = onOpenSettings,
                            onOpenSchedule = { mainState.animateToPage(1) },
                            onOpenCampusCard = { mainState.animateToPage(2) },
                            onOpenElectricity = { mainState.animateToPage(3) },
                            onOpenApi = onOpenApi,
                            onOpenWater = onOpenWater,
                        )
                        1 -> ScheduleScreen(
                            scrollBehavior = null,
                            topContentPadding = 0.dp,
                            bottomContentPadding = bottomNavPadding,
                            onOpenSettings = onOpenSettings,
                        )
                        2 -> CampusCardScreen(
                            scrollBehavior = cardScrollBehavior,
                            topContentPadding = pageTopPadding,
                            bottomContentPadding = bottomNavPadding,
                        )
                        else -> ElectricityScreen(
                            scrollBehavior = electricScrollBehavior,
                            topContentPadding = pageTopPadding,
                            bottomContentPadding = bottomNavPadding,
                            onPickerVisibilityChanged = { electricPickerOpen = it },
                        )
                    }
                }
            }
        }
        // 顶栏覆盖层（位于内容 layerBackdrop 录制范围之外，避免玻璃采样与录制层形成 RenderNode 循环）：
        // - Material：共用 M3 TopAppBar 静态不随页滑动；
        // - Miuix：每个非课表页一条自己的 BlurredBar + MilletTopAppBar，按 Pager 页偏移量做 graphicsLayer 平移，
        //   视觉上与页面同层随页滑动（标题不再固定在别的页面之上），每页独立 ScrollBehavior。
        if (!electricPickerOpen) {
            if (materialStyle) {
                SharedTopBar(
                    mainState = mainState,
                    backdrop = backdrop,
                    blurActive = blurActive,
                    barColor = barColor,
                    scrollBehavior = homeScrollBehavior,
                    onOpenSettings = onOpenSettings,
                    onHeightChanged = { topBarHeightPx = it },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = railInset),
                )
            } else {
                val widthPx = with(density) { (boxMaxWidth - railInset).toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = railInset)
                        .fillMaxWidth()
                        .clipToBounds(),
                ) {
                    val onExpandedHeight: (Int) -> Unit = { h -> if (h > miuixTopHeightPx) miuixTopHeightPx = h }
                    MiuixTabTopBarSlot(
                        page = 0, pagerState = pagerState, title = "NNU Helper",
                        pageWidthPx = widthPx, backdrop = backdrop, blurActive = blurActive,
                        barColor = barColor, scrollBehavior = homeScrollBehavior,
                        onOpenSettings = onOpenSettings, onExpandedHeight = onExpandedHeight,
                    )
                    MiuixTabTopBarSlot(
                        page = 2, pagerState = pagerState, title = "校园卡",
                        pageWidthPx = widthPx, backdrop = backdrop, blurActive = blurActive,
                        barColor = barColor, scrollBehavior = cardScrollBehavior,
                        onOpenSettings = onOpenSettings, onExpandedHeight = onExpandedHeight,
                    )
                    MiuixTabTopBarSlot(
                        page = 3, pagerState = pagerState, title = "电费",
                        pageWidthPx = widthPx, backdrop = backdrop, blurActive = blurActive,
                        barColor = barColor, scrollBehavior = electricScrollBehavior,
                        onOpenSettings = onOpenSettings, onExpandedHeight = onExpandedHeight,
                    )
                }
            }
        }
        if (!electricPickerOpen) {
            if (showRail) {
                MiuixGlassNavigationRail(
                    mainState = mainState,
                    backdrop = railBackdrop,
                    state = glassRailState,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxHeight(),
                )
            } else {
                MilletBottomBar(
                    mainState = mainState,
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
    }
}

/**
 * Miuix 样式主 Tab 页顶栏（页面层覆盖）：
 * 画在内容录制层之外（玻璃采样不会自引用），通过 graphicsLayer 按 Pager 页偏移随页面横向滑动；
 * 每页一条、各自 ScrollBehavior，课表页没有该顶栏。
 */
@Composable
private fun MiuixTabTopBarSlot(
    page: Int,
    pagerState: PagerState,
    title: String,
    pageWidthPx: Float,
    backdrop: LayerBackdrop?,
    blurActive: Boolean,
    barColor: Color,
    scrollBehavior: ScrollBehavior,
    onOpenSettings: () -> Unit,
    onExpandedHeight: (Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                translationX = (page - position) * pageWidthPx
            },
    ) {
        BlurredBar(
            backdrop = backdrop,
            blurActive = blurActive,
            modifier = Modifier.onSizeChanged { size ->
                if (size.height > 0) onExpandedHeight(size.height)
            },
        ) {
            MilletTopAppBar(
                title = title,
                largeTitle = title,
                color = barColor,
                scrollBehavior = scrollBehavior,
                contentScrolledSignal = { scrollBehavior.state.collapsedFraction > 0f },
                actions = {
                    MilletBarIconButton(
                        icon = AppSymbol.Settings,
                        contentDescription = "设置",
                        onClick = onOpenSettings,
                    )
                },
            )
        }
    }
}

/**
 * 共用大标题顶栏（覆盖层）。在函数内部读取 selectedPage：
 * 切页只重启本函数作用域，不会重组 HomeTabs / Pager；也不占 Scaffold 的测量槽位，避免内容区尺寸变化重排。
 */
@Composable
private fun SharedTopBar(
    mainState: MilletPagerState,
    backdrop: LayerBackdrop?,
    blurActive: Boolean,
    barColor: Color,
    scrollBehavior: ScrollBehavior,
    onOpenSettings: () -> Unit,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTab = mainState.selectedPage
    // 课表页自绘 Nexio 风格顶栏（居中「第 N 周」+ 刷新/更多），这里不再叠加 millet 大标题顶栏
    if (selectedTab == 1) return
    val selectedLabel = MilletTab.entries.getOrNull(selectedTab)?.label ?: MilletTab.Home.label
    Box(modifier = modifier.fillMaxWidth()) {
        BlurredBar(backdrop, blurActive, modifier = Modifier.onSizeChanged { onHeightChanged(it.height) }) {
            MilletTopAppBar(
                title = if (selectedTab == 0) "NNU Helper" else selectedLabel,
                largeTitle = if (selectedTab == 0) "NNU Helper" else selectedLabel,
                color = barColor,
                scrollBehavior = scrollBehavior,
                contentScrolledSignal = { scrollBehavior.state.collapsedFraction > 0f },
                actions = {
                    MilletBarIconButton(
                        icon = AppSymbol.Settings,
                        contentDescription = "设置",
                        onClick = onOpenSettings,
                    )
                },
            )
        }
    }
}
