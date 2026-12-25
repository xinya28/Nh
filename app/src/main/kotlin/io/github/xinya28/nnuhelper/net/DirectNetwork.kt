package io.github.xinya28.nnuhelper.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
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
    /** 当前没有任何满足 INTERNET 且 NOT_VPN 的网络（例如 VPN 锁定/仅 VPN 可用）。 */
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

data class DirectNetworkStatus(
    val network: Network,
    val transport: String,
    val validated: Boolean,
    val interfaceName: String?,
    val dnsServers: List<String>,
    val linkAddresses: List<String>,
    val httpProxy: String?,
)

data class DirectHttpResponse(
    val code: Int,
    val body: String,
    val usedNetwork: Network?,
)

/** 网络模式：持久化于 SharedPreferences（network_mode_prefs）。 */
enum class NetworkMode(val key: String, val label: String) {
    /** 优先非 VPN 直连校园网；不可用且系统当前有 VPN 时退回默认（VPN）网络。 */
    AUTO("auto", "自动"),
    /** 仅走非 VPN 直连（与旧行为一致）。 */
    CAMPUS_DIRECT("campus_direct", "校园网直连"),
    /** 走系统默认网络（由校园 EasyConnect 等 VPN 接管）。 */
    CAMPUS_VPN("campus_vpn", "校园 VPN");

    val summary: String
        get() = when (this) {
            AUTO -> "优先直连校园网；拿不到非 VPN 网络且当前开着 VPN 时改用默认网络"
            CAMPUS_DIRECT -> "只走非 VPN 直连（如校园 Wi-Fi / 蜂窝），不走任何 VPN"
            CAMPUS_VPN -> "走系统默认网络，由当前 VPN（如校园 EasyConnect）接管"
        }

    companion object {
        private const val PREFS = "network_mode_prefs"
        private const val KEY = "network_mode"

        fun fromKey(key: String?): NetworkMode = entries.firstOrNull { it.key == key } ?: AUTO

        fun load(context: Context): NetworkMode {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return fromKey(prefs.getString(KEY, null))
        }

        fun save(context: Context, mode: NetworkMode) {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, mode.key).apply()
        }
    }
}

/** 当前网络概览（VPN 页与设置页展示用）。 */
data class NetworkOverview(
    val directStatus: DirectNetworkStatus?,
    val directAvailable: Boolean,
    val defaultStatus: DirectNetworkStatus?,
    val vpnActive: Boolean,
)

/**
 * 选择并绑定非 VPN 网络（校园网 Wi-Fi 优先，其次蜂窝），让 HTTP(S) 请求绕过 tun0 与 VPN 的 HTTP 代理。
 * 所有连接通过 [Network.openConnection] 在当前网络自己的 SocketFactory 上建立，不经过进程默认网络。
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

    /** 进程默认网络（VPN 开启时通常为 tun0），用于对比诊断。 */
    fun describeDefaultNetwork(): DirectNetworkStatus? =
        cm.activeNetwork?.let { describe(it) }

    /** 取网络详情（接口名、DNS 等），便于诊断与日志。 */
    fun describe(network: Network): DirectNetworkStatus? {
        val caps = cm.getNetworkCapabilities(network) ?: return null
        val lp: LinkProperties? = cm.getLinkProperties(network)
        return DirectNetworkStatus(
            network = network,
            transport = transportName(caps),
            validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            interfaceName = lp?.interfaceName,
            dnsServers = lp?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList(),
            linkAddresses = lp?.linkAddresses?.mapNotNull { it.toString() } ?: emptyList(),
            httpProxy = lp?.httpProxy?.toString(),
        )
    }

    /**
     * 等待一个可用的非 VPN 网络：先立即选，没有则注册 NetworkCallback 等待可用/能力变化，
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
            else "没有可用的非 VPN 网络（可能处于 VPN 锁定/仅 VPN 可用状态）",
        )
    }

    /** 阻塞式 require：没有非 VPN 网络直接抛出可区分错误。 */
    fun requireDirectNetwork(): Network =
        selectDirectNetwork() ?: throw DirectNetworkException(
            DirectNetworkError.NO_DIRECT_NETWORK,
            "没有可用的非 VPN 网络（可能处于 VPN 锁定/仅 VPN 可用状态）",
        )

    /** 用选中的非 VPN 网络创建 HttpURLConnection（socket 绑定到该网络，不走 VPN 代理）。 */
    fun newUrlConnection(url: URL): HttpURLConnection {
        val network = requireDirectNetwork()
        return DirectHttpClient(network).newUrlConnection(url)
    }

    /** 提供一个绑定到非 VPN 网络的轻量 HTTP 客户端（内部使用 HttpURLConnection）。 */
    fun createHttpClient(timeoutMs: Int = 8000): DirectHttpClient {
        val network = requireDirectNetwork()
        return DirectHttpClient(network, timeoutMs, timeoutMs)
    }

    /** 协程版：等待网络就绪后返回客户端；拿不到则抛 [DirectNetworkException]。 */
    suspend fun awaitHttpClient(timeoutMs: Long = 5000): DirectHttpClient {
        val network = awaitDirectNetwork(timeoutMs)
        return DirectHttpClient(network)
    }

    /** 系统当前默认网络是否为 VPN（tun0 等）。 */
    fun isVpnActive(): Boolean {
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    /** 当前默认网络详情（VPN 生效时即 tun0）。 */
    fun defaultNetworkStatus(): DirectNetworkStatus? = describeDefaultNetwork()

    /** 当前网络概览：非 VPN 直连候选 + 默认网络 + 是否 VPN。 */
    fun overview(): NetworkOverview {
        val direct = selectDirectNetwork()
        return NetworkOverview(
            directStatus = direct?.let { describe(it) },
            directAvailable = direct != null,
            defaultStatus = describeDefaultNetwork(),
            vpnActive = isVpnActive(),
        )
    }

    /**
     * 等待默认网络可用（用于 CAMPUS_VPN 模式；不要求非 VPN）。
     * 返回 null 表示走系统默认连接（URL.openConnection，会使用系统 VPN / 代理）。
     */
    private suspend fun awaitDefaultAvailable(timeoutMs: Long): Network? {
        if (cm.activeNetwork != null) return null
        val deferred = CompletableDeferred<Unit>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (!deferred.isCompleted) deferred.complete(Unit)
            }
        }
        cm.registerDefaultNetworkCallback(callback)
        try {
            val done = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (done != null) return null
        } finally {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
        if (cm.activeNetwork != null) return null
        throw DirectNetworkException(DirectNetworkError.NO_DIRECT_NETWORK, "当前没有可用网络")
    }

    /** 按模式选择要绑定的网络；返回 null 表示走系统默认连接（VPN 模式）。 */
    private fun selectNetworkForMode(mode: NetworkMode): Network? = when (mode) {
        NetworkMode.CAMPUS_DIRECT -> requireDirectNetwork()
        NetworkMode.CAMPUS_VPN -> {
            if (cm.activeNetwork == null) {
                throw DirectNetworkException(DirectNetworkError.NO_DIRECT_NETWORK, "当前没有可用网络")
            }
            null
        }
        NetworkMode.AUTO -> selectDirectNetwork() ?: when {
            isVpnActive() -> null
            else -> throw DirectNetworkException(
                DirectNetworkError.NO_DIRECT_NETWORK,
                "没有可用的非 VPN 网络（可能处于 VPN 锁定/仅 VPN 可用状态）",
            )
        }
    }

    /** 按指定模式创建同步 HTTP 客户端；默认模式为持久化的网络模式（默认 AUTO）。 */
    fun createHttpClient(
        timeoutMs: Int = 8000,
        mode: NetworkMode = NetworkMode.load(context),
    ): DirectHttpClient {
        val network = selectNetworkForMode(mode)
        return DirectHttpClient(network, timeoutMs, timeoutMs)
    }

    /** 协程版：按指定模式等待网络就绪；默认模式为持久化的网络模式（默认 AUTO）。 */
    suspend fun awaitHttpClient(
        timeoutMs: Long = 5000,
        mode: NetworkMode = NetworkMode.load(context),
    ): DirectHttpClient = when (mode) {
        NetworkMode.CAMPUS_DIRECT -> DirectHttpClient(awaitDirectNetwork(timeoutMs))
        NetworkMode.CAMPUS_VPN -> DirectHttpClient(awaitDefaultAvailable(timeoutMs))
        NetworkMode.AUTO -> try {
            DirectHttpClient(awaitDirectNetwork(timeoutMs))
        } catch (e: DirectNetworkException) {
            if (isVpnActive()) DirectHttpClient(null) else throw e
        }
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

    private fun transportName(caps: NetworkCapabilities): String = buildString {
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) append("WIFI ")
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) append("CELLULAR ")
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) append("ETHERNET ")
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) append("VPN ")
        if (isEmpty()) append("OTHER")
    }.trim()
}

/** 绑定到指定 [Network] 的最小 HTTP 客户端，不读取系统默认代理。 */
class DirectHttpClient(
    /** 为 null 时走系统默认连接（VPN 模式，使用默认网络与系统 VPN/代理）。 */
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
