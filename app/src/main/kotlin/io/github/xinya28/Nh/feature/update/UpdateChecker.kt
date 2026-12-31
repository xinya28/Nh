package io.github.xinya28.Nh.feature.update

import android.content.Context
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.net.DirectHttpClient
import io.github.xinya28.Nh.net.DirectNetwork
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 某个 Release 中可下载的 APK 资产。 */
data class UpdateAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long,
)

/** 通过通道筛选、并已匹配本机 ABI / 构建类型的目标版本。 */
data class UpdateRelease(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val prerelease: Boolean,
    val notes: String,
    val releaseUrl: String,
    val asset: UpdateAsset,
)

sealed interface UpdateCheckResult {
    /** 当前通道内没有比本机更新的版本（含通道内尚无任何 Release 的情况）。 */
    data object UpToDate : UpdateCheckResult

    data class Available(val release: UpdateRelease) : UpdateCheckResult

    data class Failed(val message: String) : UpdateCheckResult
}

/**
 * 更新检查与下载地址解析：
 * - 更新源为 GitHub Releases（公开 API，无需登录），依次尝试直连与多个镜像前缀，规避国内裸连失败；
 * - 按通道筛选候选（stable 只要正式版，beta 含 prerelease 与正式版），取 versionCode 最高者；
 * - 按本机 ABI（BuildConfig.FLAVOR）、debug/release 构建类型挑选对应 APK 资产。
 */
object UpdateChecker {
    private const val REPO = "xinya28/Nh"
    private const val RELEASES_API = "https://api.github.com/repos/$REPO/releases?per_page=40"
    private const val RELEASES_PAGE = "https://github.com/$REPO/releases"

    /** GitHub 镜像前缀（直接拼在完整原 URL 前面）；国内直连失败时按顺序回退。 */
    private val MIRROR_PREFIXES = listOf(
        "https://gh-proxy.org/",
        "https://gh-proxy.com/",
        "https://ghfast.top/",
        "https://ghproxy.net/",
    )

    /** API 源候选顺序：直连优先，其次各镜像；任一成功即返回。 */
    val apiCandidates: List<String> = listOf(RELEASES_API) + MIRROR_PREFIXES.map { it + RELEASES_API }

    /** 发布页（浏览器打开）。 */
    fun releasesPageUrl(): String = RELEASES_PAGE

    /** 资产文件名形如 Nh_<versionCode>_android_<abi>[_release|_debug].apk。 */
    private val ASSET_REGEX =
        Regex("^Nh_(\\d+)_android_(.+?)(?:_(release|debug))?\\.apk$")

    private data class ParsedAsset(
        val versionCode: Int,
        val abi: String,
        val variant: String?,
        val asset: UpdateAsset,
    )

    private fun isPreRelease(tagName: String, prerelease: Boolean): Boolean =
        prerelease || tagName.contains("-")

    private fun deviceAbi(): String =
        if (BuildConfig.FLAVOR.contains("32")) "armeabi-v7a" else "arm64-v8a"

    /**
     * 同步检查更新（调用方切到 IO 线程）。依次尝试 API 源，全部失败才返回 [UpdateCheckResult.Failed]。
     */
    fun check(context: Context, channel: UpdateChannel): UpdateCheckResult {
        var lastError: String? = null
        for (url in apiCandidates) {
            try {
                val body = fetchText(context, url)
                return parseReleases(body, channel)
            } catch (e: Exception) {
                lastError = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            }
        }
        return UpdateCheckResult.Failed(lastError ?: "network unavailable")
    }

    /** 解析 GitHub Releases JSON（数组），按通道与本机环境选出可更新版本。 */
    internal fun parseReleases(json: String, channel: UpdateChannel): UpdateCheckResult {
        val arr = JSONArray(json)
        data class Candidate(val versionCode: Int, val release: UpdateRelease)

        val candidates = mutableListOf<Candidate>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optBoolean("draft", false)) continue
            val tag = o.optString("tag_name")
            val prerelease = isPreRelease(tag, o.optBoolean("prerelease", false))
            // 稳定版通道跳过预发布；beta 通道两者都收，按 versionCode 决出最新。
            if (channel == UpdateChannel.Stable && prerelease) continue

            val rawAssets = o.optJSONArray("assets") ?: continue
            val parsed = mutableListOf<ParsedAsset>()
            for (j in 0 until rawAssets.length()) {
                val a = rawAssets.optJSONObject(j) ?: continue
                val name = a.optString("name")
                val m = ASSET_REGEX.matchEntire(name) ?: continue
                parsed += ParsedAsset(
                    versionCode = m.groupValues[1].toIntOrNull() ?: continue,
                    abi = m.groupValues[2],
                    variant = m.groupValues[3].takeIf { it.isNotEmpty() },
                    asset = UpdateAsset(
                        name = name,
                        downloadUrl = a.optString("browser_download_url"),
                        size = a.optLong("size", 0L),
                    ),
                )
            }
            if (parsed.isEmpty()) continue

            val code = parsed.maxOf { it.versionCode }
            val abi = deviceAbi()
            val sameAbi = parsed.filter { it.abi == abi && it.versionCode == code }
            // debug 包只认 _debug 资产；release 包优先 _release，正式 Release 为无后缀资产。
            val selected = if (BuildConfig.DEBUG) {
                sameAbi.firstOrNull { it.variant == "debug" }
            } else {
                sameAbi.firstOrNull { it.variant == "release" }
                    ?: sameAbi.firstOrNull { it.variant == null }
            } ?: continue
            if (selected.asset.downloadUrl.isBlank()) continue

            val versionName = parseVersionName(tag, o.optString("name"), code)
            val release = UpdateRelease(
                versionCode = code,
                versionName = versionName,
                tagName = tag,
                prerelease = prerelease,
                notes = cleanNotes(o.optString("body")),
                releaseUrl = o.optString("html_url").ifBlank { RELEASES_PAGE },
                asset = selected.asset,
            )
            candidates += Candidate(code, release)
        }

        val best = candidates.maxByOrNull { it.versionCode } ?: return UpdateCheckResult.UpToDate
        return if (best.versionCode > BuildConfig.VERSION_CODE) {
            UpdateCheckResult.Available(best.release)
        } else {
            UpdateCheckResult.UpToDate
        }
    }

    /** 版本名优先取 tag（v0.6.6-pre-dev → 0.6.6），取不到时退回 release name（0.6.6-18 → 0.6.6）。 */
    private fun parseVersionName(tag: String, name: String, versionCode: Int): String {
        Regex("^v?(\\d+(?:\\.\\d+)+)").find(tag)?.groupValues?.get(1)?.let { return it }
        Regex("^(\\d+(?:\\.\\d+)+)").find(name)?.groupValues?.get(1)?.let { return it }
        return versionCode.toString()
    }

    /**
     * 清理 Release 正文：
     * - 去掉 GitHub 顶部的 `> [!caution]` 引用警告块（弹窗自行显示通道标签）；
     * - 截断「校验和与下载链接」及之后的大段表格，完整内容可点「打开发布页」查看。
     */
    internal fun cleanNotes(body: String): String {
        val text = body.replace("\r\n", "\n").replace('\r', '\n')
        if (text.isBlank()) return ""
        val lines = text.split('\n')
        var start = 0
        while (start < lines.size && (lines[start].isBlank() || lines[start].trimStart().startsWith(">"))) {
            start++
        }
        var end = lines.size
        for (i in start until lines.size) {
            if (lines[i].trimStart().startsWith("## 校验和")) {
                end = i
                break
            }
        }
        val kept = lines.subList(start, end).toMutableList()
        while (kept.isNotEmpty()) {
            val last = kept.last().trim()
            if (last.isEmpty() || last == "---") kept.removeAt(kept.lastIndex) else break
        }
        return kept.joinToString("\n").trim()
    }

    /**
     * 下载候选地址：直连资产 URL + 各镜像前缀版本，按顺序尝试直到成功。
     * 例：https://gh-proxy.org/https://github.com/xinya28/Nh/releases/download/...
     */
    fun downloadUrlCandidates(assetUrl: String): List<String> =
        (listOf(assetUrl) + MIRROR_PREFIXES.map { it + assetUrl }).distinct()

    /**
     * 打开 HTTP 连接：优先绑定非 VPN 直连网络（避免走校园 VPN 隧道，并可绕开系统代理），
     * 拿不到直连网络时回退系统默认连接。
     */
    internal fun openHttp(
        context: Context,
        url: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): HttpURLConnection {
        val conn: HttpURLConnection = try {
            val direct = DirectNetwork(context.applicationContext)
            val network = direct.selectDirectNetwork()
                ?: if (direct.isVpnActive()) null else direct.requireDirectNetwork()
            DirectHttpClient(network, connectTimeoutMs, readTimeoutMs).newUrlConnection(URL(url))
        } catch (_: Exception) {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = true
            }
        }
        conn.setRequestProperty("User-Agent", "Nh/${BuildConfig.VERSION_NAME} (Android)")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        return conn
    }

    private fun fetchText(context: Context, url: String): String {
        val conn = openHttp(context, url, connectTimeoutMs = 6000, readTimeoutMs = 10000)
        try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
