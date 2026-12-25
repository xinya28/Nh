package io.github.xinya28.nnuhelper.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 错误类型：拿不到非 VPN 网络时绝不静默回退到 VPN。 */
enum class DirectNetworkError {
    /** 当前没有任何满足 INTERNET 且 NOT_VPN 的网络（例如 VPN 锁定／仅 VPN 可用）。 */
    NO_DIRECT_NETWORK,
    /** 等待非 VPN 网络超时。 */
    TIMEOUT,
    /** 请求过程中网络失效或 IO 失败。 */
    IO,
}

class DirectNetworkException(
    val error: DirectNetworkError,
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

data class DirectHttpResponse(
    val code: Int,
    val body: String,
    val usedNetwork: Network?,
)

/**
 * 选择并绑定非 VPN 网络（校园网 Wi-Fi 优先，其次蜂窝），让 HTTP(S) 请求绕过 tun0 与 VPN 的 HTTP 代理。
 * 所有连接通过 [Network.openConnection] 在当前网络自己的 SocketFactory 上建立，不经过进程默认网络。
 *
 * 网络选择策略固定：优先非 VPN 直连；拿不到非 VPN 网络但系统当前有 VPN（如校园 VPN）时改用默认网络。
 */
class DirectNetwork(private val context: Context) {

    private val cm: ConnectivityManager =
        context.getSystemService(ConnectivityManager::class.java)
            ?: throw IllegalStateException("ConnectivityManager unavailable")

    /** 同步列出当前所有可用的非 VPN 网络并按优先级排序。 */
    fun eligibleNetworks(): List<Pair<Network, NetworkCapabilities>> {
        val result = mutableListOf<Pair<Network, NetworkCapabilities>>()
        for (n in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(n) ?: continue
            if (isEligible(caps)) result.add(n to caps)
        }
        result.sortByDescending { (_, caps) -> score(caps) }
        return result
    }

    /** 当前最优非 VPN 网络；没有则返回 null。 */
    fun selectDirectNetwork(): Network? = eligibleNetworks().firstOrNull()?.first

    /**
     * 等待一个可用的非 VPN 网络：先立即选，没有则注册 NetworkCallback 等待可用／能力变化，
     * 超时抛 [DirectNetworkError.TIMEOUT]；若始终没有候选，抛 [DirectNetworkError.NO_DIRECT_NETWORK]。
     */
    suspend fun awaitDirectNetwork(timeoutMs: Long = 5000): Network {
        selectDirectNetwork()?.let { return it }
        var sawAnyNonVpn = false
        val deferred = CompletableDeferred<Network>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (!deferred.isCompleted && isEligible(cm.getNetworkCapabilities(network))) {
                    deferred.complete(network)
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                if (isEligible(caps)) {
                    sawAnyNonVpn = true
                    if (!deferred.isCompleted) deferred.complete(network)
                }
            }
        }
        // 只请求 INTERNET（NOT_VPN 由系统标记，不能显式请求），在回调里过滤掉 VPN。
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(request, callback)
        try {
            val network = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (network != null) return network
        } finally {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
        val anyEligibleNow = selectDirectNetwork() != null
        if (anyEligibleNow) return selectDirectNetwork()!!
        throw DirectNetworkException(
            if (sawAnyNonVpn) DirectNetworkError.TIMEOUT else DirectNetworkError.NO_DIRECT_NETWORK,
            if (sawAnyNonVpn) "等待非 VPN 网络超时（${timeoutMs}ms）"
            else "没有可用的非 VPN 网络（可能处于 VPN 锁定／仅 VPN 可用状态）",
        )
    }

    /** 阻塞式 require：没有非 VPN 网络直接抛出可区分错误。 */
    fun requireDirectNetwork(): Network =
        selectDirectNetwork() ?: throw DirectNetworkException(
            DirectNetworkError.NO_DIRECT_NETWORK,
            "没有可用的非 VPN 网络（可能处于 VPN 锁定／仅 VPN 可用状态）",
        )

    /** 用选中的非 VPN 网络创建 HttpURLConnection（socket 绑定到该网络，不走 VPN 代理）。 */
    fun newUrlConnection(url: URL): HttpURLConnection {
        val network = requireDirectNetwork()
        return DirectHttpClient(network).newUrlConnection(url)
    }

    /**
     * 提供一个轻量 HTTP 客户端：默认绑定非 VPN 直连网络；
     * 没有非 VPN 网络且系统 VPN 正在接管时退回默认网络（[DirectHttpClient.network] 为 null）。
     */
    fun createHttpClient(timeoutMs: Int = 8000): DirectHttpClient {
        val network = selectDirectNetwork() ?: when {
            isVpnActive() -> null
            else -> throw DirectNetworkException(
                DirectNetworkError.NO_DIRECT_NETWORK,
                "没有可用的非 VPN 网络（可能处于 VPN 锁定／仅 VPN 可用状态）",
            )
        }
        return DirectHttpClient(network, timeoutMs, timeoutMs)
    }

    /** 协程版：等待网络就绪后返回客户端；拿不到且无 VPN 接管时抛 [DirectNetworkException]。 */
    suspend fun awaitHttpClient(timeoutMs: Long = 5000): DirectHttpClient = try {
        DirectHttpClient(awaitDirectNetwork(timeoutMs))
    } catch (e: DirectNetworkException) {
        if (isVpnActive()) DirectHttpClient(null) else throw e
    }

    /** 系统当前默认网络是否为 VPN（tun0 等）。 */
    fun isVpnActive(): Boolean {
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    private fun isEligible(caps: NetworkCapabilities?): Boolean =
        caps != null &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)

    private fun score(caps: NetworkCapabilities): Int {
        var s = 0
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) s += 100
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) s += 50
        if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) s += 20
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) s += 10
        return s
    }
}

/** 绑定到指定 [Network] 的最小 HTTP 客户端，不读取系统默认代理。 */
class DirectHttpClient(
    /** 为 null 时走系统默认连接（使用默认网络与系统 VPN／代理）。 */
    val network: Network?,
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 8000,
) {
    /** network 非空时 URLConnection 绑定该网络的 SocketFactory，不会走 tun0 或 VPN HTTP 代理。 */
    fun newUrlConnection(url: URL): HttpURLConnection {
        val conn = (network?.openConnection(url) ?: url.openConnection()) as HttpURLConnection
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = readTimeoutMs
        conn.instanceFollowRedirects = true
        return conn
    }

    fun request(
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: ByteArray? = null,
    ): DirectHttpResponse {
        val conn = newUrlConnection(URL(url))
        try {
            conn.requestMethod = method
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body != null) {
                conn.doOutput = true
                conn.setFixedLengthStreamingMode(body.size)
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return DirectHttpResponse(code, text, network)
        } catch (e: IOException) {
            throw DirectNetworkException(DirectNetworkError.IO, "请求失败 ${e.message}", e)
        } finally {
            conn.disconnect()
        }
    }

    fun get(url: String, headers: Map<String, String> = emptyMap()): DirectHttpResponse =
        request(url, "GET", headers)

    fun postJson(url: String, json: String, headers: Map<String, String> = emptyMap()): DirectHttpResponse =
        request(
            url,
            "POST",
            headers + mapOf(
                "Content-Type" to "application/json; charset=UTF-8",
                "Accept" to "application/json",
                "User-Agent" to "Mozilla/5.0 (Linux; Android) NJNU-ElectricWidget/1.3",
            ),
            json.toByteArray(Charsets.UTF_8),
        )
}
