package io.github.xinya28.Nh.feature.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.xinya28.Nh.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection

/** 更新包下载状态。 */
sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Running(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateDownloadState
    data class Done(val apkPath: String) : UpdateDownloadState
    data class Failed(
        val message: String? = null,
        val verifyError: VerifyError? = null,
    ) : UpdateDownloadState
}

/** 更新功能的可观察 UI 状态。 */
data class UpdateUiState(
    val channel: UpdateChannel = UpdateChannel.Stable,
    val mode: UpdateMode = UpdateMode.Prompt,
    val initialized: Boolean = false,
    val checking: Boolean = false,
    val checkedOnce: Boolean = false,
    /** 最近一次检查发现的可更新版本（null 表示没有可用更新）。 */
    val latest: UpdateRelease? = null,
    val upToDate: Boolean = false,
    /** 检查失败原因（网络 / HTTP 错误等）。 */
    val errorMessage: String? = null,
    val dialogVisible: Boolean = false,
    val download: UpdateDownloadState = UpdateDownloadState.Idle,
    /** 需要用户到系统设置允许「安装未知应用」。 */
    val installPermissionNeeded: Boolean = false,
    /** 调起系统安装器失败的异常信息。 */
    val installError: String? = null,
)

/**
 * 应用内更新总控（进程级单例）：
 * - 启动静默检查（6 小时节流，禁用时不查）；
 * - 手动检查；
 * - 按更新方式（自动下载安装 / 仅提示）驱动弹窗与下载；
 * - 下载走直连 + 多镜像回退，完成后校验包名 / 版本 / 签名再调起系统安装器。
 */
object UpdateController {
    private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 15_000

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var prefsRef: UpdatePrefs? = null
    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    var state by mutableStateOf(UpdateUiState())
        private set

    private fun prefs(context: Context): UpdatePrefs =
        prefsRef ?: UpdatePrefs(context.applicationContext).also { prefsRef = it }

    /** 首次进入时从 SharedPreferences 同步通道与更新方式到可观察状态。 */
    fun ensureInit(context: Context) {
        if (state.initialized) return
        val app = context.applicationContext
        val p = prefs(app)
        // 上次残留的安装包没有对应的版本信息，直接清理，避免占用缓存。
        UpdateInstaller.clearApk(app)
        state = state.copy(
            channel = p.channel,
            mode = p.mode,
            initialized = true,
        )
    }

    fun setChannel(context: Context, channel: UpdateChannel) {
        val app = context.applicationContext
        ensureInit(app)
        if (state.channel == channel) return
        prefs(app).channel = channel
        checkJob?.cancel()
        checkJob = null
        cancelDownloadInternal(app)
        state = state.copy(
            channel = channel,
            checking = false,
            latest = null,
            upToDate = false,
            errorMessage = null,
            dialogVisible = false,
            download = UpdateDownloadState.Idle,
            installPermissionNeeded = false,
            installError = null,
        )
    }

    fun setMode(context: Context, mode: UpdateMode) {
        val app = context.applicationContext
        ensureInit(app)
        if (state.mode == mode) return
        prefs(app).mode = mode
        if (mode == UpdateMode.Off) {
            checkJob?.cancel()
            checkJob = null
            cancelDownloadInternal(app)
            state = state.copy(
                mode = mode,
                checking = false,
                latest = null,
                upToDate = false,
                errorMessage = null,
                dialogVisible = false,
                download = UpdateDownloadState.Idle,
                installPermissionNeeded = false,
                installError = null,
            )
        } else {
            state = state.copy(mode = mode)
        }
    }

    /** 启动后静默检查一次：禁用时跳过，6 小时内不重复自动检查，无更新或失败不打扰用户。 */
    fun autoCheckOnStart(context: Context) {
        val app = context.applicationContext
        ensureInit(app)
        if (state.mode == UpdateMode.Off) return
        if (state.checking) return
        val p = prefs(app)
        val now = System.currentTimeMillis()
        val last = p.lastAutoCheckAt
        if (last in 1L..now && now - last < AUTO_CHECK_INTERVAL_MS) return
        // 先记时间戳再请求：避免快速重启反复请求触发 GitHub 未认证限流（60 次/小时）。
        p.lastAutoCheckAt = now
        runCheck(app, auto = true)
    }

    /** 用户主动点击「检查更新」。 */
    fun manualCheck(context: Context) {
        val app = context.applicationContext
        ensureInit(app)
        if (state.mode == UpdateMode.Off) return
        if (state.checking) return
        val current = state.latest
        val dl = state.download
        // 已有下载中或已下载完成的版本：直接重新展示弹窗，不重复请求网络。
        if (current != null && (dl is UpdateDownloadState.Running || dl is UpdateDownloadState.Done)) {
            state = state.copy(dialogVisible = true)
            return
        }
        runCheck(app, auto = false)
    }

    fun showDialog() {
        if (state.latest != null) state = state.copy(dialogVisible = true)
    }

    /** 收起弹窗：下载任务不受影响，可在通知或更新页重新打开。 */
    fun dismissDialog() {
        if (state.dialogVisible) state = state.copy(dialogVisible = false)
    }

    /** 跳过当前版本：记录 ignoredVersionCode，启动自动检查不再提示该版本。 */
    fun skipVersion(context: Context) {
        val app = context.applicationContext
        ensureInit(app)
        val rel = state.latest ?: return
        prefs(app).ignoredVersionCode = rel.versionCode
        cancelDownloadInternal(app)
        state = state.copy(
            latest = null,
            upToDate = true,
            dialogVisible = false,
            errorMessage = null,
            download = UpdateDownloadState.Idle,
            installPermissionNeeded = false,
            installError = null,
        )
    }

    /** 开始下载当前发现的新版本（按候选地址直连 + 多镜像依次尝试，完成后校验 APK）。 */
    fun startDownload(context: Context) {
        val app = context.applicationContext
        ensureInit(app)
        val rel = state.latest ?: return
        if (state.download is UpdateDownloadState.Running) return
        downloadJob?.cancel()
        UpdateInstaller.clearApk(app)
        state = state.copy(
            dialogVisible = true,
            download = UpdateDownloadState.Running(0f, 0L, rel.asset.size),
            installPermissionNeeded = false,
            installError = null,
        )
        downloadJob = scope.launch {
            val outcome = try {
                withContext(Dispatchers.IO) { downloadAndPrepare(app, rel) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DownloadOutcome.Failed(e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName)
            }
            if (state.latest?.versionCode != rel.versionCode) return@launch
            when (outcome) {
                is DownloadOutcome.Done -> {
                    state = state.copy(download = UpdateDownloadState.Done(outcome.apkPath))
                    if (state.mode == UpdateMode.Auto) installDownloaded(app)
                }
                is DownloadOutcome.VerifyFailed -> {
                    UpdateInstaller.clearApk(app)
                    state = state.copy(download = UpdateDownloadState.Failed(verifyError = outcome.error))
                }
                is DownloadOutcome.Failed -> {
                    UpdateInstaller.clearApk(app)
                    state = state.copy(download = UpdateDownloadState.Failed(message = outcome.message))
                }
            }
        }
    }

    /** 取消下载并删除临时安装包。 */
    fun cancelDownload(context: Context) {
        val app = context.applicationContext
        downloadJob?.cancel()
        downloadJob = null
        UpdateInstaller.clearApk(app)
        if (state.download !is UpdateDownloadState.Idle) {
            state = state.copy(download = UpdateDownloadState.Idle)
        }
    }

    /** 调起系统安装器；未授权「安装未知应用」时跳转系统授权页并标记状态。 */
    fun installDownloaded(context: Context) {
        val app = context.applicationContext
        ensureInit(app)
        val apkPath = (state.download as? UpdateDownloadState.Done)?.apkPath ?: return
        val apk = File(apkPath)
        if (!apk.isFile) {
            state = state.copy(download = UpdateDownloadState.Idle, installError = null)
            return
        }
        if (!UpdateInstaller.canInstall(app)) {
            state = state.copy(installPermissionNeeded = true, installError = null)
            UpdateInstaller.openInstallPermissionSettings(app)
            return
        }
        val result = UpdateInstaller.launchInstaller(app, apk)
        val err = result.exceptionOrNull()
        state = if (err == null) {
            state.copy(installPermissionNeeded = false, installError = null)
        } else {
            state.copy(installError = err.message?.takeIf { it.isNotBlank() } ?: err.javaClass.simpleName)
        }
    }

    /** 从系统授权页返回时刷新「安装未知应用」权限状态。 */
    fun refreshInstallPermission(context: Context) {
        if (!state.installPermissionNeeded) return
        if (UpdateInstaller.canInstall(context)) {
            state = state.copy(installPermissionNeeded = false)
        }
    }

    /** 浏览器打开发布页（当前发现版本的 release 页，否则仓库 Releases 列表）。 */
    fun openReleasePage(context: Context) {
        val url = state.latest?.releaseUrl ?: UpdateChecker.releasesPageUrl()
        runCatching {
            context.applicationContext.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun cancelDownloadInternal(context: Context) {
        downloadJob?.cancel()
        downloadJob = null
        UpdateInstaller.clearApk(context)
    }

    private fun runCheck(context: Context, auto: Boolean) {
        val app = context.applicationContext
        checkJob?.cancel()
        val channel = state.channel
        state = state.copy(checking = true, errorMessage = null)
        checkJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    UpdateChecker.check(app, channel)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    UpdateCheckResult.Failed(e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName)
                }
            }
            if (state.channel != channel) return@launch
            val p = prefs(app)
            when (result) {
                is UpdateCheckResult.UpToDate -> {
                    cancelDownloadInternal(app)
                    state = state.copy(
                        checking = false,
                        checkedOnce = true,
                        latest = null,
                        upToDate = true,
                        errorMessage = null,
                        dialogVisible = false,
                        download = UpdateDownloadState.Idle,
                        installPermissionNeeded = false,
                        installError = null,
                    )
                }

                is UpdateCheckResult.Available -> {
                    val rel = result.release
                    val ignored = rel.versionCode == p.ignoredVersionCode
                    if (rel.versionCode <= BuildConfig.VERSION_CODE || (auto && ignored)) {
                        // 没有更新，或启动自动检查时遇到用户已跳过的版本：静默视为已是最新。
                        cancelDownloadInternal(app)
                        state = state.copy(
                            checking = false,
                            checkedOnce = true,
                            latest = null,
                            upToDate = true,
                            errorMessage = null,
                            dialogVisible = false,
                            download = UpdateDownloadState.Idle,
                            installPermissionNeeded = false,
                            installError = null,
                        )
                    } else {
                        // 用户手动检查时重新展示此前跳过的版本。
                        if (!auto && ignored) p.ignoredVersionCode = 0
                        val sameRelease = state.latest?.versionCode == rel.versionCode
                        if (!sameRelease) {
                            cancelDownloadInternal(app)
                            state = state.copy(
                                checking = false,
                                checkedOnce = true,
                                latest = rel,
                                upToDate = false,
                                errorMessage = null,
                                dialogVisible = true,
                                download = UpdateDownloadState.Idle,
                                installPermissionNeeded = false,
                                installError = null,
                            )
                        } else {
                            val dl = state.download
                            state = state.copy(
                                checking = false,
                                checkedOnce = true,
                                latest = rel,
                                upToDate = false,
                                errorMessage = null,
                                dialogVisible = true,
                                // 手动复查同一版本时清掉上次失败状态，重新给出下载按钮。
                                download = if (!auto && dl is UpdateDownloadState.Failed) UpdateDownloadState.Idle else dl,
                                installPermissionNeeded = if (!auto) false else state.installPermissionNeeded,
                                installError = if (!auto) null else state.installError,
                            )
                        }
                        if (state.mode == UpdateMode.Auto) {
                            val dl = state.download
                            if (dl !is UpdateDownloadState.Running && dl !is UpdateDownloadState.Done) {
                                startDownload(app)
                            }
                        }
                    }
                }

                is UpdateCheckResult.Failed -> {
                    // 启动静默检查失败不打扰用户：保持「尚未检查」状态，等用户手动检查再显示错误。
                    state = if (auto) {
                        state.copy(checking = false)
                    } else {
                        state.copy(
                            checking = false,
                            checkedOnce = true,
                            errorMessage = result.message,
                            upToDate = false,
                        )
                    }
                }
            }
        }
    }

    private sealed interface DownloadOutcome {
        data class Done(val apkPath: String) : DownloadOutcome
        data class VerifyFailed(val error: VerifyError) : DownloadOutcome
        data class Failed(val message: String?) : DownloadOutcome
    }

    /** 在 IO 线程依次尝试直连与镜像下载，成功后做 APK 包名 / 版本 / 签名校验。 */
    private suspend fun downloadAndPrepare(app: Context, rel: UpdateRelease): DownloadOutcome {
        val apk = UpdateInstaller.apkFile(app)
        var lastError: String? = null
        for (url in UpdateChecker.downloadUrlCandidates(rel.asset.downloadUrl)) {
            if (!currentCoroutineContext().isActive) throw CancellationException()
            var conn: HttpURLConnection? = null
            try {
                conn = UpdateChecker.openHttp(app, url, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS)
                val code = conn.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    lastError = "HTTP $code"
                    continue
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: rel.asset.size
                var downloaded = 0L
                var lastUiAt = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(apk).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            if (!currentCoroutineContext().isActive) throw CancellationException()
                            out.write(buf, 0, n)
                            downloaded += n
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastUiAt >= 120L || (total > 0L && downloaded >= total)) {
                                lastUiAt = now
                                val progress = if (total > 0L) {
                                    (downloaded.toFloat() / total).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                updateProgress(rel.versionCode, progress, downloaded, total)
                            }
                        }
                    }
                }
                if (rel.asset.size > 0L && apk.length() != rel.asset.size) {
                    lastError = "size mismatch"
                    apk.delete()
                    continue
                }
                return when (val err = UpdateInstaller.verifyApk(app, apk, rel.versionCode)) {
                    null -> DownloadOutcome.Done(apk.absolutePath)
                    else -> {
                        apk.delete()
                        DownloadOutcome.VerifyFailed(err)
                    }
                }
            } catch (e: CancellationException) {
                apk.delete()
                throw e
            } catch (e: Exception) {
                lastError = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                apk.delete()
            } finally {
                conn?.disconnect()
            }
        }
        return DownloadOutcome.Failed(lastError)
    }

    private suspend fun updateProgress(
        versionCode: Int,
        progress: Float,
        downloaded: Long,
        total: Long,
    ) {
        withContext(Dispatchers.Main) {
            if (state.latest?.versionCode != versionCode) return@withContext
            if (state.download !is UpdateDownloadState.Running) return@withContext
            state = state.copy(
                download = UpdateDownloadState.Running(progress, downloaded, total),
            )
        }
    }
}
