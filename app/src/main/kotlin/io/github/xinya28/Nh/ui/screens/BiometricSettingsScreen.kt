package io.github.xinya28.Nh.ui.screens

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.component.MiuixConfirmDialog
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.SwitchPreference as SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val BIOMETRIC_PREFS = "campus_helper_prefs"
private const val BIOMETRIC_KEY_ENABLED = "biometric_enabled"

private fun biometricIsDeviceSecure(context: Context): Boolean {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return km.isDeviceSecure
}

/** 检测设备是否具备可用于系统验证的生物识别（API 30+ 使用平台 BiometricManager）。 */
private fun biometricHasBiometric(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bm = context.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
        bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    } else false
}

private tailrec fun Context.findActivityForBiometric(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForBiometric()
    else -> null
}

/** 通过系统 BiometricPrompt（API 30+ 可回退设备凭据）或锁屏凭据确认完成一次验证。 */
private fun authenticateForBiometric(
    activity: Activity,
    title: String,
    description: String,
    cancelText: String,
    onSuccess: () -> Unit,
    onError: () -> Unit,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val executor = activity.mainExecutor
        val builder = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(description)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onError()
            }
        }
        runCatching {
            builder.build().authenticate(CancellationSignal(), executor, callback)
        }.onFailure { onError() }
    } else {
        onError()
    }
}

/** 生物验证二级页：系统验证通过后开启，持久化于 campus_helper_prefs，可随时直接关闭。 */
@Composable
fun BiometricSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember {
        context.applicationContext.getSharedPreferences(BIOMETRIC_PREFS, Context.MODE_PRIVATE)
    }
    var enabled by remember { mutableStateOf(prefs.getBoolean(BIOMETRIC_KEY_ENABLED, false)) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }

    val deviceSecure = remember { biometricIsDeviceSecure(context) }
    val available = deviceSecure
    val unavailableText = stringResource(R.string.stg_biometric_status_unavailable)
    val failedText = stringResource(R.string.stg_biometric_verify_failed)
    val verifyTitle = stringResource(R.string.stg_biometric_verify_title)
    val verifyDesc = stringResource(R.string.stg_biometric_verify_desc)
    val cancelText = stringResource(R.string.stg_biometric_verify_cancel)

    fun persist(value: Boolean) {
        enabled = value
        prefs.edit().putBoolean(BIOMETRIC_KEY_ENABLED, value).apply()
    }

    // API < 30 的锁屏凭据确认通过 ActivityResult 返回结果。
    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            persist(true)
        } else {
            dialogMessage = failedText
        }
    }

    fun startVerify() {
        if (!available) {
            dialogMessage = unavailableText
            return
        }
        val activity = context.findActivityForBiometric()
        if (activity == null) {
            dialogMessage = failedText
            return
        }
        val useKeyguard = Build.VERSION.SDK_INT < Build.VERSION_CODES.R
        if (useKeyguard) {
            val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val intent = km?.createConfirmDeviceCredentialIntent(verifyTitle, verifyDesc)
            if (intent == null) {
                dialogMessage = failedText
            } else {
                credentialLauncher.launch(intent)
            }
        } else {
            authenticateForBiometric(
                activity = activity,
                title = verifyTitle,
                description = verifyDesc,
                cancelText = cancelText,
                onSuccess = { persist(true) },
                onError = { dialogMessage = failedText },
            )
        }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = stringResource(R.string.stg_biometric_title),
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { scrollState.value > 0 },
                    navigationIcon = {
                        BarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = stringResource(R.string.stg_back),
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(scrollState, overscrollEffect = null)
                .padding(top = padding.calculateTopPadding())
                .padding(top = 4.dp, bottom = bottomInset + 28.dp),
        ) {
            AnimatedItem(index = 0) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_biometric_title)) {
                    SwitchPreference(
                        title = stringResource(R.string.stg_biometric_switch_title),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Biometric,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        },
                        summary = if (enabled) stringResource(R.string.stg_biometric_summary_on)
                        else stringResource(R.string.stg_biometric_summary_off),
                        checked = enabled,
                        onCheckedChange = { want ->
                            if (!want) {
                                // 直接关闭，避免用户被锁死在开启状态。
                                persist(false)
                            } else if (!enabled) {
                                startVerify()
                            }
                        },
                    )
                }
            }

            AnimatedItem(index = 1) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_biometric_status_title)) {
                    Text(
                        text = if (available) stringResource(R.string.stg_biometric_status_available)
                        else stringResource(R.string.stg_biometric_status_unavailable),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            }

            AnimatedItem(index = 2) {
                MiuixSettingsGroup(title = stringResource(R.string.stg_biometric_usage_title)) {
                    Text(
                        text = stringResource(R.string.stg_biometric_usage_body),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            }
        }
    }

    MiuixConfirmDialog(
        show = dialogMessage != null,
        title = stringResource(R.string.stg_biometric_title),
        message = dialogMessage.orEmpty(),
        confirmText = stringResource(R.string.stg_confirm),
        dismissText = null,
        onConfirm = { dialogMessage = null },
        onDismiss = { dialogMessage = null },
    )
}
