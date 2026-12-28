package io.github.xinya28.Nh.ui.page

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.component.BottomBarDestination
import io.github.xinya28.Nh.ui.component.BottomBarMiuix
import io.github.xinya28.Nh.ui.component.MainPagerState
import io.github.xinya28.Nh.ui.component.MiuixBasicNavigationRail
import io.github.xinya28.Nh.ui.component.MiuixGlassNavigationRail
import io.github.xinya28.Nh.ui.component.rememberMainPagerState
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.navigation.BackAnimationMode
import io.github.xinya28.Nh.ui.navigation.milletNavTransition
import io.github.xinya28.Nh.ui.screens.AboutLicensesPage
import io.github.xinya28.Nh.ui.screens.AboutPrivacyPage
import io.github.xinya28.Nh.ui.screens.AboutRepoPage
import io.github.xinya28.Nh.ui.screens.AboutScreen
import io.github.xinya28.Nh.ui.screens.AccountScreen
import io.github.xinya28.Nh.ui.screens.ApiSettingsScreen
import io.github.xinya28.Nh.ui.screens.AppearanceScreen
import io.github.xinya28.Nh.ui.screens.ComponentsScreen
import io.github.xinya28.Nh.ui.screens.DashboardScreen
import io.github.xinya28.Nh.ui.screens.DebugScreen
import io.github.xinya28.Nh.ui.screens.NotificationSettingsScreen
import io.github.xinya28.Nh.ui.screens.PrivacyPermissionsScreen
import io.github.xinya28.Nh.ui.screens.ScheduleScreen
import io.github.xinya28.Nh.ui.screens.SettingsScreen
import io.github.xinya28.Nh.ui.screens.VpnScreen
import io.github.xinya28.Nh.ui.theme.BlurMode
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.LocalPopupMaterial
import io.github.xinya28.Nh.ui.theme.PopupMaterial
import io.github.xinya28.Nh.ui.theme.UiThemeState
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.LocalBarCollapsedRailObstruction
import io.github.xinya28.Nh.ui.util.LocalPopupMenuBackdrop
import io.github.xinya28.Nh.ui.util.LocalRailTitleAlpha
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.LocalTopLayer
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.PopupBackdropDemand
import io.github.xinya28.Nh.ui.util.PopupBackdropHolder
import io.github.xinya28.Nh.ui.util.TopLayerHost
import io.github.xinya28.Nh.ui.util.TopLayerState
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec

/** 页面路由：沿用旧版 Nh 的路由定义（NavKey data object），全部二级页保持可达。 */
private sealed interface HomeRoute : NavKey {
    data object Home : HomeRoute
    data object Account : HomeRoute
    data object Notifications : HomeRoute
    data object Privacy : HomeRoute
    data object Appearance : HomeRoute
    data object Vpn : HomeRoute
    data object Api : HomeRoute
    data object About : HomeRoute
    data object AboutLicenses : HomeRoute
    data object AboutRepo : HomeRoute
    data object AboutPrivacy : HomeRoute
    data object Debug : HomeRoute
}

private fun HomeRoute.key(): String = when (this) {
    HomeRoute.Home -> "home"
    HomeRoute.Account -> "account"
    HomeRoute.Notifications -> "notifications"
    HomeRoute.Privacy -> "privacy"
    HomeRoute.Appearance -> "appearance"
    HomeRoute.Vpn -> "vpn"
    HomeRoute.Api -> "api"
    HomeRoute.About -> "about"
    HomeRoute.AboutLicenses -> "about_licenses"
    HomeRoute.AboutRepo -> "about_repo"
    HomeRoute.AboutPrivacy -> "about_privacy"
    HomeRoute.Debug -> "debug"
}

private fun homeRouteOf(key: String): HomeRoute = when (key) {
    "account" -> HomeRoute.Account
    "notifications" -> HomeRoute.Notifications
    "privacy" -> HomeRoute.Privacy
    "appearance" -> HomeRoute.Appearance
    "vpn" -> HomeRoute.Vpn
    "api" -> HomeRoute.Api
    "about" -> HomeRoute.About
    "about_licenses" -> HomeRoute.AboutLicenses
    "about_repo" -> HomeRoute.AboutRepo
    "about_privacy" -> HomeRoute.AboutPrivacy
    "debug" -> HomeRoute.Debug
    else -> HomeRoute.Home
}

private val HomeBackStackSaver = listSaver<SnapshotStateList<NavKey>, String>(
    save = { stack -> stack.map { (it as HomeRoute).key() } },
    restore = { keys -> keys.map { homeRouteOf(it) as NavKey }.toMutableStateList() },
)

/**
 * 首页外壳（移植自 XMillet MainPage + AppNavigation + MainActivity 接线）：
 * - 主 Tab 4 页 HorizontalPager（主页 / 课表 / 校园卡 / 电费）
 * - 顶栏覆盖层位于内容 layerBackdrop 录制范围之外（避免 RenderNode 采样循环崩溃）
 * - 三档底栏（经典 / Miuix 玻璃 / iOS 液态玻璃）+ 宽屏 ≥600dp 侧栏（basic / glass 跟随模糊档）
 * - 二级页 NavDisplay：返回动画三档、预测性返回、横移返回开关
 * - TopLayerHost / LocalPopupMenuBackdrop 下发，供玻璃弹出菜单提升到根层
 */
@Composable
fun MainPage(
    state: AppState,
    onReplayOnboarding: () -> Unit,
) {
    val themeState = state.themeState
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
    var componentSelection by rememberSaveable { mutableIntStateOf(0) }
    val navCornerRadius = rememberNavSystemCornerRadius()

    val swipeDismiss = when {
        !themeState.enableSwipeBack -> NavSwipeDirection.None
        LocalLayoutDirection.current == LayoutDirection.Rtl -> NavSwipeDirection.RightToLeft
        else -> NavSwipeDirection.LeftToRight
    }
    val navTransition = remember(themeState.backAnimation, themeState.backExitDirection) {
        milletNavTransition(
            mode = themeState.backAnimation,
            exitDirection = themeState.backExitDirection,
        )
    }
    val cornerClipMode = if (themeState.backAnimation == BackAnimationMode.Scale) {
        NavCornerClipMode.All
    } else {
        NavCornerClipMode.Leading
    }

    // 根层 backdrop / TopLayer / 弹出菜单背景下发
    val enableBlur = LocalEnableBlur.current
    val shaderSupported = isRuntimeShaderSupported()
    val popupGlass = LocalPopupMaterial.current == PopupMaterial.Glass
    val slopBackdropNeeded = shaderSupported && enableBlur
    val popupBackdropNeeded = shaderSupported && (enableBlur || popupGlass)
    val surfaceColor = MiuixTheme.colorScheme.surface
    val popupBackdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    DisposableEffect(popupBackdrop, slopBackdropNeeded) {
        PopupBackdropHolder.current = if (slopBackdropNeeded) popupBackdrop else null
        onDispose {
            if (PopupBackdropHolder.current === popupBackdrop) PopupBackdropHolder.current = null
        }
    }
    val topLayer = remember { TopLayerState() }

    CompositionLocalProvider(
        LocalPopupMenuBackdrop provides if (popupBackdropNeeded) popupBackdrop else null,
        LocalTopLayer provides topLayer,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 根层整屏 backdrop 仅在玻璃弹窗/面板挂载期间按需录制（见 PopupBackdropDemand）。
            PopupBackdropHost(backdrop = if (popupBackdropNeeded) popupBackdrop else null) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                effects = NavDisplayEffects(
                    cornerClipRadius = navCornerRadius,
                    cornerClipMode = cornerClipMode,
                ),
                transition = navTransition,
                onBack = { pop() },
            ) {
                entry<HomeRoute.Home>(swipeDismiss = NavSwipeDirection.None) {
                    HomeShell(
                        state = state,
                        themeState = themeState,
                        tabRequest = tabRequest,
                        onTabRequestConsumed = { tabRequest = null },
                        componentSelection = componentSelection,
                        onComponentSelectionChanged = { componentSelection = it },
                        onOpenAccount = { push(HomeRoute.Account) },
                        onOpenAppearance = { push(HomeRoute.Appearance) },
                        onOpenNotifications = { push(HomeRoute.Notifications) },
                        onOpenPrivacy = { push(HomeRoute.Privacy) },
                        onOpenApi = { push(HomeRoute.Api) },
                        onOpenDebug = { push(HomeRoute.Debug) },
                        onOpenVpn = { push(HomeRoute.Vpn) },
                        onOpenAbout = {
                            tabRequest = 3
                            push(HomeRoute.About)
                        },
                        onReplayOnboarding = {
                            popToHome()
                            tabRequest = 0
                            onReplayOnboarding()
                        },
                        onOpenSettings = { tabRequest = 3 },
                    )
                }

                entry<HomeRoute.Account>(swipeDismiss = swipeDismiss) {
                    AccountScreen(
                        state = state,
                        onBack = { pop() },
                        onReplayOnboarding = {
                            popToHome()
                            onReplayOnboarding()
                        },
                    )
                }

                entry<HomeRoute.Notifications>(swipeDismiss = swipeDismiss) {
                    NotificationSettingsScreen(state = state, onBack = { pop() })
                }

                entry<HomeRoute.Privacy>(swipeDismiss = swipeDismiss) {
                    PrivacyPermissionsScreen(onBack = { pop() })
                }

                entry<HomeRoute.About>(swipeDismiss = swipeDismiss) {
                    AboutScreen(
                        onBack = { pop() },
                        onOpenLicenses = { push(HomeRoute.AboutLicenses) },
                        onOpenRepo = { push(HomeRoute.AboutRepo) },
                        onOpenPrivacy = { push(HomeRoute.AboutPrivacy) },
                    )
                }

                entry<HomeRoute.AboutLicenses>(swipeDismiss = swipeDismiss) {
                    AboutLicensesPage(onBack = { pop() })
                }

                entry<HomeRoute.AboutRepo>(swipeDismiss = swipeDismiss) {
                    AboutRepoPage(onBack = { pop() })
                }

                entry<HomeRoute.AboutPrivacy>(swipeDismiss = swipeDismiss) {
                    AboutPrivacyPage(onBack = { pop() })
                }

                entry<HomeRoute.Debug>(swipeDismiss = swipeDismiss) {
                    DebugScreen(onBack = { pop() })
                }

                entry<HomeRoute.Appearance>(swipeDismiss = swipeDismiss) {
                    AppearanceScreen(state = state, onBack = { pop() })
                }

                entry<HomeRoute.Vpn>(swipeDismiss = swipeDismiss) {
                    VpnScreen(onBack = { pop() })
                }

                entry<HomeRoute.Api>(swipeDismiss = swipeDismiss) {
                    ApiSettingsScreen(onBack = { pop() })
                }
            }
            }
            TopLayerHost(topLayer)
        }
    }
}

/**
 * 根层内容录制宿主：只有存在弹窗需求（[PopupBackdropDemand]）时才给内容挂
 * `Modifier.layerBackdrop`，无弹窗时彻底移除整屏离屏录制。
 */
@Composable
private fun PopupBackdropHost(
    backdrop: LayerBackdrop?,
    content: @Composable () -> Unit,
) {
    val activeBackdrop = backdrop?.takeIf { PopupBackdropDemand.active }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
    ) {
        content()
    }
}

@Composable
private fun HomeShell(
    state: AppState,
    themeState: UiThemeState,
    tabRequest: Int?,
    onTabRequestConsumed: () -> Unit,
    componentSelection: Int,
    onComponentSelectionChanged: (Int) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenDebug: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val destinations = remember { BottomBarDestination.visible() }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val scope = rememberCoroutineScope()
    // 首帧渲染完成后的空闲时段逐页预热其余主 Tab：把整页组合/measure 挪出切页动画，
    // 避免 HorizontalPager 在滑动首帧现场组合目标页造成 100ms+ 长帧。
    // beyondViewportPageCount 从 0 逐步提升到最后一页，保持每步只组合一页，且不拖慢冷启动首帧。
    var warmPages by remember { mutableIntStateOf(0) }
    LaunchedEffect(destinations.size) {
        if (destinations.size <= 1) return@LaunchedEffect
        delay(350)
        while (warmPages < destinations.size - 1) {
            warmPages += 1
            delay(220)
        }
    }
    // 跨页 Tab 过渡：出发页与目标页像相邻页一样横向滑动切换（同原弹簧手感），
    // 不滑过、不渲染任何中间页。动画期间 Pager 仍停在出发页，目标页从屏幕一侧滑入，
    // 结束时再瞬切到目标页（位移连续无跳变）。
    val crossSlideProgress = remember { Animatable(0f) }
    val crossSlideFrom = remember { mutableIntStateOf(-1) }
    val crossSlideTo = remember { mutableIntStateOf(-1) }
    val crossSlideDir = remember { mutableIntStateOf(1) }
    val crossSlideToken = remember { mutableLongStateOf(0L) }
    val crossSlideSpec = remember {
        spring<Float>(
            stiffness = 322.2f,
            dampingRatio = 32.31f / (2f * kotlin.math.sqrt(322.2f)),
            visibilityThreshold = 0.001f,
        )
    }
    val crossSlideTransition: (suspend (Int, Int, suspend () -> Unit) -> Unit) =
        remember(pagerState, scope) {
            { from, to, jump ->
                val token = ++crossSlideToken.longValue
                crossSlideDir.intValue = if (to > from) 1 else -1
                crossSlideFrom.intValue = from
                crossSlideTo.intValue = to
                crossSlideProgress.snapTo(0f)
                try {
                    crossSlideProgress.animateTo(1f, crossSlideSpec)
                    // 动画到位后瞬切到目标页：此时 p=1 的位移与目标页自然位置完全一致，无跳变。
                    jump()
                } finally {
                    // 动画被新导航打断时直接清除过渡态（Pager 仍在出发页，自然回到出发页）。
                    if (crossSlideToken.longValue == token) {
                        crossSlideFrom.intValue = -1
                        crossSlideTo.intValue = -1
                    }
                }
            }
        }
    // 复位被新点击打断的过渡，避免残留位移。
    val resetCrossSlideAnimation: suspend () -> Unit = remember(pagerState, scope) {
        {
            if (crossSlideFrom.intValue >= 0) {
                crossSlideToken.longValue += 1
                crossSlideFrom.intValue = -1
                crossSlideTo.intValue = -1
            }
        }
    }
    val mainState = rememberMainPagerState(
        pagerState = pagerState,
        coroutineScope = scope,
        animatePageChanges = true,
        onBeforeNavigate = resetCrossSlideAnimation,
        crossPageTransition = crossSlideTransition,
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { mainState.syncPage() }
        snapshotFlow { pagerState.currentPage }.collect { mainState.syncPage() }
    }
    LaunchedEffect(tabRequest) {
        if (tabRequest != null && tabRequest in destinations.indices) {
            mainState.animateToPage(tabRequest)
            onTabRequestConsumed()
        }
    }
    // 主界面返回：非首页 Tab 时回到主页，子页 / 首页交给 NavDisplay / 系统处理
    val isBackEnabled by remember(mainState) {
        derivedStateOf { mainState.selectedPage != 0 }
    }
    val mainBackState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = mainBackState,
        isBackEnabled = isBackEnabled,
        onBackCompleted = { mainState.animateToPage(0) },
    )

    // 每个主 Tab 独立 ScrollBehavior
    val homeScrollBehavior = MiuixScrollBehavior()
    val cardScrollBehavior = MiuixScrollBehavior()
    val electricScrollBehavior = MiuixScrollBehavior()
    val waterScrollBehavior = MiuixScrollBehavior()

    val enableBlur = LocalEnableBlur.current
    val shaderSupported = isRuntimeShaderSupported()
    val floatingBottomBarStyle = themeState.floatingBottomBarStyle
    val bottomNavPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
        if (floatingBottomBarStyle != 0) 96.dp else 72.dp

    var electricPickerOpen by remember { mutableStateOf(false) }
    val onPickerVisibilityChanged: (Boolean) -> Unit = remember { { electricPickerOpen = it } }
    var miuixTopHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val pageTopPadding = with(density) { miuixTopHeightPx.toDp() }
    val backdrop = rememberBlurBackdrop(enableBlur)
    val fallbackBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    // 稳定化的页面回调，避免每次 HomeShell 重组都向子页面传新 lambda。
    val latestOnOpenAccount by rememberUpdatedState(onOpenAccount)
    val latestOnOpenAppearance by rememberUpdatedState(onOpenAppearance)
    val latestOnOpenNotifications by rememberUpdatedState(onOpenNotifications)
    val latestOnOpenPrivacy by rememberUpdatedState(onOpenPrivacy)
    val latestOnOpenApi by rememberUpdatedState(onOpenApi)
    val latestOnOpenDebug by rememberUpdatedState(onOpenDebug)
    val latestOnOpenVpn by rememberUpdatedState(onOpenVpn)
    val latestOnOpenAbout by rememberUpdatedState(onOpenAbout)
    val latestOnReplayOnboarding by rememberUpdatedState(onReplayOnboarding)
    val latestOnComponentSelectionChanged by rememberUpdatedState(onComponentSelectionChanged)
    val stableOnOpenAccount: () -> Unit = remember { { latestOnOpenAccount() } }
    val stableOnOpenAppearance: () -> Unit = remember { { latestOnOpenAppearance() } }
    val stableOnOpenNotifications: () -> Unit = remember { { latestOnOpenNotifications() } }
    val stableOnOpenPrivacy: () -> Unit = remember { { latestOnOpenPrivacy() } }
    val stableOnOpenApi: () -> Unit = remember { { latestOnOpenApi() } }
    val stableOnOpenDebug: () -> Unit = remember { { latestOnOpenDebug() } }
    val stableOnOpenVpn: () -> Unit = remember { { latestOnOpenVpn() } }
    val stableOnOpenAbout: () -> Unit = remember { { latestOnOpenAbout() } }
    val stableOnReplayOnboarding: () -> Unit = remember { { latestOnReplayOnboarding() } }
    val selectComponent: (Int) -> Unit = remember { { latestOnComponentSelectionChanged(it) } }
    val openSettingsTab: () -> Unit = remember(mainState) { { mainState.animateToPage(3) } }
    val openSchedule: () -> Unit = remember(mainState) { { mainState.animateToPage(2) } }
    val openCampusCard: () -> Unit = remember(mainState, selectComponent) {
        {
            selectComponent(0)
            mainState.animateToPage(1)
        }
    }
    val openElectricity: () -> Unit = remember(mainState, selectComponent) {
        {
            selectComponent(1)
            mainState.animateToPage(1)
        }
    }
    val openWater: () -> Unit = remember(mainState, selectComponent) {
        {
            selectComponent(2)
            mainState.animateToPage(1)
        }
    }
    val openCampusCardFromWater: () -> Unit = remember(selectComponent) { { selectComponent(0) } }
    val onExpandedHeight: (Int) -> Unit = remember {
        { h -> if (h > miuixTopHeightPx) miuixTopHeightPx = h }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val boxMaxWidth = maxWidth
        @Suppress("UNUSED_VARIABLE")
        val showRail = false
        val glassRail = themeState.blurMode == BlurMode.Progressive
        val glassRailState = rememberGlassNavigationRailState(initialExpanded = !themeState.glassRailCollapsed)
        val basicRailExpanded = !themeState.basicRailCollapsed
        val basicRailState = rememberNavigationRailState(
            initialValue = if (basicRailExpanded) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
        )
        LaunchedEffect(glassRailState) {
            snapshotFlow { glassRailState.expanded }.collect { themeState.setGlassRailExpanded(it) }
        }
        LaunchedEffect(basicRailExpanded) {
            if (basicRailState.isExpanded != basicRailExpanded) {
                if (basicRailExpanded) basicRailState.expand() else basicRailState.collapse()
            }
        }
        LaunchedEffect(basicRailState) {
            snapshotFlow { basicRailState.isExpanded }.collect { themeState.setBasicRailExpanded(it) }
        }
        val basicRailProgress = animateFloatAsState(
            targetValue = if (basicRailState.isExpanded) 1f else 0f,
            animationSpec = folmeSpring(damping = 1f, response = 0.35f, visibilityThreshold = 0.001f),
            label = "basicRailProgress",
        )
        val railBackdrop = rememberBlurBackdrop(enableBlur && showRail)
        val expandedRailInset: Dp = when {
            !showRail -> 0.dp
            glassRail -> GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth
            else -> NavigationRailDefaults.ExpandedWidth
        }
        val railDensity = LocalDensity.current
        fun railInsetLayout(progressProvider: () -> Float): Modifier = Modifier.layout { measurable, constraints ->
            val progress = progressProvider().coerceIn(0f, 1f)
            val insetDp = when {
                glassRail -> (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * progress
                else -> lerp(NavigationRailDefaults.MinWidth, NavigationRailDefaults.ExpandedWidth, progress)
            }
            val inset = with(railDensity) { insetDp.roundToPx() }
            val placeable = measurable.measure(
                constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - inset).coerceAtLeast(0)),
            )
            layout(constraints.maxWidth, placeable.height) { placeable.place(inset, 0) }
        }
        val liveRailInsetModifier: Modifier = remember(showRail, glassRail, basicRailExpanded, basicRailState, basicRailProgress, glassRailState, railDensity) {
            if (!showRail) Modifier else railInsetLayout { if (glassRail) glassRailState.progress else basicRailProgress.value }
        }
        val settledRailInsetModifier: Modifier = remember(showRail, glassRail, basicRailExpanded, glassRailState, railDensity) {
            if (!showRail) Modifier else railInsetLayout {
                if (glassRail) {
                    if (glassRailState.expanded) 1f else 0f
                } else {
                    if (basicRailExpanded) 1f else 0f
                }
            }
        }
        val navInnerPadding = if (showRail) 0.dp else bottomNavPadding
        val railTitleAlpha: () -> Float = remember(showRail, glassRail, glassRailState) {
            if (showRail && glassRail) {
                { glassRailState.progress }
            } else {
                { 1f }
            }
        }
        val railObstruction: () -> Dp = remember(showRail, glassRail, glassRailState) {
            if (showRail && glassRail) {
                { 56.dp * (1f - glassRailState.progress) }
            } else {
                { 0.dp }
            }
        }
        val railSampleBackdrop = if (showRail) railBackdrop else null

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
                .then(if (railSampleBackdrop != null) Modifier.layerBackdrop(railSampleBackdrop) else Modifier),
        ) {
            CompositionLocalProvider(
                LocalRailTitleAlpha provides railTitleAlpha,
                LocalBarCollapsedRailObstruction provides railObstruction,
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MiuixTheme.colorScheme.surface,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        val crossSlideActive = crossSlideFrom.intValue >= 0
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (!showRail && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                            beyondViewportPageCount = if (crossSlideActive) destinations.size - 1 else warmPages,
                            overscrollEffect = null,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = pagerState,
                                snapAnimationSpec = PagerNavigationSpringSpec,
                            ),
                        ) { page ->
                            // 粗粒度可见性：仅当前/停稳页保留语义与活跃副作用，其余预热页清空语义，
                            // 避免无障碍服务每帧遍历 4 页整棵语义树（3–8ms/帧 + 偶发 30ms 变更检查）。
                            val pageActiveState = remember(pagerState, page) {
                                derivedStateOf {
                                    page == pagerState.currentPage || page == pagerState.settledPage
                                }
                            }
                            val pageActive = pageActiveState.value
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (!showRail) Modifier
                                        else if (pagerState.currentPage == page) liveRailInsetModifier
                                        else settledRailInsetModifier,
                                    )
                                    .graphicsLayer {
                                        val from = crossSlideFrom.intValue
                                        val to = crossSlideTo.intValue
                                        if (from >= 0) {
                                            if (page == from || page == to) {
                                                // 出发页滑出到一侧，目标页从另一侧滑入；两页保持相邻页滑动观感。
                                                // Pager 在动画结束后瞬切到目标页，这里按当前 Pager 页换算自然位置，
                                                // 切换前后位移连续无跳变。
                                                val p = crossSlideProgress.value
                                                val dir = crossSlideDir.intValue
                                                val naturalX = (page - pagerState.currentPage) * size.width
                                                val targetX = if (page == from) {
                                                    -dir * p * size.width
                                                } else {
                                                    dir * (1f - p) * size.width
                                                }
                                                alpha = 1f
                                                translationX = targetX - naturalX
                                            } else {
                                                // 中间页不参与过渡绘制。
                                                alpha = 0f
                                                translationX = 0f
                                            }
                                        } else {
                                            alpha = 1f
                                            translationX = 0f
                                        }
                                    }
                                    .then(
                                        if (pageActive) Modifier
                                        else Modifier.clearAndSetSemantics { invisibleToUser() },
                                    ),
                            ) {
                                CompositionLocalProvider(LocalScreenActive provides pageActiveState) {
                                when (destinations.getOrNull(page)) {
                                    BottomBarDestination.Home -> DashboardScreen(
                                        scrollBehavior = homeScrollBehavior,
                                        topContentPadding = pageTopPadding,
                                        bottomContentPadding = navInnerPadding,
                                        state = state,
                                        onOpenAccount = stableOnOpenAccount,
                                        onOpenSchedule = openSchedule,
                                        onOpenCampusCard = openCampusCard,
                                        onOpenElectricity = openElectricity,
                                        onOpenApi = stableOnOpenApi,
                                        onOpenAbout = stableOnOpenAbout,
                                        onOpenWater = openWater,
                                    )
                                    BottomBarDestination.Components -> ComponentsScreen(
                                        pagerState = pagerState,
                                        pagerPage = page,
                                        selected = componentSelection,
                                        onSelect = selectComponent,
                                        cardScrollBehavior = cardScrollBehavior,
                                        electricScrollBehavior = electricScrollBehavior,
                                        waterScrollBehavior = waterScrollBehavior,
                                        bottomContentPadding = navInnerPadding,
                                        pickerOpen = electricPickerOpen,
                                        onPickerVisibilityChanged = onPickerVisibilityChanged,
                                        onOpenCampusCard = openCampusCardFromWater,
                                    )
                                    BottomBarDestination.Schedule -> ScheduleScreen(
                                        scrollBehavior = null,
                                        topContentPadding = 0.dp,
                                        bottomContentPadding = navInnerPadding,
                                        onOpenSettings = openSettingsTab,
                                    )
                                    BottomBarDestination.Settings -> SettingsScreen(
                                        state = state,
                                        onOpenAccount = stableOnOpenAccount,
                                        onOpenAppearance = stableOnOpenAppearance,
                                        onOpenNotifications = stableOnOpenNotifications,
                                        onOpenPrivacy = stableOnOpenPrivacy,
                                        onOpenApi = stableOnOpenApi,
                                        onOpenDebug = stableOnOpenDebug,
                                        onOpenVpn = stableOnOpenVpn,
                                        onOpenAbout = stableOnOpenAbout,
                                        onReplayOnboarding = stableOnReplayOnboarding,
                                        bottomContentPadding = navInnerPadding,
                                    )
                                    null -> Unit
                                }
                                }
                            }
                        }
                    }
                }

                // 顶栏覆盖层：位于内容 layerBackdrop 录制范围之外，按 Pager 偏移随页滑动。
                // 常驻组合，避免切换页面时首次组合顶栏掉帧。
                val widthPx = with(density) { boxMaxWidth.toPx() }
                TopBarOverlay(
                    pagerState = pagerState,
                    widthPx = widthPx,
                    backdrop = backdrop,
                    blurActive = blurActive,
                    barColor = barColor,
                    liveRailInsetModifier = liveRailInsetModifier,
                    homeScrollBehavior = homeScrollBehavior,
                    onOpenSettings = openSettingsTab,
                    onExpandedHeight = onExpandedHeight,
                    crossSlideFrom = { crossSlideFrom.intValue },
                    crossSlideTo = { crossSlideTo.intValue },
                    crossSlideDir = { crossSlideDir.intValue },
                    crossSlideProgress = { crossSlideProgress.value },
                )

                if (!electricPickerOpen) {
                    if (showRail) {
                        if (glassRail) {
                            MiuixGlassNavigationRail(
                                mainState = mainState,
                                backdrop = railSampleBackdrop,
                                destinations = destinations,
                                state = glassRailState,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight(),
                            )
                        } else {
                            MiuixBasicNavigationRail(
                                mainState = mainState,
                                destinations = destinations,
                                state = basicRailState,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight(),
                                containerColor = if (themeState.blurMode == BlurMode.Gaussian) Color.Transparent else MiuixTheme.colorScheme.surface,
                                blurBackdrop = if (themeState.blurMode == BlurMode.Gaussian) railSampleBackdrop else null,
                            )
                        }
                    } else {
                        BottomBarMiuix(
                            mainState = mainState,
                            blurBackdrop = backdrop,
                            backdrop = backdrop ?: fallbackBackdrop,
                            destinations = destinations,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 顶栏覆盖层：只在这里读取可见页位掩码，使掩码（滑动中相邻页进出）变化时
 * 仅重组顶栏子树，不波及 HomeShell 内的 Pager 页面与底栏。
 * 现在只有主页（页 0）拥有顶栏；组件 / 课程表 / 设置各自在页内提供顶栏。
 */
@Composable
private fun BoxScope.TopBarOverlay(
    pagerState: androidx.compose.foundation.pager.PagerState,
    widthPx: Float,
    backdrop: LayerBackdrop?,
    blurActive: Boolean,
    barColor: Color,
    liveRailInsetModifier: Modifier,
    homeScrollBehavior: ScrollBehavior,
    onOpenSettings: () -> Unit,
    onExpandedHeight: (Int) -> Unit,
    crossSlideFrom: () -> Int,
    crossSlideTo: () -> Int,
    crossSlideDir: () -> Int,
    crossSlideProgress: () -> Float,
) {
    val homeVisible = remember(pagerState) {
        derivedStateOf {
            val current = pagerState.currentPage.coerceIn(0, pagerState.pageCount - 1)
            val offset = pagerState.currentPageOffsetFraction
            var mask = 1 shl current
            if (offset > 0f) mask = mask or (1 shl (current + 1).coerceAtMost(pagerState.pageCount - 1))
            if (offset < 0f) mask = mask or (1 shl (current - 1).coerceAtLeast(0))
            (mask and 1) != 0
        }
    }
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .then(liveRailInsetModifier),
    ) {
        // 顶栏常驻组合，只在绘制阶段按当前页控制 alpha / 位移，避免切换时首次组合掉帧。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val from = crossSlideFrom()
                    val to = crossSlideTo()
                    if (from >= 0) {
                        // 跨页滑动过渡：主页顶栏随主页一起滑出或滑入；与主页无关时隐藏。
                        val p = crossSlideProgress()
                        val dir = crossSlideDir()
                        when {
                            from == 0 -> {
                                alpha = 1f
                                translationX = -dir * p * widthPx
                            }
                            to == 0 -> {
                                alpha = 1f
                                translationX = dir * (1f - p) * widthPx
                            }
                            else -> {
                                alpha = 0f
                                translationX = 0f
                            }
                        }
                    } else {
                        val visible = homeVisible.value
                        alpha = if (visible) 1f else 0f
                        val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        translationX = -position * widthPx
                    }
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
                    title = "NNU Helper",
                    largeTitle = "NNU Helper",
                    color = barColor,
                    scrollBehavior = homeScrollBehavior,
                    contentScrolledSignal = { homeScrollBehavior.state.collapsedFraction > 0f },
                    actions = {
                        BarIconButton(
                            icon = AppSymbol.Settings,
                            contentDescription = stringResource(R.string.main_settings),
                            onClick = onOpenSettings,
                        )
                    },
                )
            }
        }
    }
}
