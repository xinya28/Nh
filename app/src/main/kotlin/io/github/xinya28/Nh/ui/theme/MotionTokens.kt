package io.github.xinya28.Nh.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.anim.folmeSpring

/**
 * 全局动效参数：统一采用 Miuix / KernelSU 原生参数，不再按界面样式各自发明时长。
 * 弹簧直接取自 Miuix 库源码：
 * - 页面/列表显示：folmeSpring(damping = 1f, response = 0.35f)（NavigationRail / TopAppBar showSpec）
 * - 按压缩放：folmeSpring(damping = 0.8f, response = 0.25f)（≈ SinkFeedback spring(0.8f, 600f)）
 * - 收起：folmeSpring(damping = 1f, response = 0.15f)（TopAppBar hideSpec）
 * - 颜色/文字淡入：tween(200, FastOutSlowInEasing)（Miuix example SuperSearchBar / AboutPage）
 */
data class MotionTokens(
    /** 微交互（颜色、标签淡入） */
    val fastMs: Int,
    /** 展开/收起 */
    val mediumMs: Int,
    /** 背景等大范围颜色过渡 */
    val slowMs: Int,
    /** 不再做列表错开 */
    val staggerMs: Int,
    /** 已由 Miuix SinkFeedback 接管，保留字段兼容 */
    val pressScale: Float,
    /** 已由 Miuix HorizontalPager 接管，保留字段兼容 */
    val tabSlideFraction: Float,
    /** 已由 miuix-nav NavDisplay 接管，保留字段兼容 */
    val pageSlideFraction: Float,
    val enterEasing: Easing,
    val exitEasing: Easing,
    val pressSpring: SpringSpec<Float>,
    val contentSpring: SpringSpec<Float>,
    val pageSpring: SpringSpec<Float>,
    val hideSpring: SpringSpec<Float>,
) {
    companion object {
        val Default = MotionTokens(
            fastMs = 200,
            mediumMs = 300,
            slowMs = 300,
            staggerMs = 0,
            pressScale = 0.94f,
            tabSlideFraction = 0f,
            pageSlideFraction = 0f,
            enterEasing = LinearOutSlowInEasing,
            exitEasing = FastOutSlowInEasing,
            pressSpring = folmeSpring(damping = 0.8f, response = 0.25f),
            contentSpring = folmeSpring(damping = 1f, response = 0.35f),
            pageSpring = folmeSpring(damping = 1f, response = 0.35f),
            hideSpring = folmeSpring(damping = 1f, response = 0.15f),
        )
    }
}

val LocalMotion = staticCompositionLocalOf { MotionTokens.Default }

/** 系统「减弱动效」（动画缩放为 0）时为 true，所有自主动画降级为即时完成。 */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    val resolver = context.contentResolver
    fun readReduceMotion(): Boolean = runCatching {
        Settings.Global.getFloat(
            resolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

    var reduce by remember(resolver) { mutableStateOf(readReduceMotion()) }
    // 监听系统动画缩放变化，避免应用运行期间改了开发者选项后状态不刷新。
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduce = readReduceMotion()
            }
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        onDispose { runCatching { resolver.unregisterContentObserver(observer) } }
    }
    return reduce
}

/** 减弱动效时把时长压到 0。 */
fun tweenMs(ms: Int, reduceMotion: Boolean): Int = if (reduceMotion) 0 else ms

/** Miuix 标准淡入淡出时长：tween(200, FastOutSlowInEasing)。 */
const val MIUIX_FADE_MS: Int = 200

/** Miuix 标准淡入淡出曲线。 */
val MiuixFadeEasing: Easing = FastOutSlowInEasing

/** 标准淡入淡出：tween(200, FastOutSlowInEasing)；减弱动效时 0ms 即时完成。 */
fun <T> miuixFadeTween(reduceMotion: Boolean = false): TweenSpec<T> =
    tween(durationMillis = if (reduceMotion) 0 else MIUIX_FADE_MS, easing = FastOutSlowInEasing)

/** 页面/列表显示：folmeSpring(1f, 0.35f)；减弱动效时 snap。 */
fun <T> pageShowSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap<T>() else folmeSpring<T>(damping = 1f, response = 0.35f)

/** 页面/弹层收起：folmeSpring(1f, 0.15f)；减弱动效时 snap。 */
fun <T> hideSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap<T>() else folmeSpring<T>(damping = 1f, response = 0.15f)

/** 按压缩放：folmeSpring(0.8f, 0.25f)；减弱动效时 snap。 */
fun <T> pressSpec(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
    if (reduceMotion) snap<T>() else folmeSpring<T>(damping = 0.8f, response = 0.25f)
