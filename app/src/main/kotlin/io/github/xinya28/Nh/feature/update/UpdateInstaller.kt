package io.github.xinya28.Nh.feature.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest

/** APK 校验失败原因（界面按枚举映射本地化文案）。 */
enum class VerifyError {
    MISSING_FILE,
    UNPARSEABLE,
    PACKAGE_MISMATCH,
    VERSION_MISMATCH,
    SIGNATURE_UNREADABLE,
    SIGNATURE_MISMATCH,
}

/** 更新包下载缓存、校验与系统安装器调起。 */
object UpdateInstaller {
    private const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".fileprovider"
    private const val APK_MIME = "application/vnd.android.package-archive"

    /** 下载目录：cacheDir/updates（FileProvider 的 updates 路径）。 */
    fun updateDir(context: Context): File =
        File(context.applicationContext.cacheDir, "updates").apply { mkdirs() }

    fun apkFile(context: Context): File = File(updateDir(context), "nh-update.apk")

    fun clearApk(context: Context) {
        runCatching {
            val f = apkFile(context)
            if (f.exists()) f.delete()
        }
    }

    /** 是否已允许「安装未知应用」。 */
    fun canInstall(context: Context): Boolean =
        context.applicationContext.packageManager.canRequestPackageInstalls()

    /** 引导到系统「安装未知应用」授权页；返回应用后需用户再次点击安装。 */
    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.applicationContext.startActivity(intent) }
    }

    /** 用 FileProvider 调起系统安装器（调用前需确认 [canInstall] 为 true）。 */
    fun launchInstaller(context: Context, apk: File): Result<Unit> = runCatching {
        val app = context.applicationContext
        val uri = FileProvider.getUriForFile(
            app,
            app.packageName + FILE_PROVIDER_AUTHORITY_SUFFIX,
            apk,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(intent)
    }

    /**
     * 校验已下载 APK：包名与当前应用一致、versionCode 与目标版本一致、
     * 签名证书 SHA-256 与当前已安装应用一致（防止镜像被篡改或下错包）。
     * 返回 null 表示校验通过。
     */
    fun verifyApk(context: Context, apk: File, expectedVersionCode: Int): VerifyError? {
        val app = context.applicationContext
        if (!apk.isFile || apk.length() <= 0L) return VerifyError.MISSING_FILE
        val pm = app.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = runCatching { pm.getPackageArchiveInfo(apk.absolutePath, flags) }.getOrNull()
            ?: return VerifyError.UNPARSEABLE
        if (archive.packageName != app.packageName) return VerifyError.PACKAGE_MISMATCH
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (code != expectedVersionCode.toLong()) return VerifyError.VERSION_MISMATCH

        val current = runCatching { pm.getPackageInfo(app.packageName, flags) }.getOrNull()
            ?: return VerifyError.SIGNATURE_UNREADABLE
        val installedDigests = signerDigests(current)
        val archiveDigests = signerDigests(archive)
        if (installedDigests.isEmpty() || archiveDigests.isEmpty()) {
            return VerifyError.SIGNATURE_UNREADABLE
        }
        if (installedDigests != archiveDigests) return VerifyError.SIGNATURE_MISMATCH
        return null
    }

    private fun signerDigests(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo ?: return emptySet()
            val signers = signing.apkContentsSigners
            if (signers != null && signers.isNotEmpty()) signers else signing.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        } ?: return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return signatures.filterNotNull().map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
