package io.github.xinya28.nnuhelper.net

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import io.github.xinya28.nnuhelper.ui.components.StyleButton as Button
import io.github.xinya28.nnuhelper.ui.theme.StyledCard as Card
import top.yukonga.miuix.kmp.basic.Text

/**
 * 设置页可复用的「网络诊断」卡片：验证南师大 API 是否绕过 VPN 直连校园网。
 * 用法：在设置页任意 Column 中放置 `NetworkDiagCard()` 即可。
 */
@Composable
fun NetworkDiagCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("尚未运行") }
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "网络诊断（绕过 VPN 直连校园网）")
            Button(
                onClick = {
                    if (!running) {
                        running = true
                        result = "诊断中…"
                        scope.launch {
                            result = try {
                                NetworkDiagnostics.run(context.applicationContext).summary
                            } catch (e: Exception) {
                                "诊断失败：${e.javaClass.simpleName}: ${e.message}"
                            }
                            running = false
                        }
                    }
                },
            ) {
                Text(text = if (running) "诊断中…" else "运行网络诊断")
            }
            Text(text = result)
        }
    }
}
