package io.github.xinya28.Nh.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.xinya28.Nh.R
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
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SecureScreen(enabled = locked)

    Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (locked) {
            val dark = isSystemInDarkTheme()
            val bg = if (dark) Color(0xFF101418) else Color(0xFFF7F8FA)
            val fg = if (dark) Color(0xFFF2F4F7) else Color(0xFF171A1F)
            val secondary = if (dark) Color(0xFFB8C0CC) else Color(0xFF5A6370)
            BackHandler(enabled = true) { }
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
                Text(
                    text = title,
                    color = fg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (failed) failedText else desc,
                    color = secondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
                )
                if (failed) {
                    Button(onClick = { startAuth() }) {
                        Text(text = retryText)
                    }
                }
            }
        }
    }
}
