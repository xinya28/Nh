package io.github.xinya28.Nh.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.card.CardQrBitmapCache
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 二维码位图生成状态（生成中 / 成功 / 失败）。 */
private sealed interface QrBitmapState {
    object Generating : QrBitmapState
    data class Ready(val bitmap: ImageBitmap) : QrBitmapState
    object Failed : QrBitmapState
}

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
                    text = stringResource(R.string.card_qr_refresh_every_minute),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                val qrSizePx = with(LocalDensity.current) { 220.dp.roundToPx() }
                // code 变化时重置失败重试计数。
                var retryKey by remember(code) { mutableStateOf(0) }
                // 命中内存缓存时直接用已生成的位图作为初始值，页面重建后立即显示二维码，不闪「正在生成二维码…」。
                val cachedBitmap = remember(code, qrSizePx, retryKey) {
                    CardQrBitmapCache.get(code, qrSizePx)
                }
                // 在后台线程生成位图，避免 660x660 二维码编码卡主线程；
                // code 变化或组件销毁时 produceState 自动取消协程。
                val bitmapState by produceState<QrBitmapState>(
                    initialValue = cachedBitmap?.let { QrBitmapState.Ready(it) }
                        ?: QrBitmapState.Generating,
                    code,
                    qrSizePx,
                    retryKey,
                ) {
                    val cached = CardQrBitmapCache.get(code, qrSizePx)
                    if (cached != null) {
                        value = QrBitmapState.Ready(cached)
                        return@produceState
                    }
                    value = QrBitmapState.Generating
                    val bitmap = withContext(Dispatchers.Default) {
                        generateQrBitmap(code, qrSizePx)
                    }
                    if (isActive) {
                        if (bitmap != null) {
                            CardQrBitmapCache.put(code, qrSizePx, bitmap)
                            value = QrBitmapState.Ready(bitmap)
                        } else {
                            value = QrBitmapState.Failed
                        }
                    }
                }
                when (val state = bitmapState) {
                    is QrBitmapState.Ready -> {
                        Column(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .clickable { onRefresh() }
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                bitmap = state.bitmap,
                                contentDescription = stringResource(R.string.card_campus_code),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.None,
                                modifier = Modifier.size(220.dp),
                            )
                        }
                        Text(
                            text = if (loading) {
                                stringResource(R.string.card_qr_refreshing)
                            } else {
                                stringResource(R.string.card_qr_tap_to_refresh)
                            },
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    QrBitmapState.Generating -> {
                        Column(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier.size(220.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.card_qr_generating),
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        Text(
                            text = if (loading) {
                                stringResource(R.string.card_qr_refreshing)
                            } else {
                                stringResource(R.string.card_qr_tap_to_refresh)
                            },
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    QrBitmapState.Failed -> {
                        Text(
                            text = stringResource(R.string.card_qr_generate_failed),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.clickable {
                                retryKey++
                                onRefresh()
                            },
                        )
                    }
                }
                if (error != null) {
                    Text(
                        text = stringResource(R.string.card_qr_refresh_failed, error),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            loading -> {
                Text(
                    text = stringResource(R.string.card_qr_loading),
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
                    text = stringResource(R.string.card_retry),
                    onClick = onRefresh,
                )
            }

            else -> {
                Text(
                    text = stringResource(R.string.card_qr_loading),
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
