package io.github.xinya28.nnuhelper.ui.util

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * 移植自 XMillet core/PredictiveBackController.kt：
 * 控制应用是否把返回事件交给系统的 OnBackInvoked 通道（预测性返回）。
 * 该开关实质是 ApplicationInfo 的 privateFlagsExt 位；只在 Android 14+ 开启，
 * Android 13 上 ROM 的兼容回调会与自建回调形成自循环直至 ANR。
 */
object PredictiveBackController {

    private const val METHOD_SET_ENABLE_ON_BACK_INVOKED = "setEnableOnBackInvokedCallback"
    private const val HIDDEN_API_SIGNATURE =
        "Landroid/content/pm/ApplicationInfo;->setEnableOnBackInvokedCallback"

    fun applyPredictiveBackEnabled(app: Application, enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val target = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        runCatching {
            HiddenApiBypass.addHiddenApiExemptions(HIDDEN_API_SIGNATURE)
            val method = ApplicationInfo::class.java.getDeclaredMethod(
                METHOD_SET_ENABLE_ON_BACK_INVOKED,
                Boolean::class.javaPrimitiveType,
            )
            method.isAccessible = true
            method.invoke(app.applicationInfo, target)
        }
    }
}
