package io.github.xinya28.Nh.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.LocalMotion
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.ActiveBackdropHost
import io.github.xinya28.Nh.ui.util.LocalBackdropActive
import io.github.xinya28.Nh.ui.util.LocalComponentReveal
import io.github.xinya28.Nh.ui.util.LocalRootBackdrop
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.PredictiveBackHandler
import io.github.xinya28.Nh.ui.util.PredictiveBackState
import io.github.xinya28.Nh.ui.util.rememberPredictiveBackState
import io.github.xinya28.Nh.ui.util.SecureScreenWhenSettled
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * 组件分类入口页真实规格来源（HyperOS 3 / com.android.settings）：
 * - 图标：`res/drawable/ic_battery_settings.xml`、`res/drawable/ic_settings_nfc_payment.xml` 等，
 *   统一为 28×28dp 自包含 vector：第一层整块超椭圆底色，第二层 `#FFFFFF` glyph；
 *   主色板日夜相同：蓝 `#3482FF`、绿 `#1DCD3A`（无 night 变体）。
 * - 行布局：`miuix_preference_settings_main_layout.xml`，minHeight 56dp，上下 padding 14dp，
 *   paddingStart 13dp / paddingEnd 16dp；图标容器 34dp（28dp 图标居中），图标与标题间距 13dp；
 *   标题 17sp Medium；右侧 chevron 10×16dp（`miuix_appcompat_intent_arrow_right`），
 *   颜色取 octonary（onSurface 约 30% alpha）；同行无分隔线。
 * - 卡片组：圆角 20dp，水平 margin 12dp，上下 margin 6dp。
 */
/**
 * 组件 Tab：小米 HyperOS 设置风格「分类入口页 → 子页面」。
 *
 * - [selected] = -1：组件分类列表页（大标题「组件」+ 单张圆角卡片三行入口）。
 * - [selected] = 0/1/2：对应组件子页（校园卡 / 宿舍电表 / 用水码），顶栏为二级页样式
 *   （返回按钮回到分类列表页），系统返回键同样先回到分类列表。
 * - 顶栏由本页统一提供；[pickerOpen] 为 true 时隐藏，让电费页的选宿舍
 *   PickerScreen（自带 Scaffold 顶栏）铺满整屏。
 * - 防截屏由本页按外层 Pager 是否停稳统一控制，嵌入的子页不再各自切换 FLAG_SECURE。
 */
@Composable
fun ComponentsScreen(
    pagerState: PagerState,
    pagerPage: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    onExitSubPage: () -> Unit,
    cardScrollBehavior: ScrollBehavior,
    electricScrollBehavior: ScrollBehavior,
    waterScrollBehavior: ScrollBehavior,
    vpnScrollBehavior: ScrollBehavior,
    bottomContentPadding: Dp,
    pickerOpen: Boolean,
    onPickerVisibilityChanged: (Boolean) -> Unit,
    onOpenLogin: () -> Unit,
) {
    SecureScreenWhenSettled(pagerState, pagerPage, enabled = true)

    val hostActiveState = LocalScreenActive.current
    val backdropActiveState = LocalBackdropActive.current
    val enableBlur = LocalEnableBlur.current
    val rootBackdrop = LocalRootBackdrop.current
    val localBackdrop = rememberBlurBackdrop(enableBlur && rootBackdrop == null)
    val backdrop = rootBackdrop ?: localBackdrop
    val blurActive = backdrop != null
    val recordBackdrop = rootBackdrop ?: localBackdrop
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val title = stringResource(R.string.main_components_title)
    val subPage = selected in 0..3

    // 分类列表页 ↔ 二级页转场进度：0 = 分类列表，1 = 当前二级页。
    // 只在列表层级切换时驱动，二级页之间切换（0/1/2/3）保持 1，不会重复播放转场。
    val motion = LocalMotion.current
    val reduceMotion = LocalReduceMotion.current
    val reveal = remember { Animatable(if (subPage) 1f else 0f) }
    LaunchedEffect(subPage) {
        reveal.animateTo(
            targetValue = if (subPage) 1f else 0f,
            animationSpec = if (reduceMotion) snap() else motion.pageSpring,
        )
    }
    // 二级页退场期间 selected 已变回 -1，仍需记住最后显示的二级页完成反向动画。
    var lastSubPage by remember { mutableIntStateOf(if (selected in 0..3) selected else -1) }
    // 已访问过的子页位掩码：按需懒组合，访问后常驻以保留切换与退场动画。
    var visitedMask by rememberSaveable {
        mutableIntStateOf(if (selected in 0..3) 1 shl selected else 0)
    }
    LaunchedEffect(selected) {
        if (selected in 0..3) {
            lastSubPage = selected
            visitedMask = visitedMask or (1 shl selected)
        }
    }
    // 同帧包含当前 selected，首次点开子页立即进入组合，不等 LaunchedEffect。
    val composedMask = visitedMask or (if (selected in 0..3) 1 shl selected else 0)
    val shownSubPage = if (subPage) selected else lastSubPage
    val backState = rememberPredictiveBackState()
    val backScope = rememberCoroutineScope()
    // 预测性返回手势：0 = 分类列表，1 = 二级页；手势中跟手从 1 收到 0，取消回弹到 1。
    val revealProgress: () -> Float = {
        val live = if (reduceMotion) null else backState.liveProgressOrNull
        if (live != null) (1f - live).coerceIn(0f, 1f) else reveal.value
    }

    // 分类列表页独立的滚动状态（大标题折叠跟随列表滚动）。
    val listScrollBehavior = MiuixScrollBehavior()
    val listScrollState = rememberScrollState()

    val activeScrollBehavior = when (selected) {
        0 -> cardScrollBehavior
        1 -> electricScrollBehavior
        2 -> waterScrollBehavior
        3 -> vpnScrollBehavior
        else -> listScrollBehavior
    }
    val componentTitle = when (selected) {
        0 -> stringResource(R.string.main_component_card)
        1 -> stringResource(R.string.main_component_electricity)
        2 -> stringResource(R.string.main_component_water)
        else -> stringResource(R.string.main_component_vpn)
    }

    // 子页按返回键先回到分类列表页（不能影响其它 Tab 与选宿舍 Picker 的返回）。
    // 仅在组件 Tab 活跃且处于子页时启用；后组合的返回处理器优先级更高，
    // pickerOpen 时交由 ElectricityScreen 自己的预测性返回处理器处理逐级返回。
    ComponentBackHandler(
        enabled = subPage && !pickerOpen,
        hostActiveState = hostActiveState,
        state = backState,
        onBack = {
            val gesture = backState.takeGestureProgress()
            if (gesture == null || reduceMotion) {
                onExitSubPage()
            } else {
                // 先把退场动画起点对齐到跟手位置，避免松手后先跳回 1 再重播退场。
                backScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    reveal.snapTo((1f - gesture).coerceIn(0f, 1f))
                    onExitSubPage()
                }
            }
        },
        onBackCancelled = {
            val gesture = backState.takeGestureProgress()
            if (gesture != null && !reduceMotion && subPage) {
                backScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    reveal.snapTo((1f - gesture).coerceIn(0f, 1f))
                    reveal.animateTo(1f, animationSpec = motion.pageSpring)
                }
            }
        },
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!pickerOpen) {
                BlurredBar(backdrop = backdrop, blurActive = blurActive) {
                    if (subPage) {
                        // 二级页顶栏：返回按钮 + 组件名称小标题。
                        MilletTopAppBar(
                            title = componentTitle,
                            color = barColor,
                            scrollBehavior = activeScrollBehavior,
                            contentScrolledSignal = { activeScrollBehavior.state.collapsedFraction > 0f },
                            navigationIcon = {
                                BarIconButton(
                                    icon = AppSymbol.Back,
                                    contentDescription = stringResource(R.string.stg_back),
                                    onClick = onExitSubPage,
                                )
                            },
                        )
                    } else {
                        // 分类列表根页顶栏：大标题「组件」，无返回按钮（与设置 Tab 根页一致）。
                        MilletTopAppBar(
                            title = title,
                            largeTitle = title,
                            color = barColor,
                            scrollBehavior = listScrollBehavior,
                            contentScrolledSignal = { listScrollState.value > 0 },
                        )
                    }
                }
            }
        },
    ) { padding ->
        ActiveBackdropHost(
            backdrop = recordBackdrop,
            activeState = if (rootBackdrop != null) backdropActiveState else null,
            modifier = Modifier.fillMaxSize(),
        ) {
            val contentTopPadding = padding.calculateTopPadding()
            CompositionLocalProvider(LocalComponentReveal provides reveal) {
            // 子页按需懒组合、访问后常驻：未访问过的子页不进入组合（不创建 derivedStateOf、
            // SegmentHost 与 Screen），避免首次预热/切入组件 Tab 时同时组合 4 个重页造成长帧；
            // 访问过的页保持常驻，非当前子页透明度置 0、清空语义并吞掉指针事件，
            // 且通过 LocalScreenActive 停掉加载/轮询。
            if (composedMask and (1 shl 0) != 0) {
                val cardActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 0 } }
                SegmentHost(
                    activeState = cardActive,
                    visible = shownSubPage == 0,
                    front = selected == 0,
                    reveal = revealProgress,
                ) {
                    CampusCardScreen(
                        scrollBehavior = cardScrollBehavior,
                        topContentPadding = contentTopPadding,
                        bottomContentPadding = bottomContentPadding,
                        pagerState = pagerState,
                        pagerPage = pagerPage,
                        embedded = true,
                        onOpenLogin = onOpenLogin,
                    )
                }
            }
            if (composedMask and (1 shl 1) != 0) {
                val electricActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 1 } }
                SegmentHost(
                    activeState = electricActive,
                    visible = shownSubPage == 1,
                    front = selected == 1,
                    reveal = revealProgress,
                ) {
                    ElectricityScreen(
                        scrollBehavior = electricScrollBehavior,
                        topContentPadding = contentTopPadding,
                        bottomContentPadding = bottomContentPadding,
                        onPickerVisibilityChanged = onPickerVisibilityChanged,
                    )
                }
            }
            if (composedMask and (1 shl 2) != 0) {
                val waterActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 2 } }
                SegmentHost(
                    activeState = waterActive,
                    visible = shownSubPage == 2,
                    front = selected == 2,
                    reveal = revealProgress,
                ) {
                    WaterCodeScreen(
                        onBack = {},
                        onOpenLogin = onOpenLogin,
                        embedded = true,
                        scrollBehavior = waterScrollBehavior,
                        topContentPadding = contentTopPadding,
                        bottomContentPadding = bottomContentPadding,
                    )
                }
            }
            if (composedMask and (1 shl 3) != 0) {
                val vpnActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 3 } }
                SegmentHost(
                    activeState = vpnActive,
                    visible = shownSubPage == 3,
                    front = selected == 3,
                    reveal = revealProgress,
                ) {
                    VpnScreen(
                        onBack = {},
                        embedded = true,
                        scrollBehavior = vpnScrollBehavior,
                        topContentPadding = contentTopPadding,
                        bottomContentPadding = bottomContentPadding,
                    )
                }
            }
            // 分类列表页常驻组合以便播放入场/退场动画；打开二级页后清空语义并吞掉指针，
            // 由当前二级页承接交互。返回列表时二级页同样立即失活。
            ComponentCategoryList(
                topPadding = contentTopPadding,
                bottomPadding = bottomContentPadding,
                scrollState = listScrollState,
                scrollBehavior = listScrollBehavior,
                interactive = !subPage,
                reveal = revealProgress,
                onOpen = onSelect,
            )
            }
        }
    }
}

/** 组件分类列表页：小米 HyperOS 3 设置风格分类卡片 + 三行入口。 */
@Composable
private fun ComponentCategoryList(
    topPadding: Dp,
    bottomPadding: Dp,
    scrollState: ScrollState,
    scrollBehavior: ScrollBehavior,
    interactive: Boolean,
    reveal: () -> Float,
    onOpen: (Int) -> Unit,
) {
    val tailPadding = if (bottomPadding > 0.dp) {
        bottomPadding + 24.dp
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
            24.dp
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (interactive) 1f else 0f)
            .graphicsLayer {
                val p = reveal()
                alpha = 1f - p
                translationX = -p * size.width * 0.08f
            }
            .then(if (interactive) Modifier else Modifier.clearAndSetSemantics { invisibleToUser() })
            .then(
                if (interactive) Modifier
                else Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                },
            )
            .scrollEndHaptic()
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(scrollState, overscrollEffect = null)
            .padding(top = topPadding),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 6.dp, bottom = 6.dp),
            cornerRadius = 20.dp,
        ) {
            ComponentEntryRow(
                title = stringResource(R.string.main_component_card),
                icon = AppSymbol.CampusCardSettings,
                onClick = { onOpen(0) },
            )
            ComponentEntryRow(
                title = stringResource(R.string.main_component_electricity),
                icon = AppSymbol.ElectricitySettings,
                onClick = { onOpen(1) },
            )
            ComponentEntryRow(
                title = stringResource(R.string.main_component_water),
                icon = AppSymbol.WaterSettings,
                onClick = { onOpen(2) },
            )
            ComponentEntryRow(
                title = stringResource(R.string.main_component_vpn),
                icon = AppSymbol.VpnSettings,
                onClick = { onOpen(3) },
            )
        }
        Spacer(Modifier.height(tailPadding))
    }
}

private val EntrySinkFeedback = SinkFeedback()

@Composable
private fun ComponentEntryRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(
                interactionSource = interactionSource,
                indication = EntrySinkFeedback,
                delay = null,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                onClick = onClick,
            )
            .heightIn(min = 56.dp)
            .padding(start = 13.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.width(13.dp))
        Text(
            text = title,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = AppSymbol.SettingsArrow,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.3f),
            modifier = Modifier.size(width = 10.dp, height = 16.dp),
        )
    }
}

/** 组件子页返回键处理：活跃状态读取收窄在本组件内，避免切 Tab 时整页重组。 */
@Composable
private fun ComponentBackHandler(
    enabled: Boolean,
    hostActiveState: State<Boolean>,
    state: PredictiveBackState,
    onBack: () -> Unit,
    onBackCancelled: () -> Unit,
) {
    PredictiveBackHandler(
        enabled = enabled && hostActiveState.value,
        state = state,
        onBack = onBack,
        onBackCancelled = onBackCancelled,
    )
}

@Composable
private fun SegmentHost(
    activeState: State<Boolean>,
    visible: Boolean,
    front: Boolean,
    reveal: () -> Float,
    content: @Composable () -> Unit,
) {
    val active = activeState.value
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (front) 1f else 0f)
            .graphicsLayer {
                if (visible) {
                    val p = reveal()
                    alpha = p
                    translationX = (1f - p) * size.width * 0.12f
                } else {
                    alpha = 0f
                }
            }
            .then(if (active) Modifier else Modifier.clearAndSetSemantics { invisibleToUser() })
            .then(
                if (active) Modifier
                else Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                },
            ),
    ) {
        CompositionLocalProvider(LocalScreenActive provides activeState) {
            content()
        }
    }
}
