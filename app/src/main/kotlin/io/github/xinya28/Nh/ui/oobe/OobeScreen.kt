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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.auth.AuthWebMode
import io.github.xinya28.Nh.feature.auth.UnifiedAuthWebViewDialog
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletSmallTopAppBar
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

    // OOBE 会话内按步骤记住阅读完成、勾选与滚到底状态：
    // 页面在 AnimatedContent 切走后会被销毁，状态提升到这里后返回重进不再重新读秒。
    val readingDoneSteps = remember { mutableStateMapOf<OobeStep, Boolean>() }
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
                            showAuth = true
                        },
                        onSkip = { currentStep = OobeStep.Done },
                        onCancel = onCancel,
                        readingDone = readingDoneSteps[step] == true,
                        agreed = agreedSteps[step] == true,
                        reachedBottom = reachedBottomSteps[step] == true,
                        onReadingDone = { readingDoneSteps[step] = true },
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
                                    ?: "登录失败，请重试"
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
                        text = "退出引导",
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
                        text = "你的校园生活助手",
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
                                    contentDescription = "下一步",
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

private fun headerOf(step: OobeStep): GuideHeader = when (step) {
    OobeStep.Disclaimer -> GuideHeader(AppSymbol.Info, "免责声明", "使用前请仔细阅读以下说明")
    OobeStep.Privacy -> GuideHeader(AppSymbol.Privacy, "隐私与协议", "请仔细阅读以下隐私政策与用户协议")
    OobeStep.Permissions -> GuideHeader(MiuixIcons.Symbol.SecurityStatus.toImageVector(), "权限获取", "授予必要的系统权限，用于通知提醒与桌面小组件")
    OobeStep.Auth -> GuideHeader(AppSymbol.AuthCheck, "统一认证登录", "通过学校统一身份认证页面登录，可稍后在各功能页登录")
    OobeStep.Done -> GuideHeader(AppSymbol.Check, "设置完成", "已完成全部设置，开始使用 NNU Helper")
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
    readingDone: Boolean,
    agreed: Boolean,
    reachedBottom: Boolean,
    onReadingDone: () -> Unit,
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

    // Privacy / Auth 步骤需要先阅读 5 秒说明、滚动到底并勾选同意后才允许继续。
    // 阅读完成状态由 OobeScreen 按步骤保存：本流程内读秒结束后再回来不再读秒。
    val readingSeconds = if (step == OobeStep.Privacy || step == OobeStep.Auth) 5 else 0
    var countdown by remember(step) { mutableIntStateOf(if (readingDone) 0 else readingSeconds) }
    LaunchedEffect(step, readingDone) {
        if (readingSeconds <= 0 || readingDone) {
            countdown = 0
            return@LaunchedEffect
        }
        countdown = readingSeconds
        while (countdown > 0) {
            delay(1000)
            countdown -= 1
        }
        onReadingDone()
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
                        // 滚动到底即视为已阅读：停止读秒并记录已读，返回重进不再读秒
                        onReachedBottom()
                        onReadingDone()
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
                            if (countdown > 0) {
                                Text(
                                    text = "请阅读说明 $countdown 秒后可继续",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                )
                            }
                            when (step) {
                                OobeStep.Disclaimer -> OobeBottomRow(onBack = onBack) {
                                    PrimaryButton("下一步") { onNext(OobeStep.Privacy) }
                                }
                                OobeStep.Permissions -> PermissionsBottom(
                                    notificationGranted = notificationGranted,
                                    notificationPermanentlyDenied = notificationPermanentlyDenied,
                                    onRequestNotification = requestNotificationPermission,
                                    onNext = { onNext(OobeStep.Auth) },
                                    onBack = onBack,
                                )
                                OobeStep.Privacy -> PrivacyBottom(
                                    enabled = countdown == 0 && reachedBottom && agreed,
                                    onNext = { onNext(OobeStep.Permissions) },
                                    onBack = onBack,
                                )
                                OobeStep.Auth -> AuthBottom(
                                    studentId = state.studentId,
                                    enabled = countdown == 0 && reachedBottom && agreed && !loggingIn,
                                    loggingIn = loggingIn,
                                    error = loginError,
                                    onLogin = onLogin,
                                    onNext = { onNext(OobeStep.Done) },
                                    onSkip = onSkip,
                                    onBack = onBack,
                                )
                                OobeStep.Done -> OobeBottomRow(onBack = onBack) {
                                    PrimaryButton("开始体验") { onFinish() }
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
        title = "免责声明",
        body = "欢迎使用 NNU Helper（以下简称“本应用”）。本应用是面向南京师范大学校园生活的非官方个人学习与辅助工具，与南京师范大学及其相关部门、院系不存在任何隶属、合作或授权关系。在开始使用前，请你仔细阅读并理解以下声明；继续使用即表示你已知悉并接受本声明的全部内容。",
    )
    legalSection(
        key = "disclaimer_source",
        title = "一、数据来源与可用性",
        body = "• 本应用展示的课表、换课通知、校园卡余额与交易、宿舍电费、生活用水码、校园 VPN 等信息，均来自学校官方服务或公开页面，由本应用在你主动操作时实时请求。\n" +
            "• 接口协议与页面结构可能随学校系统升级、维护或策略调整而发生变化，导致部分功能暂时不可用、数据延迟或显示错误；本应用不保证服务持续可用，也不保证数据绝对准确。\n" +
            "• 涉及缴费、余额、电费、用水码等关键信息时，请以学校官方渠道显示为准。",
    )
    legalSection(
        key = "disclaimer_usage",
        title = "二、使用规范",
        body = "• 请仅将本应用用于个人合法的校园学习与生活辅助，不得用于任何商业用途、营利活动或对外提供服务。\n" +
            "• 禁止利用本应用进行高频请求、批量抓取、恶意刷取、绕过认证或验证机制、攻击或干扰学校信息系统，以及任何违反法律法规和学校规章制度的行为。\n" +
            "• 请妥善保管自己的统一身份认证账号与设备。因账号出借、设备丢失、Root/越狱环境或第三方工具导致的账号与信息安全风险，由使用者自行承担。",
    )
    legalSection(
        key = "disclaimer_account",
        title = "三、账号与本机数据",
        body = "• 本应用不保存统一身份认证明文密码，登录会话与相关数据仅保存在本机应用私有目录，其中敏感字段使用 Android Keystore AES/GCM 加密。\n" +
            "• 本应用不会将你的账号、Cookie、课表等个人数据上传到开发者自建的服务器，也不会用于广告或向第三方出售。\n" +
            "• 请勿在公共设备或他人设备上保持登录状态；使用完毕后可随时在功能页退出登录并清除本机会话。",
    )
    legalSection(
        key = "disclaimer_liability",
        title = "四、免责条款",
        body = "• 本应用按“现状”提供，不作任何明示或默示的保证，包括但不限于适销性、特定用途适用性与不侵权保证。\n" +
            "• 在法律允许的最大范围内，开发者与贡献者不对因使用或无法使用本应用而产生的任何直接或间接损失承担责任，包括但不限于数据丢失、账号异常、错过通知、成绩或缴费延误等。\n" +
            "• 本应用以 GPL-3.0-only 许可证开源，具体免责与许可条款以仓库根目录 LICENSE 文件为准。\n" +
            "• 若你不同意本声明的任何内容，请立即停止使用并卸载本应用。",
    )
    legalSection(
        key = "disclaimer_change",
        title = "五、变更与停止使用",
        body = "• 本应用为非商业个人项目，开发者有权随时修改功能、暂停或终止维护，而无需事先通知。\n" +
            "• 本声明可能随功能变化而更新，更新后的内容将在本页面展示。\n" +
            "• 你可以随时在系统设置中清除本应用数据或直接卸载本应用以停止使用。",
    )
}

private fun LazyListScope.privacyContent(
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
) {
    legalSection(
        key = "privacy_intro",
        title = "引言与适用范围",
        body = "本隐私政策与用户协议（以下简称“本协议”）适用于 NNU Helper 应用。我们重视你的隐私与数据安全，本协议说明本应用会处理哪些信息、如何存储与保护这些信息、会向哪些服务发起网络请求，以及你享有的控制权利。请仔细阅读全文，滚动到底部并勾选同意后方可继续。",
    )
    legalSection(
        key = "privacy_data",
        title = "一、我们处理哪些信息",
        body = "• 账号与会话信息：统一认证账号标识、昵称、登录票据、校园服务域 Cookie，用于保持登录状态并展示账号信息。\n" +
            "• 校园业务数据：课表与换课通知、校园卡余额与交易记录、宿舍电费房间与电量、生活用水码状态等，用于在本机展示与提醒。\n" +
            "• 本机配置信息：接口地址配置、主题与外观偏好、通知开关等设置项，用于提供个性化体验。\n" +
            "• 本应用不会收集你的通讯录、短信、精确位置、相册、麦克风、广告标识符等与校园辅助功能无关的个人信息，也不会用于广告或用户画像。",
    )
    legalSection(
        key = "privacy_storage",
        title = "二、信息存储与安全",
        body = "• 上述信息仅保存在你的设备本机应用私有目录（SharedPreferences 等），不会上传到开发者自建服务器。\n" +
            "• 账号、会话、Cookie、接口配置、用水码等敏感配置通过 Android Keystore 中的 AES/GCM 密钥加密后存储（密文前缀 enc1:），应用清单已关闭系统备份（allowBackup=false），避免数据随备份外泄。\n" +
            "• 校园卡、用水码等敏感页面启用防截屏/录屏保护；应用日志统一经过脱敏处理，不记录明文密码、完整 Cookie 或票据。\n" +
            "• 你可以在各功能页退出登录以清除会话，也可在系统设置中清除应用数据或卸载应用以删除全部本机数据。",
    )
    legalSection(
        key = "privacy_network",
        title = "三、网络请求与第三方",
        body = "• 本应用仅在你主动操作或功能需要时，向你配置的学校官方服务（统一身份认证、课表、校园卡、电费、用水码、校园 VPN 等）发起请求，不会向第三方广告、统计或数据分析平台上传你的个人信息。\n" +
            "• 应用默认禁止明文 HTTP 流量，仅对校园相关域名放行，并对其它连接执行系统证书校验；WebView 登录遇到证书错误会阻止加载。\n" +
            "• 统一认证登录在应用内嵌 WebView 中加载学校官方认证页面完成，页面内容由学校服务提供，其信息处理适用学校相关规定。\n" +
            "• 电费小组件、通知提醒等功能由本机触发，不经过第三方推送服务器。",
    )
    legalSection(
        key = "privacy_permissions",
        title = "四、系统权限用途",
        body = "• 网络访问与网络状态：用于查询课表、校园卡、电费、用水码及校园 VPN 连接。\n" +
            "• 通知权限（Android 13 及以上）：用于上课提醒、校园卡余额变动与电费不足提醒，仅在你在权限步骤或设置中授权后生效。\n" +
            "• 桌面快捷方式权限（MIUI / HyperOS）：用于在桌面显示宿舍电费小组件与快捷方式，由你在系统权限页或权限编辑页手动开启。\n" +
            "• 前台服务（specialUse）：仅用于校园 VPN 连接期间保持隧道运行，并在通知栏显示运行状态。\n" +
            "• 所有运行时权限均在你主动点击对应权限项后才向系统申请，拒绝授权不影响其它功能使用。",
    )
    legalSection(
        key = "privacy_rights",
        title = "五、你的权利与控制",
        body = "• 你可以在「设置 → 隐私与权限」查看权限状态并按需授权或前往系统设置调整。\n" +
            "• 你可以在账号相关页面或各功能页退出登录，退出后会清除保存的登录会话与 WebView 登录数据。\n" +
            "• 你可以不登录直接跳过统一认证，稍后在课表、校园卡等功能页按需登录。\n" +
            "• 你可以通过清除应用数据或卸载应用随时删除本机保存的全部信息。",
    )
    legalSection(
        key = "privacy_risk",
        title = "六、免责与风险提示",
        body = "• 本应用为非官方个人项目，接口与页面解析来自公开信息与客户端行为分析，可能因学校系统更新而失效；请以学校官方渠道信息为准。\n" +
            "• 请勿在公共设备保持登录状态，也不要将账号凭据提供给他人或第三方工具。\n" +
            "• 禁止将本应用用于商业用途、高频抓取、绕过认证或干扰学校系统的行为。\n" +
            "• 本应用按“现状”提供，除法律另有规定外，开发者不对使用过程中产生的间接损失承担责任。",
    )
    legalSection(
        key = "privacy_license",
        title = "七、开源许可与协议更新",
        body = "• 本应用以 GPL-3.0-only 许可证开源，源代码与完整许可条款见项目仓库中的 LICENSE 文件及关于页开源许可说明。\n" +
            "• 本协议可能随功能与数据处理方式的变化而更新，更新内容将在本页面展示，重大变化会在应用内提示。\n" +
            "• 若你不同意更新后的协议，请停止使用本应用。",
    )
    agreementItem(
        key = "privacy_agree",
        title = "我已阅读并同意上述隐私与协议内容",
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
            text = "下一步",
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
        SmallTitle(text = "系统权限", modifier = Modifier.fillMaxWidth())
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
                title = "通知权限",
                summary = "用于上课提醒、校园卡余额变动与电费不足提醒",
                endActions = {
                    if (notificationGranted) {
                        GrantedCheckIndicator()
                    } else {
                        StatusTagMiuix(
                            label = if (notificationPermanentlyDenied) "去设置" else "点击授权",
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
                title = "桌面快捷方式",
                summary = "用于在桌面显示宿舍电费小组件与快捷方式（MIUI / HyperOS）",
                endActions = {
                    if (shortcutGranted) GrantedCheckIndicator() else StatusTagMiuix(
                        label = "点击授权",
                        backgroundColor = MiuixTheme.colorScheme.secondaryContainerVariant,
                        contentColor = MiuixTheme.colorScheme.onSecondaryContainerVariant,
                    )
                },
                onClick = onRequestShortcut,
            )
        }
        SmallTitle(text = "已随安装授予", modifier = Modifier.fillMaxWidth())
        OobeCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            BasicComponent(
                title = "网络访问",
                summary = "用于查询课表、校园卡、电费与用水码",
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
                    text = "暂不开启，稍后再说",
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else null,
    ) {
        PrimaryButton(
            text = when {
                notificationGranted -> "下一步"
                notificationPermanentlyDenied -> "前往系统设置"
                else -> "允许通知"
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
                    title = "已登录",
                    summary = "账号 ${state.studentId}",
                    endActions = { GrantedCheckIndicator() },
                )
            }
        }
    }
    legalSection(
        key = "auth_intro",
        title = "统一认证登录说明",
        body = "本应用使用学校统一身份认证为课表、校园卡等功能获取登录态。请仔细阅读以下说明，滚动到底部并勾选同意后方可登录；你也可以随时选择“跳过，暂不登录”，稍后在各功能页登录。",
    )
    legalSection(
        key = "auth_how",
        title = "一、登录方式",
        body = "• 点击下方“登录”后，本应用会在内嵌 WebView 中加载学校官方统一身份认证页面，你需要在官方页面中自行输入账号与密码并完成可能出现的验证码、人机验证或多因子验证。\n" +
            "• 登录页面由学校官方服务提供，本应用不会自绘账号密码表单，也不会拦截或记录你输入的密码。\n" +
            "• 登录成功后，应用会从已登录的校园服务页面读取所需的登录凭证与会话信息用于后续查询。",
    )
    legalSection(
        key = "auth_password",
        title = "二、关于密码与会话",
        body = "• 本应用不保存统一身份认证明文密码；登录会话、账号标识、票据与校园服务域 Cookie 仅在登录成功后保存于本机应用私有目录。\n" +
            "• 上述敏感数据使用 Android Keystore 的 AES/GCM 密钥加密存储，且应用已关闭系统备份（allowBackup=false）。\n" +
            "• 会话仅用于向学校官方服务发起与你操作相关的查询请求，不会上传到开发者自建服务器或用于其它用途。",
    )
    legalSection(
        key = "auth_expiry",
        title = "三、会话过期与安全验证",
        body = "• 学校统一认证会话存在有效期，过期或失效后需要重新登录；部分页面会提示会话已过期。\n" +
            "• 登录过程中如遇到验证码、人机验证或多因子认证，请直接在官方页面中按提示完成；页面加载异常时可关闭后重试。\n" +
            "• 若学校服务调整认证流程或接口，登录可能暂时失败，请以学校官方渠道为准。",
    )
    legalSection(
        key = "auth_logout",
        title = "四、跳过与退出登录",
        body = "• 你可以随时点击“跳过，暂不登录”跳过本步骤，不影响后续使用其它无需登录的功能。\n" +
            "• 登录后可在各功能页或账号相关页面退出登录，退出时会清除本机保存的会话并清理 WebView 登录数据。\n" +
            "• 你也可以通过清除应用数据或卸载应用删除全部本机登录信息。",
    )
    legalSection(
        key = "auth_non_official",
        title = "五、非官方说明",
        body = "• 本应用为非官方个人工具，与学校官方无关；统一身份认证页面与账号体系由学校提供并适用学校相关规定。\n" +
            "• 请勿在公共设备保持登录状态，也不要将账号出借他人或用于任何违反法律法规与学校规定的用途。",
    )
    agreementItem(
        key = "auth_agree",
        title = "我已阅读并了解上述统一认证登录说明",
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
                text = "跳过，暂不登录",
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        PrimaryButton(
            text = when {
                loggedIn -> "下一步"
                loggingIn -> "登录中…"
                else -> "登录"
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
        SmallTitle(text = "设置摘要", modifier = Modifier.fillMaxWidth())
        OobeCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            BasicComponent(
                title = "账号",
                summary = if (state.studentId.isBlank()) "统一认证登录后自动获取" else state.studentId,
            )
            BasicComponent(
                title = "权限",
                summary = "通知${if (notificationGranted) "已开启" else "未开启"} · 桌面快捷方式${if (ShortcutPermission.isGranted(context)) "已授权" else "未授权"}",
            )
        }
    }
}

/* ------------------------------ 通用组件 ------------------------------ */

/**
 * 引导页底部操作区背后的渐进模糊遮罩（与顶部 GlassTopAppBar 渐进模糊同风格）：
 * - 背景层比内容多出上方 [OobeBottomBlurTail] 的渐隐尾部（不改变按钮区布局高度）；
 * - 越靠底部模糊越强，向上经 [ProgressiveBlur.Bottom] + smooth 曲线平滑过渡到清晰；
 * - 叠加由底向上渐弱的浅色 scrim（与顶部 scrim 镜像），保证浅色动态背景上的文字可读性；
 * - 无 RuntimeShader / 无采样源时退化为纯 scrim 渐变，不绘制模糊；
 * - 仅绘制，不挂接任何指针输入，不拦截按钮与底层列表的点击和滚动。
 */
private val OobeBottomBlurTail = 32.dp

@Composable
private fun OobeBottomBar(
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val surface = MiuixTheme.colorScheme.surface
    val tailPx = with(LocalDensity.current) { OobeBottomBlurTail.roundToPx() }
    var contentHeightPx by remember { mutableIntStateOf(0) }
    val totalHeightPx = contentHeightPx + tailPx
    val startFraction = if (totalHeightPx > 0) contentHeightPx / totalHeightPx.toFloat() else 0f
    val gradient = remember(startFraction) {
        // 底部满模糊覆盖整个操作区，只在顶部 32dp 尾部内平滑淡出到清晰。
        ProgressiveBlur.Bottom.copy(
            startFraction = startFraction.coerceIn(0f, 0.98f),
            endFraction = 1f,
            curve = 0.6f,
        )
    }
    val activeBackdrop = backdrop?.takeIf { isRuntimeShaderSupported() }
    val blurActive = activeBackdrop != null
    val scrimBrush = remember(surface, blurActive) {
        if (blurActive) {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.10f to surface.copy(alpha = 0.05f),
                0.25f to surface.copy(alpha = 0.16f),
                0.50f to surface.copy(alpha = 0.34f),
                0.75f to surface.copy(alpha = 0.48f),
                1.0f to surface.copy(alpha = 0.56f),
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.25f to surface.copy(alpha = 0.35f),
                0.60f to surface.copy(alpha = 0.80f),
                1.0f to surface.copy(alpha = 0.94f),
            )
        }
    }
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = if (blurActive) 1f else 0f }
                    .then(
                        if (activeBackdrop != null) {
                            Modifier.progressiveTextureBlur(
                                backdrop = activeBackdrop,
                                shape = RectangleShape,
                                blurRadius = 32f,
                                gradient = gradient,
                                noiseCoefficient = 0f,
                                enabled = true,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = scrimBrush)
                    },
            )
            Box(modifier = Modifier.onSizeChanged { contentHeightPx = it.height }) {
                content()
            }
        },
    ) { measurables, constraints ->
        val contentPlaceable = measurables[1].measure(constraints)
        val width = contentPlaceable.width
        val height = contentPlaceable.height + tailPx
        val backgroundPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        layout(width, height) {
            backgroundPlaceable.placeRelative(0, 0)
            contentPlaceable.placeRelative(0, tailPx)
        }
    }
}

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
                    text = "上一步",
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
            contentDescription = "已选择",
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
