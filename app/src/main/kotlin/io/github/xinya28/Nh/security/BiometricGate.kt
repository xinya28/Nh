package io.github.xinya28.Nh.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.PredictiveBackHandler
import io.github.xinya28.Nh.ui.util.SecureScreen
import java.util.concurrent.atomic.AtomicInteger

private const val BIOMETRIC_PREFS = "campus_helper_prefs"
private const val BIO_KEY_ENABLED = "biometric_enabled"

private tailrec fun Context.findGateActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findGateActivity()
    else -> null
}

/**
 * 生物验证门禁：当用户在设置中开启 `biometric_enabled` 且设备已设置锁屏时，
 * 冷启动或从后台回到前台都会先锁定界面，通过系统生物识别或锁屏凭据后才展示应用内容。
 * 未通过前用不透明遮罩覆盖并拦截触摸/返回键，避免隐私数据被绕过查看。
 */
@Composable
fun BiometricGate(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = remember(context) { context.findGateActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember {
        context.applicationContext.getSharedPreferences(BIOMETRIC_PREFS, Context.MODE_PRIVATE)
    }
    val keyguard = remember {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }

    fun protectionActive(): Boolean =
        keyguard?.isDeviceSecure == true && prefs.getBoolean(BIO_KEY_ENABLED, false)

    val title = stringResource(R.string.stg_biometric_verify_title)
    val desc = stringResource(R.string.stg_biometric_verify_desc)
    val failedText = stringResource(R.string.stg_biometric_verify_failed)
    val retryText = stringResource(R.string.stg_biometric_title)

    var locked by remember { mutableStateOf(protectionActive()) }
    var prompting by remember { mutableStateOf(false) }
    var pendingCredential by remember { mutableStateOf(false) }
    var justAuthenticated by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val promptToken = remember { AtomicInteger(0) }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        pendingCredential = false
        prompting = false
        if (result.resultCode == Activity.RESULT_OK) {
            locked = false
            failed = false
            justAuthenticated = true
        } else {
            failed = true
        }
    }

    fun startAuth() {
        val act = activity ?: return
        if (prompting || pendingCredential) return
        prompting = true
        failed = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val token = promptToken.incrementAndGet()
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    if (token != promptToken.get()) return
                    prompting = false
                    locked = false
                    failed = false
                    justAuthenticated = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (token != promptToken.get()) return
                    prompting = false
                    failed = true
                }
            }
            runCatching {
                BiometricPrompt.Builder(act)
                    .setTitle(title)
                    .setSubtitle(desc)
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                    .build()
                    .authenticate(CancellationSignal(), act.mainExecutor, callback)
            }.onFailure {
                prompting = false
                failed = true
            }
        } else {
            val intent = keyguard?.createConfirmDeviceCredentialIntent(title, desc)
            if (intent == null) {
                prompting = false
                failed = true
                return
            }
            pendingCredential = true
            runCatching { credentialLauncher.launch(intent) }.onFailure {
                pendingCredential = false
                prompting = false
                failed = true
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (protectionActive()) {
                        if (justAuthenticated) {
                            justAuthenticated = false
                        } else if (!prompting && !pendingCredential) {
                            locked = true
                        }
                    } else {
                        locked = false
                        failed = false
                        justAuthenticated = false
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (protectionActive()) {
                        if (justAuthenticated) {
                            justAuthenticated = false
                        } else if (locked && !prompting && !pendingCredential && !failed) {
                            startAuth()
                        }
                    } else {
                        locked = false
                        failed = false
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (protectionActive() && !prompting && !pendingCredential) {
                        locked = true
                        failed = false
                        justAuthenticated = false
                        promptToken.incrementAndGet()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // 首次组合时若 Activity 已经处于 RESUMED（观察者注册晚于 ON_RESUME），不会收到后续
        // ON_RESUME 事件；这里主动触发一次验证，避免停在锁定遮罩上无验证弹窗、无重试按钮。
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            locked && protectionActive() && !prompting && !pendingCredential && !failed
        ) {
            startAuth()
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SecureScreen(enabled = locked)

    Box(modifier = Modifier.fillMaxSize()) {
        // 锁定时同时从无障碍语义树隐藏底层页面内容，避免被 TalkBack 等读出。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (locked) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            content()
        }
        if (locked) {
            val dark = isSystemInDarkTheme()
            val bg = if (dark) Color(0xFF101418) else Color(0xFFF7F8FA)
            val fg = if (dark) Color(0xFFF2F4F7) else Color(0xFF171A1F)
            val secondary = if (dark) Color(0xFFB8C0CC) else Color(0xFF5A6370)
            // 预测性返回同样被吞掉：手势提交也不退出、不绕过锁定。
            PredictiveBackHandler(enabled = true, onBack = {})
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = fg,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    ),
                )
                BasicText(
                    text = if (failed) failedText else desc,
                    style = TextStyle(
                        color = secondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
                )
                if (failed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(fg.copy(alpha = 0.12f))
                            .clickable { startAuth() }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = retryText,
                            style = TextStyle(color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }
    }
}
