package io.github.xinya28.Nh.debug

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.StringRes
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * 应用内统一日志：按设置的日志等级过滤，写入环形缓冲（调试页实时查看）与本地滚动文件，
 * 支持导出/分享/清空。API 与 android.util.Log 保持同名同签名，便于调用点直接切换。
 */
object AppLogger {
    enum class Level(val key: String, @StringRes private val labelRes: Int, val priority: Int) {
        VERBOSE("verbose", R.string.dbg_level_verbose, 2),
        DEBUG("debug", R.string.dbg_level_debug, 3),
        INFO("info", R.string.dbg_level_info, 4),
        WARN("warn", R.string.dbg_level_warn, 5),
        ERROR("error", R.string.dbg_level_error, 6),
        OFF("off", R.string.dbg_level_off, 7);

        val label: String
            get() = AppStrings.get(labelRes).ifEmpty { key.replaceFirstChar { it.uppercase(Locale.getDefault()) } }

        companion object {
            fun fromKey(key: String?): Level =
                entries.firstOrNull { it.key == key } ?: INFO
        }
    }

    data class Entry(
        val timeMillis: Long,
        val level: Level,
        val tag: String,
        val message: String,
    )

    private const val PREFS_NAME = "debug_prefs"
    private const val KEY_LEVEL = "log_level"
    private const val MAX_BUFFER = 600
    private const val MAX_FILE_BYTES = 512L * 1024L
    private const val LOG_DIR = "logs"
    private const val LOG_FILE = "nnuhelper.log"

    private val lock = Any()
    private val buffer = ArrayDeque<Entry>(MAX_BUFFER)
    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    @Volatile
    private var level: Level = Level.INFO

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var configured = false

    @Volatile
    private var levelRevision = 0L

    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "NNUHelper-LogIo").apply { isDaemon = true }
    }
    private val timeFormat = ThreadLocal.withInitial { SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.getDefault()) }

    /** 待批量落盘的日志队列：格式化与写文件都放到 IO 线程，避免每条日志 open/close 一次文件。 */
    private val pendingEntries = ArrayDeque<Entry>()

    private val queueLock = Any()

    private val writeLock = Any()

    private var drainScheduled = false

    @Synchronized
    fun configure(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (!configured) {
            configured = true
            // 日志等级读取延后到 IO 线程，避免冷启动主线程同步读 SharedPreferences；默认先 INFO。
            val revision = levelRevision
            ioExecutor.execute {
                runCatching {
                    val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val loaded = Level.fromKey(prefs.getString(KEY_LEVEL, Level.INFO.key))
                    if (levelRevision == revision) level = loaded
                }
            }
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val detail = buildString {
                        append("FATAL uncaught in ${thread.name}\n")
                        append(throwable.stackTraceToString())
                    }
                    writeFileBlocking(Level.ERROR, "Crash", detail)
                }
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    fun currentLevel(): Level = level

    fun setLevel(context: Context, newLevel: Level) {
        levelRevision++
        level = newLevel
        appContext = context.applicationContext
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LEVEL, newLevel.key).apply()
        if (newLevel != Level.OFF) {
            i("Debug", "日志等级已切换为 ${newLevel.label}(${newLevel.key})")
        }
    }

    fun v(tag: String, msg: String, tr: Throwable? = null): Int = log(Level.VERBOSE, tag, msg, tr)

    fun d(tag: String, msg: String, tr: Throwable? = null): Int = log(Level.DEBUG, tag, msg, tr)

    fun i(tag: String, msg: String, tr: Throwable? = null): Int = log(Level.INFO, tag, msg, tr)

    fun w(tag: String, msg: String, tr: Throwable? = null): Int = log(Level.WARN, tag, msg, tr)

    fun e(tag: String, msg: String, tr: Throwable? = null): Int = log(Level.ERROR, tag, msg, tr)

    private fun log(level: Level, tag: String, msg: String, tr: Throwable? = null): Int {
        val androidPriority = when (level) {
            Level.VERBOSE -> android.util.Log.VERBOSE
            Level.DEBUG -> android.util.Log.DEBUG
            Level.INFO -> android.util.Log.INFO
            Level.WARN -> android.util.Log.WARN
            Level.ERROR -> android.util.Log.ERROR
            Level.OFF -> android.util.Log.INFO
        }
        if (level.priority < this.level.priority || this.level == Level.OFF) return 0
        val raw = if (tr != null) "$msg\n${tr.stackTraceToString()}" else msg
        val text = LogRedactor.redact(raw)
        // logcat 只输出脱敏文本；release 仅保留 WARN 及以上，降低敏感日志外泄面。
        if (level != Level.OFF && (BuildConfig.DEBUG || level.priority >= Level.WARN.priority)) {
            runCatching { android.util.Log.println(androidPriority, tag, text) }
        }
        val entry = Entry(System.currentTimeMillis(), level, tag, text)
        synchronized(lock) {
            if (buffer.size >= MAX_BUFFER) buffer.removeFirst()
            buffer.addLast(entry)
            // 没有调试页订阅时不复制 600 条快照，也不触发 StateFlow 发射，降低常规日志开销。
            if (_entries.subscriptionCount.value > 0) {
                _entries.value = buffer.toList()
            }
        }
        val ctx = appContext
        if (ctx != null) {
            enqueueFileEntry(ctx, entry)
        }
        return text.length
    }

    /** 调试页开始收集前调用：把缓冲里累积的日志一次性同步到 [entries]。 */
    fun syncEntries() {
        val snapshot = synchronized(lock) { buffer.toList() }
        _entries.value = snapshot
    }

    private fun logDir(ctx: Context): File = File(ctx.filesDir, LOG_DIR).apply { if (!exists()) mkdirs() }

    fun logFile(ctx: Context): File = File(logDir(ctx), LOG_FILE)

    private fun enqueueFileEntry(ctx: Context, entry: Entry) {
        val schedule = synchronized(queueLock) {
            pendingEntries.addLast(entry)
            if (drainScheduled) {
                false
            } else {
                drainScheduled = true
                true
            }
        }
        if (schedule) {
            ioExecutor.execute { drainPendingEntries(ctx.applicationContext) }
        }
    }

    /** 在单线程 IO 执行器里批量写日志，合并多条日志为一次文件打开与滚动检查。 */
    private fun drainPendingEntries(ctx: Context) {
        while (true) {
            val batch = synchronized(queueLock) {
                if (pendingEntries.isEmpty()) {
                    drainScheduled = false
                    return
                }
                val out = pendingEntries.toList()
                pendingEntries.clear()
                out
            }
            runCatching { writeLines(ctx, batch.map { formatEntry(it) }) }
        }
    }

    private fun writeLines(ctx: Context, lines: List<String>) {
        if (lines.isEmpty()) return
        synchronized(writeLock) { writeLinesLocked(ctx, lines) }
    }

    private fun writeFileBlocking(level: Level, tag: String, msg: String) {
        val ctx = appContext ?: return
        val safeMsg = LogRedactor.redact(msg)
        val crashEntry = Entry(System.currentTimeMillis(), level, tag, safeMsg)
        synchronized(writeLock) {
            runCatching {
                // 崩溃日志写入前先合并队列里尚未落盘的普通日志，保证顺序且不丢日志。
                val pending = synchronized(queueLock) {
                    val out = pendingEntries.toList()
                    pendingEntries.clear()
                    out
                }
                writeLinesLocked(ctx, (pending + crashEntry).map { formatEntry(it) })
            }
        }
    }

    private fun writeLinesLocked(ctx: Context, lines: List<String>) {
        if (lines.isEmpty()) return
        val file = logFile(ctx)
        if (file.exists() && file.length() > MAX_FILE_BYTES) {
            val old = File(file.parentFile, "$LOG_FILE.1")
            if (old.exists()) old.delete()
            file.renameTo(old)
        }
        file.appendText(lines.joinToString("\n", postfix = "\n"))
    }

    private fun formatEntry(e: Entry): String =
        "${timeFormat.get()!!.format(Date(e.timeMillis))} ${e.level.name.first()}/${e.tag}: ${e.message}"

    fun snapshotText(limit: Int = 300): String = synchronized(lock) {
        buffer.toList().takeLast(limit).joinToString("\n") { formatEntry(it) }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
        }
        synchronized(queueLock) { pendingEntries.clear() }
        runCatching {
            val dir = logDir(context.applicationContext)
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    /** 生成可分享/导出的完整日志文本（设备信息 + 应用状态 + 内部日志，不含密钥与账号明文）。 */
    fun buildExportText(context: Context): String {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences("campus_helper_prefs", Context.MODE_PRIVATE)
        val content = StringBuilder()
        content.appendLine(str(app, R.string.dbg_export_header))
        content.appendLine(str(app, R.string.dbg_export_generated_at, SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.getDefault()).format(Date())))
        content.appendLine(str(app, R.string.dbg_export_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, BuildConfig.BUILD_TYPE))
        content.appendLine(str(app, R.string.dbg_export_device, "${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"))
        content.appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString(",")}")
        content.appendLine(str(app, R.string.dbg_export_appearance, "${prefs.getString("appearance", "system")} | UI: ${prefs.getString("ui_style", "miuix")} | onboarded=${prefs.getBoolean("onboarded", false)}"))
        content.appendLine(str(app, R.string.dbg_export_log_level, "${level.label}(${level.key})"))
        content.appendLine(str(app, R.string.dbg_export_log_file, logFile(app).absolutePath))
        content.appendLine()
        content.appendLine(str(app, R.string.dbg_export_memory_logs, MAX_BUFFER))
        content.appendLine(snapshotText(MAX_BUFFER))
        val file = logFile(app)
        if (file.exists()) {
            content.appendLine()
            content.appendLine(str(app, R.string.dbg_export_file_logs))
            runCatching { file.readLines().takeLast(400).forEach { content.appendLine(it) } }
        }
        // 兜底再脱敏一次（幂等），确保导出/分享文件不出现明文敏感信息
        return LogRedactor.redact(content.toString())
    }

    /** 导出到系统「下载/NNUHelper」目录（Android 10+ 走 MediaStore，无需存储权限）。 */
    fun exportToDownloads(context: Context): String {
        val app = context.applicationContext
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())
        val fileName = "nnuhelper-log-$stamp.txt"
        val text = buildExportText(app)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NNUHelper")
            }
            val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                app.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                return str(app, R.string.dbg_export_location, fileName)
            }
        }
        val dir = File(app.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "NNUHelper").apply { mkdirs() }
        val out = File(dir, fileName)
        out.writeText(text)
        return out.absolutePath
    }

    /** 写入缓存目录供 FileProvider 分享。 */
    fun writeShareFile(context: Context): File {
        val app = context.applicationContext
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        // 清理历史分享导出文件，仅保留最近 2 份，避免日志副本在缓存长期堆积。
        runCatching {
            dir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("nnuhelper-log-") }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(2)
                ?.forEach { it.delete() }
        }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())
        val out = File(dir, "nnuhelper-log-$stamp.txt")
        out.writeText(buildExportText(app))
        return out
    }

    fun describeThrowable(t: Throwable): String {
        val sw = StringWriter()
        t.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    private fun str(context: Context, @StringRes id: Int, vararg args: Any): String =
        AppStrings.get(id, *args).ifEmpty { context.getString(id, *args) }
}
