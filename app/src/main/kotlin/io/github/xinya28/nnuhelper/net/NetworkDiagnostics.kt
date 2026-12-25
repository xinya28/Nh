package io.github.xinya28.nnuhelper.net

import android.content.Context
import android.net.Network
import io.github.xinya28.nnuhelper.debug.AppLogger as Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.config.ApiFeature
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** 网络诊断结果：可直接用于设置页展示，同时整段写入 logcat。 */
data class NetworkDiagnosticReport(
    val directNetwork: DirectNetworkStatus?,
    val directError: String?,
    val directEgressIp: String?,
    val defaultEgressIp: String?,
    val directGetLevel: String,
    val defaultGetLevel: String,
    val defaultNetworkInfo: String,
    val bypassed: Boolean,
    val summary: String,
)

/** 校园直连轻量检测结果（VpnScreen 使用）。 */
data class DirectCheckResult(
    val directNetwork: DirectNetworkStatus?,
    val getLevel: String,
    val reachable: Boolean,
    val summary: String,
)

/** 校园 VPN 连接后检测结果：默认网络是否 VPN + 默认通道调 getLevel。 */
data class VpnCheckResult(
    val defaultNetwork: DirectNetworkStatus?,
    val vpnActive: Boolean,
    val getLevel: String,
    val reachable: Boolean,
    val summary: String,
)

/**
 * 「绕过 VPN 直连」诊断：对比 DirectNetwork 通道与默认（VPN）通道的出口 IP，
 * 并用签名请求调用 apppay getLevel 验证业务可达性。整个流程打印 logcat TAG=DirectNetDiag。
 */
object NetworkDiagnostics {
    const val TAG = "DirectNetDiag"

    /** 后台线程跑一次诊断（供 Activity/通知等无协程作用域入口使用），结果只写 logcat。 */
    fun runAsync(context: Context, onResult: ((NetworkDiagnosticReport?) -> Unit)? = null) {
        val appContext = context.applicationContext
        Thread(object : Runnable {
            override fun run() {
                val report = runCatching { kotlinx.coroutines.runBlocking { run(appContext) } }
                    .onFailure { Log.e(TAG, "diagnostics failed", it) }
                    .getOrNull()
                onResult?.invoke(report)
            }
        }, "DirectNetDiag").start()
    }
    private val IP_URLS = listOf(
        "https://api.ipify.org",
        "http://api.ipify.org",
        "https://ifconfig.me/ip",
        "https://myip.ipip.net",
    )
    private data class Probe(val url: String, val payload: String)

    /** 从「接口设置」解析电费探测目标；未配置时返回 null（不请求任何内置地址）。 */
    private fun probe(context: Context): Probe? {
        val cfg = ApiConfigStore.resolve(context.applicationContext, ApiFeature.ELECTRICITY)
        val e = cfg.electric
        if (!e.isConfigured()) return null
        val project = e.projects().firstOrNull()
        val item = e.itemNum.ifBlank { project?.itemNum.orEmpty() }
        val app = e.appNum.ifBlank { project?.appNum.orEmpty() }
        if (item.isBlank() || app.isBlank()) return null
        val url = e.baseUrl.trim().trimEnd('/') + "/" + e.levelPath.trim().trimStart('/')
        val payload = NnuApiSigner.getLevelPayload(
            itemNum = item,
            appNum = app,
            secret = e.signSecret,
            signMode = e.signMode,
            iLevel = 1,
        )
        return Probe(url, payload)
    }

    suspend fun run(context: Context, timeoutMs: Long = 5000): NetworkDiagnosticReport =
        withContext(Dispatchers.IO) {
            val direct = DirectNetwork(context)
            val directNet: Network?
            var directError: String? = null
            directNet = try {
                direct.awaitDirectNetwork(timeoutMs)
            } catch (e: DirectNetworkException) {
                directError = "${e.error}: ${e.message}"
                null
            }
            val status = directNet?.let { direct.describe(it) }
            Log.i(TAG, "directNetwork=${status ?: "NONE"} directError=$directError")
            if (status != null) {
                Log.i(
                    TAG,
                    "DIRECT_IFACE=${status.interfaceName} transport=${status.transport} " +
                        "validated=${status.validated} dns=${status.dnsServers} vpnProxyOnLink=${status.httpProxy}",
                )
            }

            // 默认网络（VPN 生效时为 tun0，且可能挂 HTTP 代理），用于对比。
            val defaultNet = direct.describeDefaultNetwork()
            Log.i(TAG, "defaultNetwork=${defaultNet ?: "NONE"}")

            val directEgress = if (directNet != null) {
                val client = DirectHttpClient(directNet, 6000, 6000)
                IP_URLS.firstNotNullOfOrNull { url ->
                    runCatching { client.get(url).body.trim().take(80) }
                        .onFailure { Log.w(TAG, "direct egress $url failed: ${it.message}") }
                        .getOrNull()
                }
            } else null
            val defaultEgress = IP_URLS.firstNotNullOfOrNull { url ->
                runCatching { defaultGet(url) }
                    .onFailure { Log.w(TAG, "default egress $url failed: ${it.message}") }
                    .getOrNull()
            }

            val probe = probe(context)
            Log.i(TAG, "getLevelPayload=${probe?.payload ?: "UNCONFIGURED"}")

            val directGetLevel = when {
                probe == null -> "SKIPPED (未配置电费接口)"
                directNet == null -> "SKIPPED ($directError)"
                else -> runCatching {
                    val r = DirectHttpClient(directNet, 8000, 8000).postJson(probe.url, probe.payload)
                    "HTTP ${r.code} ${r.body.take(300)}"
                }.getOrElse { "ERROR ${it.javaClass.simpleName}: ${it.message}" }
            }
            val defaultGetLevel = if (probe == null) "SKIPPED (未配置电费接口)" else runCatching {
                val r = defaultPostJson(probe.url, probe.payload)
                "HTTP ${r.first} ${r.second.take(300)}"
            }.getOrElse { "ERROR ${it.javaClass.simpleName}: ${it.message}" }

            val directOk = parseCodeOk(directGetLevel)
            val defaultOk = parseCodeOk(defaultGetLevel)
            val ipDiffers = directEgress != null && defaultEgress != null && directEgress != defaultEgress
            val ifaceIsNotTun = status?.interfaceName?.let { !it.startsWith("tun") } == true
            // 校园网可能屏蔽外网出口 IP 探测，此时以「绑定非 VPN 网络 + 业务接口直连成功 + 默认通道被拒绝」判定。
            val bypassed = directNet != null && ifaceIsNotTun && directOk && (ipDiffers || !defaultOk)

            val summary = buildString {
                append("直连网络=").append(status?.let { "${it.interfaceName}/${it.transport}" } ?: "无($directError)")
                append("；直连出口IP=").append(directEgress ?: "失败")
                append("；默认出口IP=").append(defaultEgress ?: "失败")
                append("；直连getLevel=").append(if (directOk) "code=1" else directGetLevel)
                append("；默认网络=").append(defaultNet?.let { "${it.interfaceName}/${it.transport}" } ?: "无")
                append("；默认getLevel=").append(if (defaultOk) "code=1" else defaultGetLevel)
                append("；绕过成功=").append(bypassed)
            }
            Log.i(TAG, "EGRESS direct=$directEgress default=$defaultEgress ipDiffers=$ipDiffers")
            Log.i(TAG, "GETLEVEL direct=$directGetLevel")
            Log.i(TAG, "GETLEVEL default=$defaultGetLevel")
            Log.i(TAG, "BYPASS_SUCCESS=$bypassed")
            Log.i(TAG, "REPORT $summary")

            NetworkDiagnosticReport(
                directNetwork = status,
                directError = directError,
                directEgressIp = directEgress,
                defaultEgressIp = defaultEgress,
                directGetLevel = directGetLevel,
                defaultGetLevel = defaultGetLevel,
                defaultNetworkInfo = defaultNet?.let { "${it.interfaceName}/${it.transport} validated=${it.validated}" } ?: "NONE",
                bypassed = bypassed,
                summary = summary,
            )
        }

    /** 轻量检测：非 VPN 直连网络是否可调通 getLevel（校园网可达）。 */
    suspend fun checkDirect(context: Context, timeoutMs: Long = 5000): DirectCheckResult =
        withContext(Dispatchers.IO) {
            val direct = DirectNetwork(context)
            val net = try {
                direct.awaitDirectNetwork(timeoutMs)
            } catch (e: DirectNetworkException) {
                return@withContext DirectCheckResult(
                    directNetwork = null,
                    getLevel = "ERROR ${e.error}: ${e.message}",
                    reachable = false,
                    summary = "无可用非 VPN 直连网络（${e.error}: ${e.message}）",
                )
            }
            val status = direct.describe(net)
            val probe = probe(context)
                ?: return@withContext DirectCheckResult(status, "SKIPPED (未配置电费接口)", false, "未配置电费接口")
            val getLevel = runCatching {
                val r = DirectHttpClient(net, 8000, 8000).postJson(probe.url, probe.payload)
                "HTTP ${r.code} ${r.body.take(300)}"
            }.getOrElse { "ERROR ${it.javaClass.simpleName}: ${it.message}" }
            val ok = parseCodeOk(getLevel)
            val summary = "直连=${status?.interfaceName ?: "?"}/${status?.transport ?: "?"}" +
                "；getLevel=${if (ok) "code=1（校园网可达）" else getLevel}"
            Log.i(TAG, "CHECK_DIRECT $summary")
            DirectCheckResult(status, getLevel, ok, summary)
        }

    /** 连接校园 VPN 后：检查默认网络是否 VPN，并走默认通道调 getLevel 验证校内可达。 */
    suspend fun checkVpn(context: Context, timeoutMs: Long = 5000): VpnCheckResult =
        withContext(Dispatchers.IO) {
            val direct = DirectNetwork(context)
            val defaultStatus = direct.describeDefaultNetwork()
            val vpnActive = direct.isVpnActive()
            val probe = probe(context)
            val getLevel = if (probe == null) "SKIPPED (未配置电费接口)" else runCatching {
                val r = defaultPostJson(probe.url, probe.payload)
                "HTTP ${r.first} ${r.second.take(300)}"
            }.getOrElse { "ERROR ${it.javaClass.simpleName}: ${it.message}" }
            val ok = parseCodeOk(getLevel)
            val summary = buildString {
                append("默认网络=").append(defaultStatus?.let { "${it.interfaceName}/${it.transport}" } ?: "无")
                append("；VPN 已接管=").append(vpnActive)
                append("；getLevel=").append(if (ok) "code=1（校园内网可达）" else getLevel)
            }
            Log.i(TAG, "CHECK_VPN $summary")
            VpnCheckResult(defaultStatus, vpnActive, getLevel, ok, summary)
        }

    fun checkDirectAsync(context: Context, onResult: (DirectCheckResult?) -> Unit) {
        val app = context.applicationContext
        Thread({
            val r = runCatching { kotlinx.coroutines.runBlocking { checkDirect(app) } }
                .onFailure { Log.e(TAG, "checkDirect failed", it) }.getOrNull()
            onResult(r)
        }, "DirectCheck").start()
    }

    fun checkVpnAsync(context: Context, onResult: (VpnCheckResult?) -> Unit) {
        val app = context.applicationContext
        Thread({
            val r = runCatching { kotlinx.coroutines.runBlocking { checkVpn(app) } }
                .onFailure { Log.e(TAG, "checkVpn failed", it) }.getOrNull()
            onResult(r)
        }, "VpnCheck").start()
    }

    private fun parseCodeOk(result: String): Boolean =
        runCatching { JSONObject(result.substringAfter("HTTP ").substringAfter(' ')).optString("code") == "1" }
            .getOrDefault(false)

    /** 走默认网络（VPN 生效时即 tun0，且会使用 VPN 的 HTTP 代理）。 */
    private fun defaultGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 6000
        conn.readTimeout = 6000
        try {
            return conn.inputStream.bufferedReader().use { it.readText() }.trim()
        } finally {
            conn.disconnect()
        }
    }

    private fun defaultPostJson(url: String, json: String): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) CampusHelper/1.0")
        try {
            conn.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            return code to body
        } finally {
            conn.disconnect()
        }
    }
}
