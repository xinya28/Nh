package io.github.xinya28.Nh.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/**
 * 低开销时钟源：只在界面处于 RESUMED 时按 [intervalMs] 节流更新时间戳，进入后台自动暂停。
 * [active] 在协程内读取（不在组合期读取），离屏页面不会每 tick 写入状态引发无效重组。
 *
 * 返回值是 [State]，**不要在整页作用域直接读 `.value`**（会导致整页每秒重组）；
 * 交给叶子 composable 或 `derivedStateOf` 读取，只让真正依赖时间的节点重组。
 */
@Composable
fun rememberTickerMillis(intervalMs: Long = 1000L, active: () -> Boolean = { true }): State<Long> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner, intervalMs) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val now = System.currentTimeMillis()
                if (active()) {
                    state.longValue = now
                }
                // 对齐到下一个整秒边界，避免倒计时跳秒
                val rem = now % intervalMs
                delay((intervalMs - rem).coerceAtLeast(50L).coerceAtMost(intervalMs))
            }
        }
    }
    return state
}
