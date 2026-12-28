package io.github.xinya28.Nh.ui.page

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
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
import io.github.xinya28.Nh.ui.screens.CampusCardScreen
import io.github.xinya28.Nh.ui.screens.DashboardScreen
import io.github.xinya28.Nh.ui.screens.DebugScreen
import io.github.xinya28.Nh.ui.screens.ElectricityScreen
import io.github.xinya28.Nh.ui.screens.NotificationSettingsScreen
import io.github.xinya28.Nh.ui.screens.OtherSettingsScreen
import io.github.xinya28.Nh.ui.screens.PrivacyPermissionsScreen
import io.github.xinya28.Nh.ui.screens.ScheduleScreen
import io.github.xinya28.Nh.ui.screens.SettingsScreen
import io.github.xinya28.Nh.ui.screens.VpnScreen
import io.github.xinya28.Nh.ui.screens.WaterCodeScreen
import io.github.xinya28.Nh.ui.theme.BlurMode
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.LocalPopupMaterial
import io.github.xinya28.Nh.ui.theme.PopupMaterial
import io.github.xinya28.Nh.ui.theme.UiThemeState
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.DualPaneDividerWidth
import io.github.xinya28.Nh.ui.util.clipHorizontallyToBounds
import io.github.xinya28.Nh.ui.util.LocalBarExtraTopInset
import io.github.xinya28.Nh.ui.util.SettingsDualPaneMinWidth
import io.github.xinya28.Nh.ui.util.calculateDualPaneMasterWidth
import io.github.xinya28.Nh.ui.util.LocalBarCollapsedRailObstruction
import io.github.xinya28.Nh.ui.util.LocalPopupMenuBackdrop
import io.github.xinya28.Nh.ui.util.LocalRailTitleAlpha
import io.github.xinya28.Nh.ui.util.LocalTopLayer
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.PopupBackdropDemand
import io.github.xinya28.Nh.ui.util.PopupBackdropHolder
import io.github.xinya28.Nh.ui.util.TopLayerHost
import io.github.xinya28.Nh.ui.util.TopLayerState
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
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
    data object AboutLicenses : HomeRoute
    data object AboutRepo : HomeRoute
    data object AboutPrivacy : HomeRoute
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
    HomeRoute.AboutLicenses -> "about_licenses"
    HomeRoute.AboutRepo -> "about_repo"
    HomeRoute.AboutPrivacy -> "about_privacy"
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

/** 设置分栏详情栈的保存器（路由键与主页路由共用映射）。 */
private val SettingsDetailStackSaver = listSaver<SnapshotStateList<NavKey>, String>(
    save = { stack -> stack.map { (it as HomeRoute).key() } },
    restore = { keys -> keys.map { homeRouteOf(it) as NavKey }.toMutableStateList() },
)

/** 属于设置分栏详情区的子路由。 */
private val settingsPaneRoutes: Set<HomeRoute> = setOf(
    HomeRoute.Account,
    HomeRoute.Notifications,
    HomeRoute.Privacy,
    HomeRoute.Other,
    HomeRoute.Appearance,
    HomeRoute.Debug,
    HomeRoute.About,
    HomeRoute.AboutLicenses,
    HomeRoute.AboutRepo,
    HomeRoute.AboutPrivacy,
    HomeRoute.Api,
    HomeRoute.Vpn,
    HomeRoute.Water,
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

    val settingsDetailStack = rememberSaveable(saver = SettingsDetailStackSaver) {
        mutableStateListOf<NavKey>()
    }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    // 设置页宽屏 master-detail：与 XMillet SettingsDualPaneMinWidth 同口径（settings 页为全屏 route，不扣侧栏宽度）。
    @Suppress("UNUSED_VARIABLE")
    val isSettingsDualPane = false
    val settingsMasterWidth = calculateDualPaneMasterWidth(screenWidth)

    fun push(route: HomeRoute) {
        if (route !in backStack) backStack.add(route)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun popToHome() {
        settingsDetailStack.clear()
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun pushSettings(route: HomeRoute) {
        if (isSettingsDualPane && backStack.lastOrNull() == HomeRoute.Settings) {
            if (route !in settingsDetailStack) settingsDetailStack.add(route)
        } else {
            push(route)
        }
    }

    fun popSettings() {
        if (isSettingsDualPane && backStack.lastOrNull() == HomeRoute.Settings) {
            if (settingsDetailStack.isNotEmpty()) {
                settingsDetailStack.removeAt(settingsDetailStack.lastIndex)
            } else {
                pop()
            }
        } else {
            pop()
        }
    }

    LaunchedEffect(isSettingsDualPane) {
        if (isSettingsDualPane) {
            val settingsIndex = backStack.indexOf(HomeRoute.Settings)
            if (settingsIndex >= 0 && backStack.size > settingsIndex + 1) {
                val suffix = backStack.drop(settingsIndex + 1).filterIsInstance<HomeRoute>()
                if (suffix.isNotEmpty() && suffix.all { it in settingsPaneRoutes }) {
                    settingsDetailStack.clear()
                    settingsDetailStack.addAll(suffix)
                    while (backStack.size > settingsIndex + 1) backStack.removeAt(backStack.lastIndex)
                }
            }
        } else if (settingsDetailStack.isNotEmpty()) {
            settingsDetailStack.forEach { if (it !in backStack) backStack.add(it) }
            settingsDetailStack.clear()
        }
    }

    var tabRequest by remember { mutableStateOf<Int?>(null) }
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
                onBack = {
                    if (isSettingsDualPane && backStack.lastOrNull() == HomeRoute.Settings && settingsDetailStack.isNotEmpty()) {
                        popSettings()
                    } else {
                        pop()
                    }
                },
            ) {
                entry<HomeRoute.Home>(swipeDismiss = NavSwipeDirection.None) {
                    HomeShell(
                        state = state,
                        themeState = themeState,
                        tabRequest = tabRequest,
                        onTabRequestConsumed = { tabRequest = null },
                        onOpenSettings = { push(HomeRoute.Settings) },
                        onOpenApi = { push(HomeRoute.Api) },
                        onOpenWater = { push(HomeRoute.Water) },
                    )
                }

                entry<HomeRoute.Settings>(swipeDismiss = swipeDismiss) {
                    val replayFromSettings = {
                        popToHome()
                        onReplayOnboarding()
                    }
                    if (isSettingsDualPane) {
                        val railObstructionNow = LocalBarCollapsedRailObstruction.current
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .width(settingsMasterWidth)
                                    .fillMaxHeight()
                                    .clipHorizontallyToBounds(),
                            ) {
                                SettingsScreen(
                                    state = state,
                                    onBack = { pop() },
                                    onOpenAccount = { pushSettings(HomeRoute.Account) },
                                    onOpenAppearance = { pushSettings(HomeRoute.Appearance) },
                                    onOpenNotifications = { pushSettings(HomeRoute.Notifications) },
                                    onOpenPrivacy = { pushSettings(HomeRoute.Privacy) },
                                    onOpenOther = { pushSettings(HomeRoute.Other) },
                                    onOpenAbout = { pushSettings(HomeRoute.About) },
                                    onReplayOnboarding = replayFromSettings,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(DualPaneDividerWidth)
                                    .fillMaxHeight()
                                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipHorizontallyToBounds(),
                            ) {
                                if (settingsDetailStack.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.main_choose_settings_item),
                                            fontSize = 15.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                } else {
                                    CompositionLocalProvider(
                                        LocalBarExtraTopInset provides railObstructionNow,
                                        LocalRailTitleAlpha provides { 1f },
                                    ) {
                                        NavDisplay(
                                            backStack = settingsDetailStack,
                                            modifier = Modifier.fillMaxSize(),
                                            effects = NavDisplayEffects(
                                                cornerClipRadius = navCornerRadius,
                                                cornerClipMode = cornerClipMode,
                                            ),
                                            transition = navTransition,
                                            onBack = { popSettings() },
                                        ) {
                                            entry<HomeRoute.Account>(swipeDismiss = swipeDismiss) {
                                                AccountScreen(
                                                    state = state,
                                                    onBack = { popSettings() },
                                                    onReplayOnboarding = replayFromSettings,
                                                )
                                            }
                                            entry<HomeRoute.Notifications>(swipeDismiss = swipeDismiss) {
                                                NotificationSettingsScreen(state = state, onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Privacy>(swipeDismiss = swipeDismiss) {
                                                PrivacyPermissionsScreen(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Other>(swipeDismiss = swipeDismiss) {
                                                OtherSettingsScreen(
                                                    onBack = { popSettings() },
                                                    onOpenApi = { pushSettings(HomeRoute.Api) },
                                                    onOpenVpn = { pushSettings(HomeRoute.Vpn) },
                                                    onReplayOnboarding = replayFromSettings,
                                                    onOpenDebug = { pushSettings(HomeRoute.Debug) },
                                                )
                                            }
                                            entry<HomeRoute.About>(swipeDismiss = swipeDismiss) {
                                                AboutScreen(
                                                    onBack = { popSettings() },
                                                    onOpenLicenses = { pushSettings(HomeRoute.AboutLicenses) },
                                                    onOpenRepo = { pushSettings(HomeRoute.AboutRepo) },
                                                    onOpenPrivacy = { pushSettings(HomeRoute.AboutPrivacy) },
                                                )
                                            }
                                            entry<HomeRoute.AboutLicenses>(swipeDismiss = swipeDismiss) {
                                                AboutLicensesPage(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.AboutRepo>(swipeDismiss = swipeDismiss) {
                                                AboutRepoPage(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.AboutPrivacy>(swipeDismiss = swipeDismiss) {
                                                AboutPrivacyPage(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Debug>(swipeDismiss = swipeDismiss) {
                                                DebugScreen(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Appearance>(swipeDismiss = swipeDismiss) {
                                                AppearanceScreen(state = state, onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Vpn>(swipeDismiss = swipeDismiss) {
                                                VpnScreen(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Api>(swipeDismiss = swipeDismiss) {
                                                ApiSettingsScreen(onBack = { popSettings() })
                                            }
                                            entry<HomeRoute.Water>(swipeDismiss = swipeDismiss) {
                                                WaterCodeScreen(
                                                    onBack = { popSettings() },
                                                    onOpenCampusCard = {
                                                        tabRequest = 2
                                                        popToHome()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        SettingsScreen(
                            state = state,
                            onBack = { pop() },
                            onOpenAccount = { push(HomeRoute.Account) },
                            onOpenAppearance = { push(HomeRoute.Appearance) },
                            onOpenNotifications = { push(HomeRoute.Notifications) },
                            onOpenPrivacy = { push(HomeRoute.Privacy) },
                            onOpenOther = { push(HomeRoute.Other) },
                            onOpenAbout = { push(HomeRoute.About) },
                            onReplayOnboarding = replayFromSettings,
                        )
                    }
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

                entry<HomeRoute.Other>(swipeDismiss = swipeDismiss) {
                    OtherSettingsScreen(
                        onBack = { pop() },
                        onOpenApi = { push(HomeRoute.Api) },
                        onOpenVpn = { push(HomeRoute.Vpn) },
                        onReplayOnboarding = {
                            popToHome()
                            onReplayOnboarding()
                        },
                        onOpenDebug = { push(HomeRoute.Debug) },
                    )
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

                entry<HomeRoute.Water>(swipeDismiss = swipeDismiss) {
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
    onOpenSettings: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenWater: () -> Unit,
) {
    val destinations = remember { BottomBarDestination.visible() }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val scope = rememberCoroutineScope()
    val mainState = rememberMainPagerState(pagerState = pagerState, coroutineScope = scope, animatePageChanges = true)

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
    // 主界面返回：非首页 Tab 时回到主页，子页/首页交给 NavDisplay / 系统处理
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
    // 稳定化的页面回调与高度回调，避免每次 HomeShell 重组都向子页面传新 lambda。
    val latestOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val latestOnOpenApi by rememberUpdatedState(onOpenApi)
    val latestOnOpenWater by rememberUpdatedState(onOpenWater)
    val stableOnOpenSettings: () -> Unit = remember { { latestOnOpenSettings() } }
    val stableOnOpenApi: () -> Unit = remember { { latestOnOpenApi() } }
    val stableOnOpenWater: () -> Unit = remember { { latestOnOpenWater() } }
    val openSchedule: () -> Unit = remember(mainState) { { mainState.animateToPage(1) } }
    val openCampusCard: () -> Unit = remember(mainState) { { mainState.animateToPage(2) } }
    val openElectricity: () -> Unit = remember(mainState) { { mainState.animateToPage(3) } }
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
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (!showRail && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                            beyondViewportPageCount = 0,
                            overscrollEffect = null,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = pagerState,
                                snapAnimationSpec = PagerNavigationSpringSpec,
                            ),
                        ) { page ->
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (!showRail) Modifier
                                        else if (pagerState.currentPage == page) liveRailInsetModifier
                                        else settledRailInsetModifier,
                                    ),
                            ) {
                                when (destinations.getOrNull(page)) {
                                    BottomBarDestination.Home -> DashboardScreen(
                                        scrollBehavior = homeScrollBehavior,
                                        topContentPadding = pageTopPadding,
                                        bottomContentPadding = navInnerPadding,
                                        state = state,
                                        onOpenSettings = stableOnOpenSettings,
                                        onOpenSchedule = openSchedule,
                                        onOpenCampusCard = openCampusCard,
                                        onOpenElectricity = openElectricity,
                                        onOpenApi = stableOnOpenApi,
                                        onOpenWater = stableOnOpenWater,
                                    )
                                    BottomBarDestination.Schedule -> ScheduleScreen(
                                        scrollBehavior = null,
                                        topContentPadding = 0.dp,
                                        bottomContentPadding = navInnerPadding,
                                        onOpenSettings = stableOnOpenSettings,
                                    )
                                    BottomBarDestination.CampusCard -> CampusCardScreen(
                                        scrollBehavior = cardScrollBehavior,
                                        topContentPadding = pageTopPadding,
                                        bottomContentPadding = navInnerPadding,
                                        pagerState = pagerState,
                                        pagerPage = page,
                                    )
                                    BottomBarDestination.Electricity -> ElectricityScreen(
                                        scrollBehavior = electricScrollBehavior,
                                        topContentPadding = pageTopPadding,
                                        bottomContentPadding = navInnerPadding,
                                        onPickerVisibilityChanged = onPickerVisibilityChanged,
                                    )
                                    null -> Unit
                                }
                            }
                        }
                    }
                }

                // 顶栏覆盖层：位于内容 layerBackdrop 录制范围之外，按 Pager 偏移随页滑动。
                // 常驻组合（选宿舍弹层打开时移出屏幕隐藏），避免切换页面时首次组合顶栏掉帧。
                val widthPx = with(density) { boxMaxWidth.toPx() }
                TopBarOverlay(
                    pagerState = pagerState,
                    widthPx = widthPx,
                    backdrop = backdrop,
                    blurActive = blurActive,
                    barColor = barColor,
                    liveRailInsetModifier = liveRailInsetModifier,
                    homeScrollBehavior = homeScrollBehavior,
                    cardScrollBehavior = cardScrollBehavior,
                    electricScrollBehavior = electricScrollBehavior,
                    hiddenState = rememberUpdatedState(electricPickerOpen),
                    onOpenSettings = stableOnOpenSettings,
                    onExpandedHeight = onExpandedHeight,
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
    cardScrollBehavior: ScrollBehavior,
    electricScrollBehavior: ScrollBehavior,
    hiddenState: androidx.compose.runtime.State<Boolean>,
    onOpenSettings: () -> Unit,
    onExpandedHeight: (Int) -> Unit,
) {
    // 当前与视口相交的页位掩码（静止只含当前页，滑动时包含相邻页）。
    // 三个顶栏常驻组合，只在绘制阶段读取掩码控制 alpha，避免切换/路过时首次组合顶栏掉帧。
    val topBarVisiblePages = remember(pagerState) {
        derivedStateOf {
            val current = pagerState.currentPage.coerceIn(0, pagerState.pageCount - 1)
            val offset = pagerState.currentPageOffsetFraction
            var mask = 1 shl current
            if (offset > 0f) mask = mask or (1 shl (current + 1).coerceAtMost(pagerState.pageCount - 1))
            if (offset < 0f) mask = mask or (1 shl (current - 1).coerceAtLeast(0))
            mask
        }
    }
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .then(liveRailInsetModifier),
    ) {
        // 顶栏常驻组合，只在绘制阶段按可见页掩码控制 alpha，避免切换/路过时首次组合 GlassTopAppBar 掉帧。
        MiuixTabTopBarSlot(
            page = 0, pagerState = pagerState, title = "NNU Helper",
            pageWidthPx = widthPx, backdrop = backdrop, blurActive = blurActive,
            barColor = barColor, scrollBehavior = homeScrollBehavior,
            visiblePagesState = topBarVisiblePages,
            hiddenState = hiddenState,
            onOpenSettings = onOpenSettings, onExpandedHeight = onExpandedHeight,
        )
        // 顶栏覆盖层与页面共用 liveRailInsetModifier：侧栏展开时整体右让，
        // 标题由 MilletTopAppBar 消费 LocalRailTitleAlpha 淡出，收起态胶囊遮挡由 GlassBars 处理。
        MiuixTabTopBarSlot(
            page = 2, pagerState = pagerState, title = stringResource(R.string.main_top_bar_campus_card),
            pageWidthPx = widthPx, backdrop = backdrop, blurActive = blurActive,
            barColor = barColor, scrollBehavior = cardScrollBehavior,
            visiblePagesState = topBarVisiblePages,
            hiddenState = hiddenState,
            onOpenSettings = onOpenSettings, onExpandedHeight = onExpandedHeight,
        )
        MiuixTabTopBarSlot(
            page = 3, pagerState = pagerState, title = stringResource(R.string.main_top_bar_electricity),
            pageWidthPx = widthPx, backdrop = backdrop, blurActive = blurActive,
            barColor = barColor, scrollBehavior = electricScrollBehavior,
            visiblePagesState = topBarVisiblePages,
            hiddenState = hiddenState,
            onOpenSettings = onOpenSettings, onExpandedHeight = onExpandedHeight,
        )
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
    pagerState: androidx.compose.foundation.pager.PagerState,
    title: String,
    pageWidthPx: Float,
    backdrop: LayerBackdrop?,
    blurActive: Boolean,
    barColor: Color,
    scrollBehavior: ScrollBehavior,
    visiblePagesState: androidx.compose.runtime.State<Int>,
    hiddenState: androidx.compose.runtime.State<Boolean>,
    onOpenSettings: () -> Unit,
    onExpandedHeight: (Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val hidden = hiddenState.value
                val visible = !hidden && (visiblePagesState.value and (1 shl page)) != 0
                alpha = if (visible) 1f else 0f
                val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                // 选宿舍弹层打开时移出屏幕，避免不可见顶栏参与命中与无障碍节点。
                translationX = if (hidden) pageWidthPx * 4f else (page - position) * pageWidthPx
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
