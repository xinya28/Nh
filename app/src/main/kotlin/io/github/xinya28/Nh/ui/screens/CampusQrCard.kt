package io.github.xinya28.Nh.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 一卡通支付付款码卡片。
 *
 * 二维码文本来自 easytong 校园卡 H5 的 POST /getH5QRCode，由 zxing 本地生成二维码。
 * 二维码文本属于敏感付款码，禁止打印到日志或写入文件。
 */
@Composable
internal fun CampusQrCard(
    code: String?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            code != null -> {
                Text(
                    text = "每分钟刷新一次",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                val qrSizePx = with(LocalDensity.current) { 220.dp.roundToPx() }
                val qrBitmap = remember(code, qrSizePx) { generateQrBitmap(code, qrSizePx) }
                if (qrBitmap != null) {
                    Column(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(16.dp))
                            .clickable { onRefresh() }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "校园码",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.size(220.dp),
                        )
                    }
                    Text(
                        text = if (loading) "正在刷新…" else "点击二维码立即刷新",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = "二维码生成失败，点击重试",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clickable { onRefresh() },
                    )
                }
                if (error != null) {
                    Text(
                        text = "刷新失败：$error",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            loading -> {
                Text(
                    text = "正在加载校园码…",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }

            error != null -> {
                Text(
                    text = error,
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                TextButton(
                    text = "重试",
                    onClick = onRefresh,
                )
            }

            else -> {
                Text(
                    text = "正在加载校园码…",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
    }
}

private fun generateQrBitmap(code: String, requestedSize: Int): ImageBitmap? {
    return runCatching {
        val size = requestedSize.coerceAtLeast(128)
        val matrix = QRCodeWriter().encode(
            code,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            ),
        )
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val rowOffset = y * size
            for (x in 0 until size) {
                pixels[rowOffset + x] = if (matrix[x, y]) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.WHITE
                }
            }
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrNull()
}
