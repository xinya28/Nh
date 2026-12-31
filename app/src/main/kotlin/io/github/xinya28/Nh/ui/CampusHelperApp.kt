package io.github.xinya28.Nh.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.feature.update.UpdateController
import io.github.xinya28.Nh.ui.component.UpdateDialogHost
import io.github.xinya28.Nh.ui.oobe.OobeScreen
import io.github.xinya28.Nh.ui.page.MainPage
import io.github.xinya28.Nh.ui.theme.CampusHelperTheme
import io.github.xinya28.Nh.security.BiometricGate
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.theme.hideSpec
import io.github.xinya28.Nh.ui.theme.miuixFadeTween
import io.github.xinya28.Nh.ui.theme.pageShowSpec
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay

/**
 * 生物验证门禁总开关：「生物识别」功能暂时隐藏（todo 第 7 项）。
 * 置回 true 即恢复冷启动/回前台门禁，同时需恢复设置页 SHOW_BIOMETRIC_SETTINGS 入口。
 * 即使旧用户已存 biometric_enabled=true，false 时也不会触发系统验证。
 */
private const val ENABLE_BIOMETRIC_GATE = false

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
        // 入口暂时隐藏：开关关闭时不再包裹 BiometricGate，旧用户 biometric_enabled=true 也不会弹系统验证。
        if (ENABLE_BIOMETRIC_GATE) {
            BiometricGate { AppRootContent(state) }
        } else {
            AppRootContent(state)
        }
    }
}

@Composable
private fun AppRootContent(state: AppState) {
    val reduce = LocalReduceMotion.current
    val context = LocalContext.current
    // 启动后静默检查一次更新：禁用时跳过，6 小时节流，无更新/失败不打扰用户。
    LaunchedEffect(Unit) {
        UpdateController.ensureInit(context)
        delay(1200)
        UpdateController.autoCheckOnStart(context)
    }
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.onboarded,
            transitionSpec = {
                if (reduce) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else if (targetState) {
                    // OOBE → 主页：OOBE 向左收起，主页按 Miuix 页面显示规范淡入
                    fadeIn(pageShowSpec<Float>()) togetherWith
                        (slideOutHorizontally(animationSpec = hideSpec<IntOffset>()) { fullWidth -> -fullWidth } +
                            fadeOut(miuixFadeTween<Float>()))
                } else {
                    // 主页 → OOBE（重播引导）：反向滑入，与退出方向对称、进出用同一套淡入淡出
                    (slideInHorizontally(animationSpec = pageShowSpec<IntOffset>()) { fullWidth -> -fullWidth } +
                        fadeIn(miuixFadeTween<Float>())) togetherWith
                        fadeOut(hideSpec<Float>())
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
        // 更新弹窗覆盖在 OOBE / 主页之上，由 UpdateController 状态驱动。
        UpdateDialogHost()
    }
}
