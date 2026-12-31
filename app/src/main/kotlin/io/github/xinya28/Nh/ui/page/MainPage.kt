package io.github.xinya28.Nh.ui.page

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import io.github.xinya28.Nh.ui.screens.BiometricSettingsScreen
import io.github.xinya28.Nh.ui.screens.ComponentsScreen
import io.github.xinya28.Nh.ui.screens.DashboardScreen
import io.github.xinya28.Nh.ui.screens.DebugScreen
import io.github.xinya28.Nh.ui.screens.DeveloperOptionsScreen
import io.github.xinya28.Nh.ui.screens.NotificationSettingsScreen
import io.github.xinya28.Nh.ui.screens.PrivacyPermissionsScreen
import io.github.xinya28.Nh.ui.screens.ScheduleScreen
import io.github.xinya28.Nh.ui.screens.SettingsScreen
import io.github.xinya28.Nh.ui.screens.UpdateScreen
import io.github.xinya28.Nh.ui.theme.BlurMode
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.LocalMotion
import io.github.xinya28.Nh.ui.theme.LocalPopupMaterial
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.theme.tweenMs
import io.github.xinya28.Nh.ui.theme.PopupMaterial
import io.github.xinya28.Nh.ui.theme.UiThemeState
import io.github.xinya28.Nh.ui.util.ActiveBackdropHost
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.LocalBackdropActive
import io.github.xinya28.Nh.ui.util.LocalBarCollapsedRailObstruction
import io.github.xinya28.Nh.ui.util.LocalPopupMenuBackdrop
import io.github.xinya28.Nh.ui.util.LocalRailTitleAlpha
import io.github.xinya28.Nh.ui.util.LocalRootBackdrop
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.LocalTopLayer
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.PopupBackdropDemand
import io.github.xinya28.Nh.ui.util.PopupBackdropHolder
import io.github.xinya28.Nh.ui.util.PredictiveBackHandler
import io.github.xinya28.Nh.ui.util.rememberPredictiveBackState
import io.github.xinya28.Nh.ui.util.TopLayerHost
import io.github.xinya28.Nh.ui.util.TopLayerState
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    data object Developer : HomeRoute
    data object Api : HomeRoute
    data object About : HomeRoute
    data object AboutLicenses : HomeRoute
    data object AboutRepo : HomeRoute
    data object AboutPrivacy : HomeRoute
    data object Update : HomeRoute
    data object Debug : HomeRoute
    data object Biometric : HomeRoute
}

private fun HomeRoute.key(): String = when (this) {
    HomeRoute.Home -> "home"
    HomeRoute.Account -> "account"
    HomeRoute.Notifications -> "notifications"
    HomeRoute.Privacy -> "privacy"
    HomeRoute.Appearance -> "appearance"
    HomeRoute.Developer -> "developer"
    HomeRoute.Api -> "api"
    HomeRoute.About -> "about"
    HomeRoute.AboutLicenses -> "about_licenses"
    HomeRoute.AboutRepo -> "about_repo"
    HomeRoute.AboutPrivacy -> "about_privacy"
    HomeRoute.Update -> "update"
    HomeRoute.Debug -> "debug"
    HomeRoute.Biometric -> "biometric"
}

private fun homeRouteOf(key: String): HomeRoute = when (key) {
    "account" -> HomeRoute.Account
    "notifications" -> HomeRoute.Notifications
    "privacy" -> HomeRoute.Privacy
    "appearance" -> HomeRoute.Appearance
    "developer" -> HomeRoute.Developer
    "api" -> HomeRoute.Api
    "about" -> HomeRoute.About
    "about_licenses" -> HomeRoute.AboutLicenses
    "about_repo" -> HomeRoute.AboutRepo
    "about_privacy" -> HomeRoute.AboutPrivacy
    "update" -> HomeRoute.Update
    "debug" -> HomeRoute.Debug
    "biometric" -> HomeRoute.Biometric
    else -> HomeRoute.Home
}

private val HomeBackStackSaver = listSaver<SnapshotStateList<NavKey>, String>(
    save = { stack -> stack.map { (it as HomeRoute).key() } },
    restore = { keys -> keys.map { homeRouteOf(it) as NavKey }.toMutableStateList() },
)

/** 组件二级页来源：直接由组件分类列表进入（返回列表），或从主页卡片跳转进入（返回主页）。 */
private const val COMPONENT_SOURCE_LIST = 0
private const val COMPONENT_SOURCE_HOME = 1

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
    val replayOnboarding: () -> Unit = {
        popToHome()
        tabRequest = 0
        onReplayOnboarding()
    }
    // 组件 Tab 选中项：-1 = 组件分类列表页（默认），0/1/2/3/4 = 校园卡 / 宿舍电表 / 用水码 / 校园 VPN / 桌面小部件子页。
    // 旧版本保存的 0/1/2 仍表示对应组件子页，语义兼容。
    var componentSelection by rememberSaveable { mutableIntStateOf(-1) }
    // 来源入口随 componentSelection 一起保存，进程重建/配置变化后仍能按来源返回。
    var componentSource by rememberSaveable { mutableIntStateOf(COMPONENT_SOURCE_LIST) }
    // 恢复的选中项越界（旧版本 / 异常状态）时清回列表页，避免隐藏底栏却无对应子页。
    LaunchedEffect(componentSelection) {
        if (componentSelection !in -1..4) {
            componentSelection = -1
            componentSource = COMPONENT_SOURCE_LIST
        }
    }
    // 从其它页面（课表 / 校园卡 / 用水码）的「前往登录」进入账号信息时为 true：
    // 登录流程结束（完成或关闭）后自动返回来源页面，从哪里跳转就回到哪里。
    var loginFlowActive by remember { mutableStateOf(false) }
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
                        componentSource = componentSource,
                        onComponentSourceChanged = { componentSource = it },
                        onOpenAccount = {
                            loginFlowActive = false
                            push(HomeRoute.Account)
                        },
                        onOpenLogin = {
                            loginFlowActive = true
                            push(HomeRoute.Account)
                        },
                        onOpenAppearance = { push(HomeRoute.Appearance) },
                        onOpenNotifications = { push(HomeRoute.Notifications) },
                        onOpenPrivacy = { push(HomeRoute.Privacy) },
                        onOpenDeveloper = { push(HomeRoute.Developer) },
                        onOpenApi = { push(HomeRoute.Api) },
                        // 不切 Tab：从主页点「关于 Nh」直接在当前页之上打开关于页，
                        // 返回时回到来源 Tab（主页仍为主页，设置仍为设置）。
                        onOpenAbout = { push(HomeRoute.About) },
                        onOpenUpdate = { push(HomeRoute.Update) },
                        onOpenBiometric = { push(HomeRoute.Biometric) },
                        onOpenSettings = { tabRequest = 3 },
                        hasOverlayRoute = backStack.size > 1,
                    )
                }

                entry<HomeRoute.Account>(swipeDismiss = swipeDismiss) {
                    AccountScreen(
                        state = state,
                        onBack = {
                            loginFlowActive = false
                            pop()
                        },
                        returnAfterLogin = loginFlowActive,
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
                        onOpenUpdate = { push(HomeRoute.Update) },
                    )
                }

                entry<HomeRoute.Update>(swipeDismiss = swipeDismiss) {
                    UpdateScreen(onBack = { pop() })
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

                entry<HomeRoute.Developer>(swipeDismiss = swipeDismiss) {
                    DeveloperOptionsScreen(
                        onBack = { pop() },
                        onOpenApi = { push(HomeRoute.Api) },
                        onOpenDebug = { push(HomeRoute.Debug) },
                        onReplayOnboarding = replayOnboarding,
                    )
                }

                entry<HomeRoute.Api>(swipeDismiss = swipeDismiss) {
                    ApiSettingsScreen(onBack = { pop() })
                }

                entry<HomeRoute.Biometric>(swipeDismiss = swipeDismiss) {
                    BiometricSettingsScreen(onBack = { pop() })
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
    componentSource: Int,
    onComponentSourceChanged: (Int) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenBiometric: () -> Unit,
    onOpenSettings: () -> Unit,
    hasOverlayRoute: Boolean,
) {
    val destinations = remember { BottomBarDestination.visible() }
    val componentsPageIndex = remember(destinations) { destinations.indexOf(BottomBarDestination.Components) }
    val homePageIndex = remember(destinations) { destinations.indexOf(BottomBarDestination.Home).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val scope = rememberCoroutineScope()
    // 首帧渲染完成后的空闲时段逐页预热其余主 Tab：把整页组合/measure 挪出切页动画，
    // 避免 HorizontalPager 在滑动首帧现场组合目标页造成 100ms+ 长帧。
    // beyondViewportPageCount 从 0 逐步提升到最后一页，保持每步只组合一页，且不拖慢冷启动首帧。
    var warmPages by remember { mutableIntStateOf(0) }
    val mainState = rememberMainPagerState(pagerState = pagerState, coroutineScope = scope, animatePageChanges = true)
    LaunchedEffect(destinations.size) {
        if (destinations.size <= 1) return@LaunchedEffect
        // 等冷启动首帧与首屏稳定后再开始预热，避免和用户刚启动就切 Tab 的动画撞车。
        // 组件 Tab 子页已按需懒组合，预热只组合轻量分类列表，600ms 起即可。
        delay(600)
        while (warmPages < destinations.size - 1) {
            // 用户正在滑动/切页或程序化切页动画期间暂停推进，直到页面停稳。
            while (pagerState.isScrollInProgress || mainState.isNavigating) {
                delay(120)
            }
            // 连续两帧间隔明显超过正常 vsync（约 20ms）说明主线程正吃紧，先让出再重试。
            val frame1 = withFrameNanos { it }
            val frame2 = withFrameNanos { it }
            if (frame2 - frame1 > 20_000_000L) {
                delay(200)
                continue
            }
            if (pagerState.isScrollInProgress || mainState.isNavigating) continue
            warmPages += 1
            // 每推进一页至少间隔 450ms，给组合/measure/绘制留出余量。
            delay(450)
        }
    }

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
    // 主界面返回：非首页 Tab 时回到主页；存在二级页 / 组件子页 / 选宿舍 Picker 时让给更上层处理。
    val isBackEnabled by remember(mainState, hasOverlayRoute, componentSelection, componentsPageIndex) {
        derivedStateOf {
            !hasOverlayRoute &&
                mainState.selectedPage != 0 &&
                !(componentsPageIndex >= 0 &&
                    mainState.selectedPage == componentsPageIndex &&
                    componentSelection in 0..4)
        }
    }
    val mainBackState = rememberPredictiveBackState()
    val mainBackPreview = remember { Animatable(0f, visibilityThreshold = 0.001f) }
    val reduceMotion = LocalReduceMotion.current
    val motion = LocalMotion.current
    // 预测性返回跟手预览：当前 Tab 页随手势轻微缩小 / 淡化 / 右移，松手后弹性回弹或随切页收回。
    val mainBackProgress: () -> Float = {
        val live = mainBackState.liveProgressOrNull
        if (live != null && !reduceMotion) live else mainBackPreview.value
    }
    PredictiveBackHandler(
        enabled = isBackEnabled,
        state = mainBackState,
        onBack = {
            val gesture = mainBackState.takeGestureProgress()
            if (gesture == null || reduceMotion) {
                mainState.animateToPage(0)
            } else {
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    mainBackPreview.snapTo(gesture)
                    mainState.animateToPage(0)
                    mainBackPreview.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = tweenMs(motion.fastMs, reduceMotion),
                            easing = motion.exitEasing,
                        ),
                    )
                }
            }
        },
        onBackCancelled = {
            val gesture = mainBackState.takeGestureProgress()
            if (gesture != null && !reduceMotion) {
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    mainBackPreview.snapTo(gesture)
                    mainBackPreview.animateTo(
                        targetValue = 0f,
                        animationSpec = motion.pageSpring,
                    )
                }
            }
        },
    )

    // 每个主 Tab 独立 ScrollBehavior
    val homeScrollBehavior = MiuixScrollBehavior()
    val cardScrollBehavior = MiuixScrollBehavior()
    val electricScrollBehavior = MiuixScrollBehavior()
    val waterScrollBehavior = MiuixScrollBehavior()
    val vpnScrollBehavior = MiuixScrollBehavior()
    val widgetScrollBehavior = MiuixScrollBehavior()

    val enableBlur = LocalEnableBlur.current
    val shaderSupported = isRuntimeShaderSupported()
    val floatingBottomBarStyle = themeState.floatingBottomBarStyle
    val navSafeBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    val bottomNavPadding = navSafeBottomPadding +
        if (floatingBottomBarStyle != 0) 96.dp else 72.dp
    // 组件二级页隐藏底栏后只保留系统安全区 + 24dp，避免沿用 96dp 底栏占位造成底部大片空白。
    val componentSubPageBottomPadding = navSafeBottomPadding + 24.dp

    var electricPickerOpen by remember { mutableStateOf(false) }
    val onPickerVisibilityChanged: (Boolean) -> Unit = remember { { electricPickerOpen = it } }
    var miuixTopHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val pageTopPadding = with(density) { miuixTopHeightPx.toDp() }
    // 每个主 Tab 页各自持有一个独立 backdrop：Miuix LayerBackdrop 只有一个录制 GraphicsLayer
    // 与一份 layerCoordinates，多个录制节点共用会在节点挂载/卸载切换时互相覆盖并清空坐标
    // （旧页 onDetach 会把新页刚写入的坐标清成 null，导致底栏/顶栏采样为空而透明）。
    // 各页互不共享、只在页面可见时录制，切换期间新旧两页各自录制自己那份。
    val homeBackdrop = rememberBlurBackdrop(enableBlur)
    val componentsBackdrop = rememberBlurBackdrop(enableBlur)
    val scheduleBackdrop = rememberBlurBackdrop(enableBlur)
    val settingsBackdrop = rememberBlurBackdrop(enableBlur)
    val pageBackdrops = remember(homeBackdrop, componentsBackdrop, scheduleBackdrop, settingsBackdrop) {
        listOf(homeBackdrop, componentsBackdrop, scheduleBackdrop, settingsBackdrop)
    }
    // 切页转场期间底栏需要横跨滑动中的两页，单一页面 backdrop 只能覆盖其中一半；
    // 用包住整个 Pager 视口的独立 backdrop 录制两页合成后的画面，仅在转场期间录制，
    // 停稳后立即撤销，避免常态额外 FBO 开销。Pager 内的模糊顶栏/预览采样的是各页自己的
    // backdrop，与本 backdrop 不是同一对象，不会自采样。
    val pagerBackdrop = rememberBlurBackdrop(enableBlur)
    val fallbackBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val homeBlurActive = homeBackdrop != null
    val barColor = if (homeBlurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    // 稳定化的页面回调，避免每次 HomeShell 重组都向子页面传新 lambda。
    val latestOnOpenAccount by rememberUpdatedState(onOpenAccount)
    val latestOnOpenLogin by rememberUpdatedState(onOpenLogin)
    val latestOnOpenAppearance by rememberUpdatedState(onOpenAppearance)
    val latestOnOpenNotifications by rememberUpdatedState(onOpenNotifications)
    val latestOnOpenPrivacy by rememberUpdatedState(onOpenPrivacy)
    val latestOnOpenDeveloper by rememberUpdatedState(onOpenDeveloper)
    val latestOnOpenApi by rememberUpdatedState(onOpenApi)
    val latestOnOpenAbout by rememberUpdatedState(onOpenAbout)
    val latestOnOpenUpdate by rememberUpdatedState(onOpenUpdate)
    val latestOnOpenBiometric by rememberUpdatedState(onOpenBiometric)
    val latestOnComponentSelectionChanged by rememberUpdatedState(onComponentSelectionChanged)
    val latestOnComponentSourceChanged by rememberUpdatedState(onComponentSourceChanged)
    val latestComponentSource by rememberUpdatedState(componentSource)
    val latestComponentSelection by rememberUpdatedState(componentSelection)
    val stableOnOpenAccount: () -> Unit = remember { { latestOnOpenAccount() } }
    val stableOnOpenLogin: () -> Unit = remember { { latestOnOpenLogin() } }
    val stableOnOpenAppearance: () -> Unit = remember { { latestOnOpenAppearance() } }
    val stableOnOpenNotifications: () -> Unit = remember { { latestOnOpenNotifications() } }
    val stableOnOpenPrivacy: () -> Unit = remember { { latestOnOpenPrivacy() } }
    val stableOnOpenDeveloper: () -> Unit = remember { { latestOnOpenDeveloper() } }
    val stableOnOpenApi: () -> Unit = remember { { latestOnOpenApi() } }
    val stableOnOpenAbout: () -> Unit = remember { { latestOnOpenAbout() } }
    val stableOnOpenUpdate: () -> Unit = remember { { latestOnOpenUpdate() } }
    val stableOnOpenBiometric: () -> Unit = remember { { latestOnOpenBiometric() } }
    // 从组件分类列表进入子页：记录来源 = 组件列表，返回时回分类列表。
    val selectComponent: (Int) -> Unit = remember {
        {
            latestOnComponentSourceChanged(COMPONENT_SOURCE_LIST)
            latestOnComponentSelectionChanged(it)
        }
    }
    // 从主页卡片进入组件子页：记录来源 = 主页，返回时清理选中项并切回主页 Tab。
    val openComponentFromHome: (Int) -> Unit = remember(mainState, componentsPageIndex) {
        { selection ->
            latestOnComponentSourceChanged(COMPONENT_SOURCE_HOME)
            latestOnComponentSelectionChanged(selection)
            if (componentsPageIndex >= 0) mainState.animateToPage(componentsPageIndex)
        }
    }
    // 组件二级页返回上一级：按来源入口退回（主页进入回主页，列表进入回分类列表）。
    val exitComponentSubPage: () -> Unit = remember(mainState, homePageIndex) {
        {
            val fromHome = latestComponentSource == COMPONENT_SOURCE_HOME
            latestOnComponentSelectionChanged(-1)
            latestOnComponentSourceChanged(COMPONENT_SOURCE_LIST)
            if (fromHome) mainState.animateToPage(homePageIndex)
        }
    }
    val openSettingsTab: () -> Unit = remember(mainState) { { mainState.animateToPage(3) } }
    val openSchedule: () -> Unit = remember(mainState) { { mainState.animateToPage(2) } }
    val openCampusCard: () -> Unit = remember(openComponentFromHome) { { openComponentFromHome(0) } }
    val openElectricity: () -> Unit = remember(openComponentFromHome) { { openComponentFromHome(1) } }
    val openWater: () -> Unit = remember(openComponentFromHome) { { openComponentFromHome(2) } }

    // 主 Tab 停稳/切换后校正状态：若组件选中项与 Pager 实际停稳页失配（如冷启动/恢复时
    // 页面恢复到其它 Tab 或 Pager 页码未同步），清掉陈旧的二级页选中项，避免残留隐藏状态。
    LaunchedEffect(pagerState, mainState, componentsPageIndex) {
        snapshotFlow {
            Triple(pagerState.settledPage, pagerState.isScrollInProgress, mainState.isNavigating)
        }.collect { (settled, scrolling, navigating) ->
            if (!scrolling && !navigating && componentsPageIndex >= 0) {
                if (settled != componentsPageIndex && latestComponentSelection in 0..4) {
                    latestOnComponentSelectionChanged(-1)
                    latestOnComponentSourceChanged(COMPONENT_SOURCE_LIST)
                }
            }
        }
    }
    val onExpandedHeight: (Int) -> Unit = remember {
        { h -> if (h > miuixTopHeightPx) miuixTopHeightPx = h }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val boxMaxWidth = maxWidth
        @Suppress("UNUSED_VARIABLE")
        val showRail = false
        val glassRail = showRail && themeState.blurMode == BlurMode.Progressive
        // showRail=false 时彻底跳过侧栏状态机、动画与 prefs 写回，避免启动期无意义的组合与磁盘写入。
        val glassRailState = if (showRail) {
            rememberGlassNavigationRailState(initialExpanded = !themeState.glassRailCollapsed)
        } else null
        val basicRailExpanded = !themeState.basicRailCollapsed
        val basicRailState = if (showRail) {
            rememberNavigationRailState(
                initialValue = if (basicRailExpanded) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
            )
        } else null
        if (showRail) {
            LaunchedEffect(glassRailState) {
                snapshotFlow { glassRailState?.expanded ?: false }.collect { themeState.setGlassRailExpanded(it) }
            }
            LaunchedEffect(basicRailExpanded) {
                if (basicRailState != null && basicRailState.isExpanded != basicRailExpanded) {
                    if (basicRailExpanded) basicRailState.expand() else basicRailState.collapse()
                }
            }
            LaunchedEffect(basicRailState) {
                snapshotFlow { basicRailState?.isExpanded ?: false }.collect { themeState.setBasicRailExpanded(it) }
            }
        }
        val basicRailProgress = if (showRail) {
            animateFloatAsState(
                targetValue = if (basicRailState?.isExpanded == true) 1f else 0f,
                animationSpec = if (reduceMotion) snap() else motion.contentSpring,
                label = "basicRailProgress",
            )
        } else null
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
            if (!showRail) Modifier else railInsetLayout {
                if (glassRail) glassRailState?.progress ?: 0f else basicRailProgress?.value ?: 0f
            }
        }
        val settledRailInsetModifier: Modifier = remember(showRail, glassRail, basicRailExpanded, glassRailState, railDensity) {
            if (!showRail) Modifier else railInsetLayout {
                if (glassRail) {
                    if (glassRailState?.expanded == true) 1f else 0f
                } else {
                    if (basicRailExpanded) 1f else 0f
                }
            }
        }
        val navInnerPadding = if (showRail) 0.dp else bottomNavPadding
        val componentSubPageActive by remember(pagerState, componentSelection, componentsPageIndex) {
            derivedStateOf {
                componentSelection in 0..4 &&
                    componentsPageIndex >= 0 &&
                    pagerState.currentPage == componentsPageIndex
            }
        }
        val hideBottomBar = componentSubPageActive || electricPickerOpen
        val componentsBottomPadding = if (componentSubPageActive) componentSubPageBottomPadding else navInnerPadding
        // 主 Tab Pager 是否处于手动拖动/程序化切页/回弹未停稳状态（含 currentPage 已翻转但
        // 偏移未归零的停稳瞬间），用于转场 backdrop 录制与底栏采样源切换，二者共用同一状态保证原子切换。
        val pagerTransitioningState = remember(pagerState, mainState) {
            derivedStateOf {
                pagerState.isScrollInProgress ||
                    mainState.isNavigating ||
                    abs(pagerState.currentPageOffsetFraction) > 0.0001f
            }
        }
        // 底栏采样源：转场中采样整视口转场 backdrop；停稳后采样停稳/当前页自己的 backdrop。
        val bottomBarBackdropState = remember(pagerState, pagerBackdrop, pageBackdrops, pagerTransitioningState) {
            derivedStateOf {
                if (pagerTransitioningState.value) pagerBackdrop
                else pageBackdrops.getOrNull(pagerState.currentPage)
            }
        }
        val railTitleAlpha: () -> Float = remember(showRail, glassRail, glassRailState) {
            val state = glassRailState
            if (showRail && glassRail && state != null) {
                { state.progress }
            } else {
                { 1f }
            }
        }
        val railObstruction: () -> Dp = remember(showRail, glassRail, glassRailState) {
            val state = glassRailState
            if (showRail && glassRail && state != null) {
                { 56.dp * (1f - state.progress) }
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
                    ActiveBackdropHost(
                        backdrop = pagerBackdrop?.takeIf { !showRail },
                        activeState = pagerTransitioningState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                    PagerScrollSemanticsGate(
                        pagerState = pagerState,
                        mainState = mainState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize(),
                            beyondViewportPageCount = warmPages,
                            // 组件二级页 / 选宿舍全屏页按二级页面处理：禁止横向滑动切换外层主 Tab，
                            // 避免在二级页内左右滑动误切到主页/课表/设置。
                            userScrollEnabled = !hideBottomBar,
                            overscrollEffect = null,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = pagerState,
                                snapAnimationSpec = PagerNavigationSpringSpec,
                            ),
                        ) { page ->
                            // 粗粒度可见性：只有停稳页（动画结束后停靠的页）保留语义与活跃副作用。
                            // 滚动/切页动画期间停在出发页或清空整棵语义树，避免每帧遍历语义树
                            // 与中途切换页面语义导致的 5–20ms 主线程阻塞。
                            val pageActiveState = remember(pagerState, page) {
                                derivedStateOf {
                                    page == pagerState.settledPage
                                }
                            }
                            // 本页 backdrop 录制活跃态：页面只要在 Pager 视口内可见就录制
                            // （停稳时仅当前页，拖动/切页动画期间滑动中的前后两页都录制）。
                            // 每页使用独立 backdrop，不存在多节点争用同一 GraphicsLayer 的坐标竞态。
                            val backdropActiveState = remember(pagerState, page) {
                                derivedStateOf {
                                    val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                    abs(position - page) < 1f
                                }
                            }
                            val pageActive = pageActiveState.value
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        // 主 Tab 预测性返回跟手预览（仅在当前非首页 Tab 上绘制，不触发重组）。
                                        if (page != 0 && page == pagerState.currentPage) {
                                            val p = mainBackProgress()
                                            if (p > 0f) {
                                                val scale = 1f - 0.05f * p
                                                scaleX = scale
                                                scaleY = scale
                                                alpha = 1f - 0.18f * p
                                                translationX = p * size.width * 0.06f
                                            }
                                        }
                                    }
                                    .then(
                                        if (!showRail) Modifier
                                        else if (pagerState.currentPage == page) liveRailInsetModifier
                                        else settledRailInsetModifier,
                                    )
                                    .then(
                                        if (pageActive) Modifier
                                        else Modifier.clearAndSetSemantics { invisibleToUser() },
                                    ),
                            ) {
                                CompositionLocalProvider(
                                    LocalScreenActive provides pageActiveState,
                                    LocalBackdropActive provides backdropActiveState,
                                    LocalRootBackdrop provides
                                        if (!showRail) pageBackdrops.getOrNull(page) else null,
                                ) {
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
                                        onExitSubPage = exitComponentSubPage,
                                        cardScrollBehavior = cardScrollBehavior,
                                        electricScrollBehavior = electricScrollBehavior,
                                        waterScrollBehavior = waterScrollBehavior,
                                        vpnScrollBehavior = vpnScrollBehavior,
                                        widgetScrollBehavior = widgetScrollBehavior,
                                        bottomContentPadding = componentsBottomPadding,
                                        pickerOpen = electricPickerOpen,
                                        onPickerVisibilityChanged = onPickerVisibilityChanged,
                                        onOpenLogin = stableOnOpenLogin,
                                    )
                                    BottomBarDestination.Schedule -> ScheduleScreen(
                                        scrollBehavior = null,
                                        topContentPadding = 0.dp,
                                        bottomContentPadding = navInnerPadding,
                                        onOpenSettings = openSettingsTab,
                                        onOpenLogin = stableOnOpenLogin,
                                    )
                                    BottomBarDestination.Settings -> SettingsScreen(
                                        state = state,
                                        onOpenAccount = stableOnOpenAccount,
                                        onOpenAppearance = stableOnOpenAppearance,
                                        onOpenNotifications = stableOnOpenNotifications,
                                        onOpenPrivacy = stableOnOpenPrivacy,
                                        onOpenDeveloper = stableOnOpenDeveloper,
                                        onOpenAbout = stableOnOpenAbout,
                                        onOpenUpdate = stableOnOpenUpdate,
                                        onOpenBiometric = stableOnOpenBiometric,
                                        bottomContentPadding = navInnerPadding,
                                    )
                                    null -> Unit
                                }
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
                    backdrop = homeBackdrop,
                    blurActive = homeBlurActive,
                    barColor = barColor,
                    liveRailInsetModifier = liveRailInsetModifier,
                    homeScrollBehavior = homeScrollBehavior,
                    onOpenSettings = openSettingsTab,
                    onExpandedHeight = onExpandedHeight,
                )

                if (!hideBottomBar) {
                    if (showRail) {
                        if (glassRail) {
                            glassRailState?.let { state ->
                                MiuixGlassNavigationRail(
                                    mainState = mainState,
                                    backdrop = railSampleBackdrop,
                                    destinations = destinations,
                                    state = state,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxHeight(),
                                )
                            }
                        } else {
                            basicRailState?.let { state ->
                                MiuixBasicNavigationRail(
                                    mainState = mainState,
                                    destinations = destinations,
                                    state = state,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxHeight(),
                                    containerColor = if (themeState.blurMode == BlurMode.Gaussian) Color.Transparent else MiuixTheme.colorScheme.surface,
                                    blurBackdrop = if (themeState.blurMode == BlurMode.Gaussian) railSampleBackdrop else null,
                                )
                            }
                        }
                    }
                }
                // 底栏独立做滑出/淡出：进入组件二级页时隐藏，返回分类列表后恢复；
                // 选宿舍 Picker 全屏时同样隐藏。
                AnimatedVisibility(
                    visible = !hideBottomBar && !showRail,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = if (reduceMotion) {
                        slideInVertically(animationSpec = snap()) { it } + fadeIn(snap())
                    } else {
                        slideInVertically(
                            animationSpec = tween(tweenMs(motion.fastMs, reduceMotion), easing = motion.enterEasing),
                        ) { it } + fadeIn(
                            tween(tweenMs(motion.fastMs, reduceMotion), easing = motion.enterEasing),
                        )
                    },
                    exit = if (reduceMotion) {
                        slideOutVertically(animationSpec = snap()) { it } + fadeOut(snap())
                    } else {
                        slideOutVertically(
                            animationSpec = tween(tweenMs(motion.fastMs, reduceMotion), easing = motion.exitEasing),
                        ) { it } + fadeOut(
                            tween(tweenMs(motion.fastMs, reduceMotion), easing = motion.exitEasing),
                        )
                    },
                ) {
                    val bottomBarBackdrop = bottomBarBackdropState.value
                    BottomBarMiuix(
                        mainState = mainState,
                        blurBackdrop = bottomBarBackdrop,
                        backdrop = bottomBarBackdrop ?: fallbackBackdrop,
                        destinations = destinations,
                    )
                }
            }
        }
    }
}

/**
 * 切页动画（Pager 滑动 / 程序化跳页过渡）期间临时清空 Pager 子树语义：
 * 无障碍服务开启时，Compose 会在每次布局变化时重建整棵语义节点映射并按滚动轴发送事件
 * （每次 1.7–20ms），是滚动动画掉帧的主要来源。停稳后恢复完整语义，不影响平常的无障碍读取。
 */
@Composable
private fun PagerScrollSemanticsGate(
    pagerState: androidx.compose.foundation.pager.PagerState,
    mainState: MainPagerState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scrolling by remember(pagerState, mainState) {
        derivedStateOf { pagerState.isScrollInProgress || mainState.isNavigating }
    }
    Box(
        modifier = modifier.then(
            if (scrolling) Modifier.clearAndSetSemantics {} else Modifier,
        ),
    ) {
        content()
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
                    val visible = homeVisible.value
                    alpha = if (visible) 1f else 0f
                    val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                    translationX = -position * widthPx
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
