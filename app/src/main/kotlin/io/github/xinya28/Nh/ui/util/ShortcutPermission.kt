package io.github.xinya28.Nh.ui.util

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * 「桌面快捷方式」权限（HyperOS / MIUI 的 MIUIOP 10017，对应桌面小组件与快捷方式授权）。
 *
 * - MIUI / HyperOS：该权限由桌面（com.miui.home）在安装时声明、系统用 AppOps 10017 管控，
 *   应用需在清单声明 com.android.launcher.permission.INSTALL_SHORTCUT 后才会出现在系统的权限授权流程里；
 *   是否允许以 AppOps 模式为准（allow = 已授权，ignore / ask = 未授权）。
 * - 非 MIUI ROM：退化为检查 com.android.launcher.permission.INSTALL_SHORTCUT 的安装授权状态。
 */
object ShortcutPermission {

    const val PERMISSION_INSTALL_SHORTCUT = "com.android.launcher.permission.INSTALL_SHORTCUT"
    private const val MIUI_OP_ADD_SHORTCUT = 10017
    private const val MIUI_PERM_EDITOR_ACTION = "miui.intent.action.APP_PERM_EDITOR"
    private const val MIUI_PERM_EDITOR_PACKAGE = "com.miui.securitycenter"
    private const val MIUI_PERM_EDITOR_CLASS = "com.miui.permcenter.permissions.PermissionsEditorActivity"

    private const val HIDDEN_API_CHECK_OP =
        "Landroid/app/AppOpsManager;->checkOpNoThrow(IILjava/lang/String;)I"

    /** 是否小米 MIUI / HyperOS。 */
    fun isMiui(): Boolean = runCatching {
        val prop = Class.forName("android.os.SystemProperties")
            .getMethod("get", String::class.java)
            .invoke(null, "ro.miui.ui.version.name") as? String
        prop != null && prop.isNotBlank()
    }.getOrDefault(false)

    /** 桌面快捷方式权限是否已授权。 */
    fun isGranted(context: Context): Boolean {
        if (isMiui()) {
            val mode = queryMiuiOpMode(context)
            if (mode != null) return mode == AppOpsManager.MODE_ALLOWED
        }
        return context.checkSelfPermission(PERMISSION_INSTALL_SHORTCUT) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** 当前是否仍有可用的系统权限申请条件（MIUI 上以 AppOps 10017 为准）。 */
    fun canRequestRuntime(context: Context): Boolean = !isMiui()

    private fun queryMiuiOpMode(context: Context): Int? = runCatching {
        HiddenApiBypass.addHiddenApiExemptions(HIDDEN_API_CHECK_OP)
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return@runCatching null
        val method = AppOpsManager::class.java.getDeclaredMethod(
            "checkOpNoThrow",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            String::class.java,
        )
        method.isAccessible = true
        method.invoke(
            appOps,
            MIUI_OP_ADD_SHORTCUT,
            context.applicationInfo.uid,
            context.packageName,
        ) as? Int
    }.getOrNull()

    /** 打开系统应用详情页（所有 ROM 通用）。 */
    fun openAppDetails(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /**
     * 打开 MIUI / HyperOS 的权限编辑页（可开启「桌面快捷方式」）。
     * 打不开时回退到系统应用详情页。
     */
    fun openPermissionEditor(context: Context) {
        if (isMiui()) {
            val ok = runCatching {
                context.startActivity(
                    Intent(MIUI_PERM_EDITOR_ACTION)
                        .setComponent(ComponentName(MIUI_PERM_EDITOR_PACKAGE, MIUI_PERM_EDITOR_CLASS))
                        .putExtra("extra_pkgname", context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
            if (ok) return
        }
        openAppDetails(context)
    }
}
