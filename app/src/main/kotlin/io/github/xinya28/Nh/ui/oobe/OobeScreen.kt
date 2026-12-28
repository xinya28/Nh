package io.github.xinya28.Nh.ui.oobe

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.auth.AuthLoginNotice
import io.github.xinya28.Nh.feature.auth.AuthLoginNoticeStore
import io.github.xinya28.Nh.feature.auth.AuthWebMode
import io.github.xinya28.Nh.feature.auth.UnifiedAuthWebViewDialog
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletSmallTopAppBar
import io.github.xinya28.Nh.ui.util.NaturalBlurEdge
import io.github.xinya28.Nh.ui.util.NaturalGradientBlur
import io.github.xinya28.Nh.ui.util.ShortcutPermission
import io.github.xinya28.Nh.ui.component.StatusTagMiuix
import io.github.xinya28.Nh.ui.component.effect.BgEffectBackground
import io.github.xinya28.Nh.ui.component.effect.BgEffectConfig
import io.github.xinya28.Nh.ui.component.effect.DeviceType
import io.github.xinya28.Nh.ui.component.effect.GlowBackground
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.LocalEnableProgressiveBlur
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle as SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.icon.symbol.Widget
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.CheckboxPreference as CheckboxPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** OOBE 导航步骤（照搬 millet OobeStep + nnuhelper 实际流程）。 */
enum class OobeStep {
    Startup,
    Disclaimer,
    Privacy,
    Permissions,
    Auth,
    Done,
}

private val guideSteps = listOf(
    OobeStep.Disclaimer,
    OobeStep.Privacy,
    OobeStep.Permissions,
    OobeStep.Auth,
    OobeStep.Done,
)

/** 步骤顺序索引：用于判断转场方向（前进 / 后退）。 */
private fun stepIndex(step: OobeStep): Int = when (step) {
    OobeStep.Startup -> 0
    OobeStep.Disclaimer -> 1
    OobeStep.Privacy -> 2
    OobeStep.Permissions -> 3
    OobeStep.Auth -> 4
    OobeStep.Done -> 5
}

/**
 * 照搬 millet screen/OobeScreenMiuix.kt 1:1：
 * - Startup 欢迎页：GlowBackground 开场扩散光效 + Logo/标题/按钮 Logo Blend 毛玻璃 + 30:40:20 布局 + 延迟入场按钮；
 * - 后续步骤沿用 millet Permissions 页：固定背景 BgEffectBackground + 钉住可折叠头部 + GlassCard + 底部操作区，
 *   Startup→引导页走「从按钮位置 Scale-Up 展开」的同构转场，返回沿原路径收缩。
 */
@Composable
fun OobeScreen(
    state: AppState,
    startAtAccount: Boolean = false,
    onFinish: () -> Unit,
    onCancel: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current
    val reduceMotion = LocalReduceMotion.current

    val startupBackdrop = rememberBlurBackdrop(enableBlur = true)

    var currentStep by rememberSaveable {
        mutableStateOf(if (startAtAccount) OobeStep.Auth else OobeStep.Startup)
    }
    var isTransitioning by remember { mutableStateOf(false) }
    val transitionProgress = remember { Animatable(0f) }
    val os3CubicEase = remember { CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f) }

    var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // 统一认证登录（在 OOBE 内部弹出，登录完成/关闭后仍停留在 Auth 步骤）
    val cardController = remember { CardController(context) }
    var showAuth by rememberSaveable { mutableStateOf(false) }
    var loggingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    // OOBE 会话内按步骤记住勾选与滚到底状态：
    // 页面在 AnimatedContent 切走后会被销毁，状态提升到这里后返回重进不再重置。
    val agreedSteps = remember { mutableStateMapOf<OobeStep, Boolean>() }
    val reachedBottomSteps = remember { mutableStateMapOf<OobeStep, Boolean>() }

    val displayCutoutInsets = WindowInsets.displayCutout.asPaddingValues()
    val horizontalSafeInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun handleBackToStartup() {
        if (isTransitioning || currentStep != guideSteps.first()) return
        if (reduceMotion) {
            currentStep = OobeStep.Startup
            return
        }
        coroutineScope.launch {
            isTransitioning = true
            transitionProgress.snapTo(1f)
            transitionProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 600, easing = os3CubicEase),
            )
            currentStep = OobeStep.Startup
            isTransitioning = false
            transitionProgress.snapTo(0f)
        }
    }

    fun handleNextFromStartup() {
        if (isTransitioning) return
        val target = if (startAtAccount) OobeStep.Auth else guideSteps.first()
        if (reduceMotion) {
            currentStep = target
            return
        }
        coroutineScope.launch {
            isTransitioning = true
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = os3CubicEase),
            )
            currentStep = target
            isTransitioning = false
            transitionProgress.snapTo(0f)
        }
    }

    fun goBack() {
        when (currentStep) {
            OobeStep.Startup -> Unit
            OobeStep.Disclaimer -> handleBackToStartup()
            OobeStep.Auth -> if (startAtAccount) {
                if (onCancel != null) onCancel() else onFinish()
            } else {
                currentStep = OobeStep.Permissions
            }
            else -> {
                val idx = guideSteps.indexOf(currentStep)
                if (idx > 0) currentStep = guideSteps[idx - 1]
            }
        }
    }

    BackHandler(enabled = !isTransitioning && (currentStep != OobeStep.Startup || onCancel != null)) {
        if (currentStep == OobeStep.Startup) onCancel?.invoke() else goBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> rootCoordinates = coords },
    ) {
        if (currentStep == OobeStep.Startup || (isTransitioning && guideSteps.indexOf(currentStep) <= 0)) {
            OobeStartupContent(
                backdrop = startupBackdrop,
                isTransitioning = isTransitioning,
                rootCoordinates = rootCoordinates,
                onNext = { handleNextFromStartup() },
                onCancel = onCancel,
            )
        }

        if (currentStep != OobeStep.Startup || isTransitioning) {
            // 动画进度只在 graphicsLayer / 着色器绘制阶段读取，避免 600ms 转场期间每帧整页重组
            val revealProgress: () -> Float = { if (isTransitioning) transitionProgress.value else 1f }
            val guideTarget = if (isTransitioning && currentStep == OobeStep.Startup) {
                if (startAtAccount) OobeStep.Auth else guideSteps.first()
            } else {
                currentStep
            }
            AnimatedContent(
                targetState = guideTarget,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        // 方向感知：前进新页从右侧轻滑入、旧页向左淡出；后退相反
                        val dir = if (stepIndex(targetState) >= stepIndex(initialState)) 1 else -1
                        val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(280, easing = FastOutSlowInEasing)
                        val fadeSpec = tween<Float>(240, easing = FastOutSlowInEasing)
                        (slideInHorizontally(slideSpec) { fullWidth -> fullWidth / 8 * dir } + fadeIn(fadeSpec)) togetherWith
                            (slideOutHorizontally(slideSpec) { fullWidth -> -fullWidth / 8 * dir } + fadeOut(fadeSpec))
                    }
                },
                label = "oobeStep",
            ) { step ->
                if (step != OobeStep.Startup) {
                    OobeGuidePage(
                        step = step,
                        state = state,
                        revealProgress = revealProgress,

                        horizontalSafeInsetsStart = horizontalSafeInsets.calculateStartPadding(layoutDirection),
                        horizontalSafeInsetsEnd = horizontalSafeInsets.calculateEndPadding(layoutDirection),
                        displayCutoutLeft = displayCutoutInsets.calculateLeftPadding(layoutDirection),
                        displayCutoutRight = displayCutoutInsets.calculateRightPadding(layoutDirection),
                        navBarPadding = navBarPadding,
                        loggingIn = loggingIn,
                        loginError = loginError,
                        onBack = { goBack() },
                        onNext = { to -> currentStep = to },
                        onFinish = onFinish,
                        onLogin = {
                            loginError = null
                            // 登录按钮仅在三重门禁都满足时可点；这里同步落盘确保应用内门禁放行。
                            if (
                                currentStep == OobeStep.Auth &&
                                reachedBottomSteps[OobeStep.Auth] == true &&
                                agreedSteps[OobeStep.Auth] == true
                            ) {
                                AuthLoginNoticeStore.markRead(context)
                            }
                            showAuth = true
                        },
                        onSkip = { currentStep = OobeStep.Done },
                        onCancel = onCancel,
                        agreed = agreedSteps[step] == true,
                        reachedBottom = reachedBottomSteps[step] == true,
                        onAgreedChange = { agreedSteps[step] = it },
                        onReachedBottom = { reachedBottomSteps[step] = true },
                    )
                }
            }
        }

        // 统一认证登录浮层：仅在 OOBE 内部叠加，关闭后回到 Auth 步骤
        if (showAuth) {
            UnifiedAuthWebViewDialog(
                mode = AuthWebMode.Card,
                onResult = { result ->
                    if (!loggingIn) {
                        coroutineScope.launch {
                            loggingIn = true
                            loginError = null
                            cardController.loginWithWebToken(result.etToken, result.accNum, result.epid)
                            loggingIn = false
                            val ok = cardController.state.loggedIn
                            if (ok) {
                                val sid = result.accNum.trim()
                                    .ifBlank { cardController.state.studentId.trim() }
                                    .ifBlank { cardController.state.accNum.trim() }
                                if (sid.isNotBlank()) {
                                    state.saveAccount(studentId = sid, nickname = state.nickname)
                                }
                                showAuth = false
                            } else {
                                loginError = cardController.state.error?.takeIf { it.isNotBlank() }
                                    ?: AppStrings.get(R.string.oobe_login_failed)
                                showAuth = false
                            }
                        }
                    }
                },
                onDismiss = { showAuth = false },
            )
        }
    }
}

/* ------------------------------ Startup 欢迎页（照搬 millet OobeStartupContent） ------------------------------ */

@Composable
private fun OobeStartupContent(
    backdrop: LayerBackdrop?,
    isTransitioning: Boolean,
    rootCoordinates: LayoutCoordinates?,
    onBtnPositioned: (center: Offset, radius: Float) -> Unit = { _, _ -> },
    onNext: () -> Unit,
    onCancel: (() -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    var circleYOffset by remember { mutableFloatStateOf(0.18f) }
    val contentScale = remember { Animatable(if (reduceMotion) 1f else 0.5f) }
    val contentAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val btnScale = remember { Animatable(if (reduceMotion) 1f else 0.9f) }
    val btnAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var isBtnClickable by remember { mutableStateOf(reduceMotion) }

    val oobeGlassBlend = remember {
        listOf(
            BlendColorEntry(Color(0xCC4A4A4A), BlurBlendMode.ColorBurn),
            BlendColorEntry(Color(0xFF4F4F4F), BlurBlendMode.LinearLight),
            BlendColorEntry(Color(0xFF1AF200), BlurBlendMode.Lab),
        )
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        // 1. Logo 与标题入场：scale 0.5 -> 0.95 (440ms) -> 1.0 (700ms)，alpha 延时 60ms
        launch {
            contentScale.animateTo(0.95f, tween(440, easing = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)))
            contentScale.animateTo(1.0f, tween(700, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)))
        }
        launch {
            delay(60)
            contentAlpha.animateTo(1.0f, tween(400, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)))
        }
        // 2. 底部下一步按钮延时 1340ms 入场
        launch {
            delay(1340)
            launch {
                btnScale.animateTo(1.0f, tween(450, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)))
            }
            launch {
                btnAlpha.animateTo(1.0f, tween(450, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)))
                isBtnClickable = true
            }
        }
    }

    GlowBackground(
        modifier = Modifier.fillMaxSize(),
        bgModifier = backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier,
        needAdmission = true,
        circleYOffset = circleYOffset,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (onCancel != null) {
                Button(
                    onClick = onCancel,
                    enabled = !isTransitioning,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 8.dp, end = 12.dp)
                        .height(36.dp),
                    cornerRadius = 18.dp,
                    colors = ButtonDefaults.buttonColors(
                        color = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White,
                        disabledColor = Color.White.copy(alpha = 0.08f),
                        disabledContentColor = Color.White.copy(alpha = 0.45f),
                    ),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = stringResource(R.string.oobe_exit_guide),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.weight(0.30f))

                val currentAlpha = contentAlpha.value

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(90.dp)
                        .graphicsLayer {
                            scaleX = contentScale.value
                            scaleY = contentScale.value
                            alpha = currentAlpha
                        }
                        .onGloballyPositioned { coordinates ->
                            val windowRoot = coordinates.findRootCoordinates()
                            val bounds = coordinates.boundsInWindow()
                            val screenH = windowRoot.size.height.toFloat()
                            if (screenH > 0f) {
                                val centerY = bounds.top + bounds.height / 2f
                                circleYOffset = (screenH / 2f - centerY) / screenH
                            }
                        },
                ) {
                    if (backdrop != null) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_oobe_logo),
                            contentDescription = "NNU Helper Logo",
                            modifier = Modifier
                                .size(90.dp)
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .textureBlur(
                                    backdrop = backdrop,
                                    shape = RectangleShape,
                                    blurRadius = BlurDefaults.BlurRadius,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurDefaults.blurColors(blendColors = oobeGlassBlend),
                                    contentBlendMode = BlendMode.DstIn,
                                    enabled = true,
                                ),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_oobe_logo),
                            contentDescription = "NNU Helper Logo",
                            modifier = Modifier.size(90.dp),
                            colorFilter = ColorFilter.tint(Color.White),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.40f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "NNU Helper",
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        letterSpacing = (-1.2).sp,
                        color = Color.White,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = contentScale.value
                                scaleY = contentScale.value
                                alpha = currentAlpha
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .then(
                                if (backdrop != null) {
                                    Modifier.textureBlur(
                                        backdrop = backdrop,
                                        shape = RoundedCornerShape(16.dp),
                                        blurRadius = BlurDefaults.BlurRadius,
                                        noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                        colors = BlurDefaults.blurColors(blendColors = oobeGlassBlend),
                                        contentBlendMode = BlendMode.DstIn,
                                        enabled = true,
                                    )
                                } else Modifier,
                            ),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.oobe_tagline),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = contentScale.value
                                scaleY = contentScale.value
                                alpha = currentAlpha
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .then(
                                if (backdrop != null) {
                                    Modifier.textureBlur(
                                        backdrop = backdrop,
                                        shape = RoundedCornerShape(8.dp),
                                        blurRadius = BlurDefaults.BlurRadius,
                                        noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                        colors = BlurDefaults.blurColors(blendColors = oobeGlassBlend),
                                        contentBlendMode = BlendMode.DstIn,
                                        enabled = true,
                                    )
                                } else Modifier,
                            ),
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.5.dp)
                            .graphicsLayer {
                                scaleX = btnScale.value
                                scaleY = btnScale.value
                                alpha = btnAlpha.value
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        // miuix 无对应组件：OOBE 圆形玻璃进度/箭头按钮（textureBlur + 缩放/透明度动画），Foundation 最小封装。
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .onGloballyPositioned { coordinates ->
                                    rootCoordinates?.let { root ->
                                        if (root.isAttached && coordinates.isAttached) {
                                            val posInRoot = root.localPositionOf(coordinates, Offset.Zero)
                                            val center = Offset(
                                                posInRoot.x + coordinates.size.width / 2f,
                                                posInRoot.y + coordinates.size.height / 2f,
                                            )
                                            onBtnPositioned(center, coordinates.size.width / 2f)
                                        }
                                    }
                                }
                                .clip(CircleShape)
                                .then(
                                    if (backdrop != null) {
                                        Modifier.textureBlur(
                                            backdrop = backdrop,
                                            shape = CircleShape,
                                            blurRadius = BlurDefaults.BlurRadius,
                                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                            colors = BlurDefaults.blurColors(blendColors = oobeGlassBlend),
                                            enabled = true,
                                        )
                                    } else {
                                        Modifier.background(Color(0xFF2E2E3E))
                                    },
                                )
                                .clickable(enabled = isBtnClickable && !isTransitioning) { onNext() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!isTransitioning) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_oobe_arrow),
                                    contentDescription = stringResource(R.string.oobe_next),
                                    tint = Color.White,
                                    modifier = Modifier.size(width = 30.dp, height = 21.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                Spacer(modifier = Modifier.weight(0.20f))
            }
        }
    }
}

/* ------------------------------ 引导页（照搬 millet Permissions 页结构） ------------------------------ */

private data class GuideHeader(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
)

@Composable
private fun headerOf(step: OobeStep): GuideHeader = when (step) {
    OobeStep.Disclaimer -> GuideHeader(AppSymbol.Info, stringResource(R.string.oobe_header_disclaimer_title), stringResource(R.string.oobe_header_disclaimer_subtitle))
    OobeStep.Privacy -> GuideHeader(AppSymbol.Privacy, stringResource(R.string.oobe_header_privacy_title), stringResource(R.string.oobe_header_privacy_subtitle))
    OobeStep.Permissions -> GuideHeader(MiuixIcons.Symbol.SecurityStatus.toImageVector(), stringResource(R.string.oobe_header_permissions_title), stringResource(R.string.oobe_header_permissions_subtitle))
    OobeStep.Auth -> GuideHeader(AppSymbol.AuthCheck, stringResource(R.string.oobe_header_auth_title), stringResource(R.string.oobe_header_auth_subtitle))
    OobeStep.Done -> GuideHeader(AppSymbol.Check, stringResource(R.string.oobe_header_done_title), stringResource(R.string.oobe_header_done_subtitle))
    OobeStep.Startup -> GuideHeader(AppSymbol.Check, "", "")
}

@Composable
private fun OobeGuidePage(
    step: OobeStep,
    state: AppState,
    revealProgress: () -> Float,
    horizontalSafeInsetsStart: androidx.compose.ui.unit.Dp,
    horizontalSafeInsetsEnd: androidx.compose.ui.unit.Dp,
    displayCutoutLeft: androidx.compose.ui.unit.Dp,
    displayCutoutRight: androidx.compose.ui.unit.Dp,
    navBarPadding: androidx.compose.ui.unit.Dp,
    loggingIn: Boolean,
    loginError: String?,
    onBack: () -> Unit,
    onNext: (OobeStep) -> Unit,
    onFinish: () -> Unit,
    onLogin: () -> Unit,
    onSkip: () -> Unit,
    onCancel: (() -> Unit)? = null,
    agreed: Boolean,
    reachedBottom: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onReachedBottom: () -> Unit,
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val header = headerOf(step)

    // 权限获取步骤：通知权限（运行时）与桌面快捷方式权限（MIUI / HyperOS 的「桌面快捷方式」）。
    // 状态提升到页面级，列表卡片与底部按钮共用同一份，授权返回后即时刷新。
    // 不在进入步骤时自动弹窗：用户点击对应权限项（或底部按钮）后才向系统申请。
    var notificationGranted by remember { mutableStateOf(isNotificationGranted(context)) }
    var shortcutGranted by remember { mutableStateOf(ShortcutPermission.isGranted(context)) }
    // 用户拒绝且系统不再允许弹窗（shouldShowRequestPermissionRationale == false）后，改为引导去系统设置。
    var notificationPermanentlyDenied by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { result ->
        val granted = result || isNotificationGranted(context)
        notificationGranted = granted
        if (!granted) {
            val activity = context.findActivity()
            if (activity != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                notificationPermanentlyDenied = true
            }
        }
    }
    val shortcutLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { result ->
        val granted = result || ShortcutPermission.isGranted(context)
        shortcutGranted = granted
        if (!granted) {
            // 系统未弹窗或用户未允许：打开权限页（MIUI 为权限编辑页，其余为应用详情页）手动开启。
            ShortcutPermission.openPermissionEditor(context)
        }
    }
    val openAppDetailsSettings: () -> Unit = { ShortcutPermission.openAppDetails(context) }
    val requestNotificationPermission: () -> Unit = {
        if (!notificationGranted) {
            when {
                notificationPermanentlyDenied -> openAppDetailsSettings()
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else -> notificationGranted = true
            }
        }
    }
    val requestShortcutPermission: () -> Unit = {
        if (!shortcutGranted) {
            if (ShortcutPermission.canRequestRuntime(context)) {
                shortcutLauncher.launch(ShortcutPermission.PERMISSION_INSTALL_SHORTCUT)
            } else {
                // MIUI / HyperOS 的「桌面快捷方式」由 AppOps 10017 管控，没有系统运行时弹窗，
                // 直接跳到权限编辑页由用户开启。
                ShortcutPermission.openPermissionEditor(context)
            }
        }
    }
    LaunchedEffect(step) {
        notificationGranted = isNotificationGranted(context)
        shortcutGranted = ShortcutPermission.isGranted(context)
    }
    // 从系统设置 / 授权弹窗返回时刷新权限状态（在系统设置里授权后回到本页即时生效）。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = isNotificationGranted(context)
                notificationGranted = granted
                shortcutGranted = ShortcutPermission.isGranted(context)
                if (granted) notificationPermanentlyDenied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Privacy / Auth 步骤需要滚动到底并勾选同意后才允许继续。
    // 状态由 OobeScreen 按步骤保存：返回重进保留已勾选与滚到底状态。
    // Auth 步骤滚动到底 + 勾选同意才持久化「已阅读登录说明」；点跳过不写。
    LaunchedEffect(step, reachedBottom, agreed) {
        if (step == OobeStep.Auth && reachedBottom && agreed) {
            AuthLoginNoticeStore.markRead(context)
        }
    }
    val permLightColors = remember { lightColorScheme() }
    MiuixTheme(colors = permLightColors) {
        val colorScheme = permLightColors
        val permBackdrop = rememberBlurBackdrop(enableBlur = true)
        val permScrollBehavior = MiuixScrollBehavior()
        val permListState = rememberLazyListState()
        val permContentScrolled = {
            permListState.canScrollBackward || permListState.isScrollInProgress
        }
        var permHeaderHeightPx by remember { mutableFloatStateOf(0f) }
        var permSpacerHeightPx by remember { mutableFloatStateOf(0f) }
        var permOverscrollPx by remember { mutableFloatStateOf(0f) }
        val permHeaderProgress = remember {
            derivedStateOf {
                val measured = permSpacerHeightPx
                if (measured <= 0f) {
                    0f
                } else {
                    val offset = if (permListState.firstVisibleItemIndex > 0) {
                        measured
                    } else {
                        permListState.firstVisibleItemScrollOffset - permOverscrollPx
                    }
                    (offset / measured).coerceIn(0f, 1f)
                }
            }
        }
        fun permCollapse(start: Float): Float =
            ((permHeaderProgress.value - start) / 0.15f).coerceIn(0f, 1f)

        if ((step == OobeStep.Privacy || step == OobeStep.Auth) && !reachedBottom) {
            LaunchedEffect(step, permListState) {
                snapshotFlow {
                    val info = permListState.layoutInfo
                    info.totalItemsCount > 0 &&
                        info.visibleItemsInfo.isNotEmpty() &&
                        !permListState.canScrollForward
                }.collect { atEnd ->
                    if (atEnd) {
                        // 滚动到底即视为已阅读，返回重进保留状态
                        onReachedBottom()
                    }
                }
            }
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                val permCollapsed = permHeaderProgress.value >= 1f
                CompositionLocalProvider(
                    io.github.xinya28.Nh.ui.util.LocalBarBackdrop provides permBackdrop,
                    LocalEnableProgressiveBlur provides true,
                    LocalEnableBlur provides true,
                ) {
                    BlurredBar(
                        permBackdrop,
                        blurActive = permBackdrop != null && permCollapsed,
                    ) {
                        val permScreenWidthDp = LocalConfiguration.current.screenWidthDp
                        val permBarTint = remember(colorScheme.surface, permScreenWidthDp) {
                            val deviceType = if (permScreenWidthDp >= 600) DeviceType.PAD else DeviceType.PHONE
                            val isDark = colorScheme.surface.luminance() < 0.5f
                            val preset = BgEffectConfig.get(deviceType, isDark, true)
                            val centers = preset.colors1
                            var r = 0f
                            var g = 0f
                            var b = 0f
                            for (i in 0 until 4) {
                                val base = i * 4
                                val a = centers[base + 3]
                                r += centers[base] * a + colorScheme.surface.red * (1f - a)
                                g += centers[base + 1] * a + colorScheme.surface.green * (1f - a)
                                b += centers[base + 2] * a + colorScheme.surface.blue * (1f - a)
                            }
                            Color(r / 4f, g / 4f, b / 4f)
                        }
                        MilletSmallTopAppBar(
                            title = "",
                            modifier = Modifier.revealOnTransition(revealProgress, 0f),
                            color = when {
                                !permCollapsed -> colorScheme.surface.copy(alpha = 0f)
                                permBackdrop == null -> permBarTint.copy(alpha = 0.94f)
                                else -> Color.Transparent
                            },
                            scrollBehavior = permScrollBehavior,
                            contentScrolledSignal = permContentScrolled,
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
            BgEffectBackground(
                dynamicBackground = remember { isRuntimeShaderSupported() },
                isOs3Effect = true,
                isFullSize = true,
                modifier = Modifier
                    .fillMaxSize()
                    .then(permBackdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier),
                effectBackground = true,
                isDarkTheme = false,
                alpha = revealProgress,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                    ) {
                        val listContentPadding = PaddingValues(
                            start = horizontalSafeInsetsStart + displayCutoutLeft + 12.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            end = horizontalSafeInsetsEnd + displayCutoutRight + 12.dp,
                            bottom = navBarPadding + 96.dp + 126.dp,
                        )
                        val permTopPaddingPx = with(LocalDensity.current) {
                            listContentPadding.calculateTopPadding().toPx()
                        }
                        val permHeaderBlockDp = with(LocalDensity.current) {
                            (permHeaderHeightPx - permTopPaddingPx).coerceAtLeast(0f).toDp()
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .revealOnTransition(revealProgress, 0f)
                                .onSizeChanged { permHeaderHeightPx = it.height.toFloat() }
                                .padding(
                                    start = listContentPadding.calculateStartPadding(layoutDirection),
                                    end = listContentPadding.calculateEndPadding(layoutDirection),
                                    top = listContentPadding.calculateTopPadding(),
                                    bottom = 28.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = header.icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(72.dp)
                                    .graphicsLayer {
                                        val p = permCollapse(0.35f)
                                        alpha = 1f - p
                                        scaleX = 1f - p * 0.05f
                                        scaleY = 1f - p * 0.05f
                                    },
                                tint = colorScheme.primary,
                            )

                            Spacer(Modifier.height(18.dp))

                            Text(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .graphicsLayer {
                                        val p = permCollapse(0.20f)
                                        alpha = 1f - p
                                        scaleX = 1f - p * 0.05f
                                        scaleY = 1f - p * 0.05f
                                    },
                                text = header.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )

                            Text(
                                modifier = Modifier.graphicsLayer {
                                    val p = permCollapse(0.05f)
                                    alpha = 1f - p
                                    scaleX = 1f - p * 0.05f
                                    scaleY = 1f - p * 0.05f
                                },
                                text = header.subtitle,
                                fontSize = 14.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        val onPermOverscroll: (Float) -> Unit = remember(permScrollBehavior) {
                            { offset ->
                                permOverscrollPx = offset
                                permScrollBehavior.state.overscrollOffset = offset
                            }
                        }
                        LazyColumn(
                            state = permListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .revealOnTransition(revealProgress, 0.10f)
                                .scrollEndHaptic()
                                .overScrollVertical(onOffsetChanged = onPermOverscroll)
                                .nestedScroll(permScrollBehavior.nestedScrollConnection),
                            contentPadding = listContentPadding,
                            overscrollEffect = null,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            item(key = "headerSpacer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(permHeaderBlockDp)
                                        .onSizeChanged { permSpacerHeightPx = it.height.toFloat() },
                                )
                            }
                            when (step) {
                                OobeStep.Disclaimer -> disclaimerContent()
                                OobeStep.Permissions -> permissionsContent(
                                    notificationGranted = notificationGranted,
                                    shortcutGranted = shortcutGranted,
                                    notificationPermanentlyDenied = notificationPermanentlyDenied,
                                    onRequestNotification = requestNotificationPermission,
                                    onRequestShortcut = requestShortcutPermission,
                                )
                                OobeStep.Privacy -> privacyContent(
                                    agreed = agreed,
                                    onAgreedChange = onAgreedChange,
                                )
                                OobeStep.Auth -> authContent(
                                    state = state,
                                    agreed = agreed,
                                    onAgreedChange = onAgreedChange,
                                )
                                OobeStep.Done -> doneContent(state)
                                OobeStep.Startup -> Unit
                            }
                        }

                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                OobeBottomBar(
                    backdrop = permBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .revealOnTransition(revealProgress, 0.22f),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth()
                                .padding(
                                    start = horizontalSafeInsetsStart + displayCutoutLeft + 16.dp,
                                    end = horizontalSafeInsetsEnd + displayCutoutRight + 16.dp,
                                    bottom = navBarPadding + 16.dp,
                                ),
                        ) {
                            when (step) {
                                OobeStep.Disclaimer -> OobeBottomRow(onBack = onBack) {
                                    PrimaryButton(stringResource(R.string.oobe_next)) { onNext(OobeStep.Privacy) }
                                }
                                OobeStep.Permissions -> PermissionsBottom(
                                    notificationGranted = notificationGranted,
                                    notificationPermanentlyDenied = notificationPermanentlyDenied,
                                    onRequestNotification = requestNotificationPermission,
                                    onNext = { onNext(OobeStep.Auth) },
                                    onBack = onBack,
                                )
                                OobeStep.Privacy -> PrivacyBottom(
                                    enabled = reachedBottom && agreed,
                                    onNext = { onNext(OobeStep.Permissions) },
                                    onBack = onBack,
                                )
                                OobeStep.Auth -> AuthBottom(
                                    studentId = state.studentId,
                                    enabled = reachedBottom && agreed && !loggingIn,
                                    loggingIn = loggingIn,
                                    error = loginError,
                                    onLogin = onLogin,
                                    onNext = { onNext(OobeStep.Done) },
                                    onSkip = onSkip,
                                    onBack = onBack,
                                )
                                OobeStep.Done -> OobeBottomRow(onBack = onBack) {
                                    PrimaryButton(stringResource(R.string.oobe_get_started)) { onFinish() }
                                }
                                OobeStep.Startup -> Unit
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

/* ------------------------------ 各步骤内容 ------------------------------ */

private fun LazyListScope.legalSection(key: String, title: String, body: String) {
    item(key = key) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            SmallTitle(text = title, modifier = Modifier.fillMaxWidth())
            OobeCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = body,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

private fun LazyListScope.agreementItem(
    key: String,
    title: String,
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
) {
    item(key = key) {
        OobeCard(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp)) {
            CheckboxPreference(
                title = title,
                checked = agreed,
                onCheckedChange = onAgreedChange,
            )
        }
    }
}

private fun LazyListScope.disclaimerContent() {
    legalSection(
        key = "disclaimer_intro",
        title = AppStrings.get(R.string.oobe_disclaimer_intro_title),
        body = AppStrings.get(R.string.oobe_disclaimer_intro_body),
    )
    legalSection(
        key = "disclaimer_source",
        title = AppStrings.get(R.string.oobe_disclaimer_source_title),
        body = AppStrings.get(R.string.oobe_disclaimer_source_body),
    )
    legalSection(
        key = "disclaimer_usage",
        title = AppStrings.get(R.string.oobe_disclaimer_usage_title),
        body = AppStrings.get(R.string.oobe_disclaimer_usage_body),
    )
    legalSection(
        key = "disclaimer_account",
        title = AppStrings.get(R.string.oobe_disclaimer_account_title),
        body = AppStrings.get(R.string.oobe_disclaimer_account_body),
    )
    legalSection(
        key = "disclaimer_liability",
        title = AppStrings.get(R.string.oobe_disclaimer_liability_title),
        body = AppStrings.get(R.string.oobe_disclaimer_liability_body),
    )
    legalSection(
        key = "disclaimer_change",
        title = AppStrings.get(R.string.oobe_disclaimer_change_title),
        body = AppStrings.get(R.string.oobe_disclaimer_change_body),
    )
}

private fun LazyListScope.privacyContent(
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
) {
    legalSection(
        key = "privacy_intro",
        title = AppStrings.get(R.string.oobe_privacy_intro_title),
        body = AppStrings.get(R.string.oobe_privacy_intro_body),
    )
    legalSection(
        key = "privacy_data",
        title = AppStrings.get(R.string.oobe_privacy_data_title),
        body = AppStrings.get(R.string.oobe_privacy_data_body),
    )
    legalSection(
        key = "privacy_storage",
        title = AppStrings.get(R.string.oobe_privacy_storage_title),
        body = AppStrings.get(R.string.oobe_privacy_storage_body),
    )
    legalSection(
        key = "privacy_network",
        title = AppStrings.get(R.string.oobe_privacy_network_title),
        body = AppStrings.get(R.string.oobe_privacy_network_body),
    )
    legalSection(
        key = "privacy_permissions",
        title = AppStrings.get(R.string.oobe_privacy_permissions_title),
        body = AppStrings.get(R.string.oobe_privacy_permissions_body),
    )
    legalSection(
        key = "privacy_rights",
        title = AppStrings.get(R.string.oobe_privacy_rights_title),
        body = AppStrings.get(R.string.oobe_privacy_rights_body),
    )
    legalSection(
        key = "privacy_risk",
        title = AppStrings.get(R.string.oobe_privacy_risk_title),
        body = AppStrings.get(R.string.oobe_privacy_risk_body),
    )
    legalSection(
        key = "privacy_license",
        title = AppStrings.get(R.string.oobe_privacy_license_title),
        body = AppStrings.get(R.string.oobe_privacy_license_body),
    )
    agreementItem(
        key = "privacy_agree",
        title = AppStrings.get(R.string.oobe_privacy_agree),
        agreed = agreed,
        onAgreedChange = onAgreedChange,
    )
}

@Composable
private fun PrivacyBottom(
    enabled: Boolean,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    OobeBottomRow(onBack = onBack) {
        PrimaryButton(
            text = stringResource(R.string.oobe_next),
            enabled = enabled,
            onClick = onNext,
        )
    }
}

private fun LazyListScope.permissionsContent(
    notificationGranted: Boolean,
    shortcutGranted: Boolean,
    notificationPermanentlyDenied: Boolean,
    onRequestNotification: () -> Unit,
    onRequestShortcut: () -> Unit,
) {
    item(key = "permissions_required") {
        SmallTitle(text = AppStrings.get(R.string.oobe_perm_system_title), modifier = Modifier.fillMaxWidth())
        OobeCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            BasicComponent(
                startAction = {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Widget),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                },
                title = AppStrings.get(R.string.oobe_perm_notification_title),
                summary = AppStrings.get(R.string.oobe_perm_notification_summary),
                endActions = {
                    if (notificationGranted) {
                        GrantedCheckIndicator()
                    } else {
                        StatusTagMiuix(
                            label = AppStrings.get(if (notificationPermanentlyDenied) R.string.oobe_perm_go_settings else R.string.oobe_perm_tap_grant),
                            backgroundColor = MiuixTheme.colorScheme.secondaryContainerVariant,
                            contentColor = MiuixTheme.colorScheme.onSecondaryContainerVariant,
                        )
                    }
                },
                onClick = onRequestNotification,
            )
            BasicComponent(
                startAction = {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.GridView),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                },
                title = AppStrings.get(R.string.oobe_perm_shortcut_title),
                summary = AppStrings.get(R.string.oobe_perm_shortcut_summary),
                endActions = {
                    if (shortcutGranted) GrantedCheckIndicator() else StatusTagMiuix(
                        label = AppStrings.get(R.string.oobe_perm_tap_grant),
                        backgroundColor = MiuixTheme.colorScheme.secondaryContainerVariant,
                        contentColor = MiuixTheme.colorScheme.onSecondaryContainerVariant,
                    )
                },
                onClick = onRequestShortcut,
            )
        }
        SmallTitle(text = AppStrings.get(R.string.oobe_perm_granted_on_install), modifier = Modifier.fillMaxWidth())
        OobeCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            BasicComponent(
                title = AppStrings.get(R.string.oobe_perm_network_title),
                summary = AppStrings.get(R.string.oobe_perm_network_summary),
                endActions = { GrantedCheckIndicator() },
            )
        }
    }
}

@Composable
private fun PermissionsBottom(
    notificationGranted: Boolean,
    notificationPermanentlyDenied: Boolean,
    onRequestNotification: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    OobeBottomRow(
        onBack = onBack,
        topAction = if (!notificationGranted) {
            {
                TextButton(
                    text = stringResource(R.string.oobe_perm_not_now),
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else null,
    ) {
        PrimaryButton(
            text = when {
                notificationGranted -> stringResource(R.string.oobe_next)
                notificationPermanentlyDenied -> stringResource(R.string.oobe_perm_go_system_settings)
                else -> stringResource(R.string.oobe_perm_allow_notifications)
            },
            onClick = {
                if (notificationGranted) onNext() else onRequestNotification()
            },
        )
    }
}

private fun LazyListScope.authContent(
    state: AppState,
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
) {
    if (state.studentId.isNotBlank()) {
        item(key = "auth_logged_in") {
            OobeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            ) {
                BasicComponent(
                    title = AppStrings.get(R.string.oobe_auth_logged_in),
                    summary = AppStrings.get(R.string.oobe_auth_account, state.studentId),
                    endActions = { GrantedCheckIndicator() },
                )
            }
        }
    }
    AuthLoginNotice.sections.forEach { section ->
        legalSection(
            key = section.key,
            title = section.title,
            body = section.body,
        )
    }
    agreementItem(
        key = "auth_agree",
        title = AuthLoginNotice.AGREEMENT,
        agreed = agreed,
        onAgreedChange = onAgreedChange,
    )
}

@Composable
private fun AuthBottom(
    studentId: String,
    enabled: Boolean,
    loggingIn: Boolean,
    error: String?,
    onLogin: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val loggedIn = studentId.isNotBlank()
    if (!error.isNullOrBlank()) {
        Text(
            text = error,
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        )
    }
    OobeBottomRow(
        onBack = onBack,
        topAction = {
            TextButton(
                text = stringResource(R.string.oobe_auth_skip),
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        PrimaryButton(
            text = when {
                loggedIn -> stringResource(R.string.oobe_next)
                loggingIn -> stringResource(R.string.oobe_auth_logging_in)
                else -> stringResource(R.string.oobe_auth_sign_in)
            },
            enabled = enabled,
            onClick = { if (loggedIn) onNext() else onLogin() },
        )
    }
}

private fun LazyListScope.doneContent(state: AppState) {
    item(key = "done_summary") {
        val context = LocalContext.current
        val notificationGranted = isNotificationGranted(context)
        SmallTitle(text = AppStrings.get(R.string.oobe_done_summary_title), modifier = Modifier.fillMaxWidth())
        OobeCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            BasicComponent(
                title = AppStrings.get(R.string.oobe_done_account_title),
                summary = if (state.studentId.isBlank()) AppStrings.get(R.string.oobe_done_account_auto) else state.studentId,
            )
            BasicComponent(
                title = AppStrings.get(R.string.oobe_done_permissions_title),
                summary = AppStrings.get(
                    R.string.oobe_done_permissions_summary,
                    AppStrings.get(if (notificationGranted) R.string.oobe_done_status_on else R.string.oobe_done_status_off),
                    AppStrings.get(if (ShortcutPermission.isGranted(context)) R.string.oobe_done_status_granted else R.string.oobe_done_status_not_granted),
                ),
            )
        }
    }
}

/* ------------------------------ 通用组件 ------------------------------ */

/**
 * 引导页底部操作区背后的自然渐变模糊遮罩（参照系统相册首页 MiGradientBlur 镜像）：
 * - 模糊带高度与底部操作区实际高度一致，不额外加长尾/满模糊平台；
 * - 底部最强（单层 4x 变半径高斯），向上在整个操作区高度内连续平滑衰减到 0，
 *   半径公式 `R * (1 - t²)`，仅在清晰端做小段 DstIn 收口；
 * - 不叠加任何表面色 scrim / 颜色遮罩，色彩保持原样，并叠加轻微 dither 抗色带；
 * - 无 RuntimeShader / 无采样源时退化为平滑 surface 渐隐保底；
 * - 仅绘制，不挂接任何指针输入，不拦截按钮与底层列表的点击和滚动。
 */
@Composable
private fun OobeBottomBar(
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val minBandHeightPx = with(LocalDensity.current) { OobeBottomMinBandHeight.roundToPx() }
    Layout(
        modifier = modifier,
        content = {
            NaturalGradientBlur(
                backdrop = backdrop,
                edge = NaturalBlurEdge.Bottom,
                radius = 30.dp,
                curve = 2f,
                fadeTailFraction = 0.18f,
                fallbackAlpha = 0.94f,
                modifier = Modifier.fillMaxSize(),
            )
            content()
        },
    ) { measurables, constraints ->
        val contentPlaceable = measurables[1].measure(constraints)
        val width = contentPlaceable.width
        // 参照相册首页约 100dp 的顶部渐变带：底部操作区不足 100dp 时带高补足到 100dp，
        // 内容仍贴底放置；整个带内从底部最强连续衰减到顶边 0，不设满模糊平台或长尾。
        val height = maxOf(contentPlaceable.height, minBandHeightPx)
        val backgroundPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        layout(width, height) {
            backgroundPlaceable.placeRelative(0, 0)
            contentPlaceable.placeRelative(0, height - contentPlaceable.height)
        }
    }
}

/** OOBE 底部渐变带最小高度，对齐相册首页顶部渐变带的约 100dp。 */
private val OobeBottomMinBandHeight = 100.dp

/**
 * OOBE 底部操作区：可选「跳过」独占上一行；下方一行左「上一步」右主按钮。
 */
@Composable
private fun OobeBottomRow(
    onBack: (() -> Unit)? = null,
    topAction: (@Composable () -> Unit)? = null,
    primary: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (topAction != null) {
            Box(modifier = Modifier.fillMaxWidth()) { topAction() }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                SecondaryButton(
                    text = stringResource(R.string.oobe_previous),
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                primary()
            }
        }
    }
}

/** 次要按钮（上一步）：Miuix Button（secondaryVariant 填充）。 */
@Composable
private fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        cornerRadius = 16.dp,
        colors = ButtonDefaults.buttonColors(
            // Miuix 默认 secondaryVariant 是浅灰底 + 深灰字，可读性远好于 secondaryContainer。
            color = colorScheme.secondaryVariant,
            contentColor = colorScheme.onSecondaryVariant,
        ),
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        cornerRadius = 16.dp,
        colors = ButtonDefaults.buttonColors(
            color = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
        ),
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** OOBE 卡片：Miuix 玻璃卡片（GlassCard）。 */
@Composable
private fun OobeCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassCard(modifier = modifier, content = content)
}

/** 权限/就绪状态小圆底对勾（照搬 millet GrantedCheckIndicator）。 */
@Composable
private fun GrantedCheckIndicator() {
    val colorScheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok),
            contentDescription = stringResource(R.string.oobe_selected),
            tint = colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 照搬 millet revealOnTransition：引导页前景元素的「长出来」入场（进度延迟到绘制阶段读取）。 */
private fun Modifier.revealOnTransition(progress: () -> Float, startFraction: Float): Modifier =
    graphicsLayer {
        val p = progress()
        val local = ((p - startFraction) / (1f - startFraction)).coerceIn(0f, 1f)
        val eased = 1f - (1f - local) * (1f - local) * (1f - local)
        alpha = eased
        scaleX = 0.9f + 0.1f * eased
        scaleY = 0.9f + 0.1f * eased
        transformOrigin = TransformOrigin(0.5f, 1f)
        translationY = (1f - eased) * 20f
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun isNotificationGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
