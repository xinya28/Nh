package io.github.xinya28.Nh.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.ui.oobe.OobeScreen
import io.github.xinya28.Nh.ui.page.MainPage
import io.github.xinya28.Nh.ui.theme.CampusHelperTheme
import io.github.xinya28.Nh.security.BiometricGate
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import top.yukonga.miuix.kmp.anim.folmeSpring

/**
 * 应用入口：未完成引导走 OOBE，否则直接进入首页外壳。
 * 转场：OOBE 完成进入主页时，OOBE 整页向左滑出（主页在下方淡入）；
 * 从主页重播引导时反向从左侧滑入 OOBE。减少动态效果时退化为直接切换。
 * 不播放启动/开屏动画，减少冷启动等待与首屏渲染开销。
 */
@Composable
fun CampusHelperApp(state: AppState) {
    CampusHelperTheme(themeState = state.themeState) {
        // 生物验证门禁放在主题内部：共享 navigationevent 分发器，锁定时可用预测性返回处理器吞掉返回。
        BiometricGate {
        val reduce = LocalReduceMotion.current
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.onboarded,
                transitionSpec = {
                    if (reduce) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else if (targetState) {
                        // OOBE → 主页：OOBE 向左滑出，主页淡入
                        fadeIn(folmeSpring(damping = 1f, response = 0.35f)) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                            ) { fullWidth -> -fullWidth } + fadeOut(tween(durationMillis = 260)))
                    } else {
                        // 主页 → OOBE（重播引导）：反向滑入，保持与退出方向对称
                        (slideInHorizontally(
                            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                        ) { fullWidth -> -fullWidth } + fadeIn(tween(durationMillis = 260))) togetherWith
                            fadeOut(folmeSpring(damping = 1f, response = 0.25f))
                    }
                },
                label = "rootRoute",
            ) { onboarded ->
                if (!onboarded) {
                    OobeScreen(
                        state = state,
                        onFinish = { state.finishOobe() },
                        onCancel = if (state.oobeEscapable) {
                            { state.cancelOobe() }
                        } else {
                            null
                        },
                    )
                } else {
                    MainPage(
                        state = state,
                        onReplayOnboarding = { state.replayOnboarding() },
                    )
                }
            }
        }
        }
    }
}
