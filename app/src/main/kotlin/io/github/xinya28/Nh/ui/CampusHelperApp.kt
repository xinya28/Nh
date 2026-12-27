package io.github.xinya28.Nh.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.ui.oobe.OobeScreen
import io.github.xinya28.Nh.ui.page.MainPage
import io.github.xinya28.Nh.ui.theme.CampusHelperTheme
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import top.yukonga.miuix.kmp.anim.folmeSpring

/**
 * 应用入口：未完成引导走 OOBE，否则进入首页外壳。
 * 转场照 Miuix example 的页面切换：纯 fadeIn()/fadeOut()，不做多余缩放。
 * 启动时在最上层叠加全屏启动动画 [SplashScreen]，播放结束淡出露出主界面。
 */
@Composable
fun CampusHelperApp(state: AppState) {
    CampusHelperTheme(themeState = state.themeState) {
        val reduce = LocalReduceMotion.current
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.onboarded,
                transitionSpec = {
                    if (reduce) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn(folmeSpring(damping = 1f, response = 0.35f)) togetherWith fadeOut(folmeSpring(damping = 1f, response = 0.25f))
                    }
                },
                label = "rootRoute",
            ) { onboarded ->
                if (!onboarded) {
                    OobeScreen(
                        state = state,
                        startAtAccount = state.startOobeAtAccount,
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

            // 仅已通过 OOBE 的冷启动显示一次 Splash；首次启动直接进入 OOBE 自己的欢迎动画。
            // 旋转等配置变更由 rememberSaveable 保留状态，不重复播放；OOBE 完成后 onboarded 变 true 也不会补播。
            var showSplash by rememberSaveable { mutableStateOf(state.onboarded) }
            AnimatedVisibility(
                visible = showSplash,
                enter = EnterTransition.None,
                exit = if (reduce) {
                    fadeOut(tween(0))
                } else {
                    fadeOut(tween(280, easing = FastOutSlowInEasing))
                },
            ) {
                SplashScreen(onFinished = { showSplash = false })
            }
        }
    }
}
