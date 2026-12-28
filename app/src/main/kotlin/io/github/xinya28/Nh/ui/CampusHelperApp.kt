package io.github.xinya28.Nh.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.ui.oobe.OobeScreen
import io.github.xinya28.Nh.ui.page.MainPage
import io.github.xinya28.Nh.ui.theme.CampusHelperTheme
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import top.yukonga.miuix.kmp.anim.folmeSpring

/**
 * 应用入口：未完成引导走 OOBE，否则直接进入首页外壳。
 * 转场照 Miuix example 的页面切换：纯 fadeIn()/fadeOut()，不做多余缩放。
 * 不播放启动/开屏动画，减少冷启动等待与首屏渲染开销。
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
        }
    }
}
