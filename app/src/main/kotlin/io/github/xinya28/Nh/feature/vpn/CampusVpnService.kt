package io.github.xinya28.Nh.feature.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.MainActivity
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.net.DirectNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

enum class VpnPhase { DISCONNECTED, CONNECTING, CONNECTED, STOPPING, ERROR }

/** 跨页面共享的 VPN 运行状态（VpnScreen 订阅）。 */
object VpnRuntime {
    val phase = MutableStateFlow(VpnPhase.DISCONNECTED)
    val clientIp = MutableStateFlow<String?>(null)
    val lastError = MutableStateFlow<String?>(null)
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs

    private fun append(msg: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _logs.update { (it + "[$ts] $msg").takeLast(200) }
    }

    fun log(msg: String) {
        append(msg)
        AppLogger.i("CampusVpn", msg)
    }

    fun error(msg: String) {
        append(msg)
        AppLogger.e("CampusVpn", msg)
    }

    fun reset() {
        phase.value = VpnPhase.CONNECTING
        clientIp.value = null
        lastError.value = null
        _logs.value = emptyList()
    }
}

/**
 * 校园 VPN 服务：深信服 L3IP over 自实现 TLS 1.2（见 L3ipTlsClient / REPORT / PROTOCOL.md）。
 *
 * 协议依据 EasierConnect core/protocol.go：
 * - 同 443 端口开三条 TLS 连接（ClientHello SessionId = "L3IP"+0x00*27）：
 *   1) query-ip：发 00 00 00 00 + token(48) + 8×00 + ff ff ff ff → 回 4 字节客户端 IPv4（[0]==0x00）
 *   2) rx 流：发 06 00 00 00 + token + 8×00 + ipRev → 回 [0]==0x01，之后服务器推送原始 IP 包
 *   3) tx 流：发 05 00 00 00 + token + 8×00 + ipRev → 回 [0]==0x02，之后发送 tun 读到的原始 IP 包
 *   （ipRev = 客户端 IPv4 字节逆序；token = ECAgentToken(32) + TWFID(16)）
 * - query 连接必须保持打开，否则 tx/rx 会断开。
 */
class CampusVpnService : VpnService() {

    @Volatile private var running = false
    @Volatile private var tun: ParcelFileDescriptor? = null
    @Volatile private var queryTls: L3ipTlsClient? = null
    @Volatile private var rxTls: L3ipTlsClient? = null
    @Volatile private var txTls: L3ipTlsClient? = null
    private var tunnelThread: Thread? = null

    /** 当前连接的本地 DNS 转发器（直连 TCP DNS 转发）。 */
    @Volatile private var dnsForwarder: DnsForwarder? = null

    /** 写 tun 输出流的互斥锁：rxLoop 与本地 DNS 转发线程可能并发写。 */
    private val tunWriteLock = Any()

    /** 本地 DNS 转发线程池（有界，避免阻塞 tx/rx 线程）；按需创建，stopTunnel 时关闭。 */
    private val dnsExecutorLock = Any()
    private var dnsExecutor: ExecutorService? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        // 服务可能由系统在独立进程重启（未经过 MainActivity）：确保已加载持久化的证书指纹，
        // 否则 TOFU 固定会只在内存生效，重启后失去防中间人校验。
        VpnCertPinning.bind(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                VpnRuntime.log(getString(R.string.vpn_log_disconnect_requested))
                stopTunnel()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startForeground(NOTIF_ID, buildNotification(getString(R.string.vpn_connecting_campus)))
                val host = intent.getStringExtra(EXTRA_HOST) ?: "vpn.nnu.edu.cn"
                val port = intent.getIntExtra(EXTRA_PORT, 443)
                val twfid = intent.getStringExtra(EXTRA_TWFID).orEmpty()
                val token = intent.getByteArrayExtra(EXTRA_TOKEN)
                val mtu = intent.getIntExtra(EXTRA_MTU, 1400)
                val routes = intent.getStringArrayListExtra(EXTRA_ROUTES)
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()
                val dnsServers = run {
                    val list = intent.getStringArrayListExtra(EXTRA_DNS_SERVERS)
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                    if (!list.isNullOrEmpty()) {
                        list
                    } else {
                        intent.getStringExtra(EXTRA_DNS)
                            ?.split(',')
                            ?.map { it.trim() }
                            ?.filter { it.isNotEmpty() }
                            ?.takeIf { it.isNotEmpty() }
                            ?: DEFAULT_DNS_SERVERS
                    }
                }.filter { isValidIpv4(it) }.distinct()
                val dnsFilter = intent.getStringArrayListExtra(EXTRA_DNS_FILTER)
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: listOf("*")
                val dnsHosts = buildMap {
                    intent.getStringArrayListExtra(EXTRA_DNS_HOSTS).orEmpty().forEach { entry ->
                        val idx = entry.indexOf('=')
                        if (idx > 0) {
                            val domain = entry.substring(0, idx).trim().trimEnd('.').lowercase()
                            val ip = entry.substring(idx + 1).trim()
                            if (domain.isNotEmpty() && isValidIpv4(ip)) put(domain, ip)
                        }
                    }
                }
                if (token == null || token.size != 48 || twfid.isEmpty()) {
                    fail(getString(R.string.vpn_missing_params))
                    return START_NOT_STICKY
                }
                if (running) {
                    VpnRuntime.log(getString(R.string.vpn_log_duplicate_start))
                    return START_STICKY
                }
                running = true
                VpnRuntime.reset()
                tunnelThread = Thread(
                    { startTunnel(host, port, token, mtu, routes, dnsServers, dnsFilter, dnsHosts) },
                    "campus-vpn-start",
                ).apply { start() }
                return START_STICKY
            }
            else -> {
                if (!running) stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    override fun onRevoke() {
        VpnRuntime.log(getString(R.string.vpn_log_permission_revoked))
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    /* ---------------- 启动流程 ---------------- */

    private fun underlyingNetwork(): android.net.Network? {
        val cm = getSystemService(ConnectivityManager::class.java)
        return runCatching { DirectNetwork(this).selectDirectNetwork() }.getOrNull()
            ?: cm?.activeNetwork?.takeIf { n ->
                cm.getNetworkCapabilities(n)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN) == true
            }
    }

    private fun makePreConnect(net: android.net.Network? = underlyingNetwork()): (Socket) -> Unit {
        return { socket ->
            runCatching { protect(socket) }.onFailure {
                VpnRuntime.log(getString(R.string.vpn_log_protect_failed, errDetail(it)))
            }
            if (net != null) runCatching { net.bindSocket(socket) }.onFailure {
                VpnRuntime.log(getString(R.string.vpn_log_bind_failed, errDetail(it)))
            }
        }
    }

    private fun errDetail(e: Throwable): String = "${e.javaClass.simpleName}: ${e.message ?: ""}"

    private fun replyHex(reply: ByteArray): String =
        "len=${reply.size} " + reply.take(16).joinToString("") { "%02x".format(it) }

    /**
     * 在 VPN 建立前通过非 VPN 网络解析服务器地址（优先 IPv4）。
     * 不能在 tun 建立后再解析：默认路由 0.0.0.0/0 会把 DNS 包送进 tun，而 tx 流此时尚未建立，形成死锁。
     */
    private fun resolveServerAddress(host: String): InetAddress {
        val net = underlyingNetwork()
        if (net != null) {
            val viaNet = runCatching { net.getAllByName(host).toList() }.getOrNull()
            val picked = viaNet?.firstOrNull { it is Inet4Address } ?: viaNet?.firstOrNull()
            if (picked != null) return picked
        }
        val addrs = try {
            InetAddress.getAllByName(host)
        } catch (e: Exception) {
            throw IOException(getString(R.string.vpn_resolve_failed, host, errDetail(e)), e)
        }
        return addrs.firstOrNull { it is Inet4Address } ?: addrs.firstOrNull()
            ?: throw IOException(getString(R.string.vpn_resolve_failed, host, "no address"))
    }

    private fun isValidIpv4(value: String): Boolean {
        val parts = value.split('.')
        if (parts.size != 4) return false
        return parts.all { part ->
            part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() } &&
                part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }

    private fun startTunnel(
        host: String,
        port: Int,
        token: ByteArray,
        mtu: Int,
        routes: List<String>,
        dnsServers: List<String>,
        dnsFilter: List<String>,
        dnsHosts: Map<String, String>,
    ) {
        try {
            val serverAddr = resolveServerAddress(host)
            VpnRuntime.log(getString(R.string.vpn_log_resolved, host, serverAddr.hostAddress ?: "?"))
            VpnRuntime.log(getString(R.string.vpn_log_connecting_query_ip, host, port))
            val pre = makePreConnect()
            val q = L3ipTlsClient(
                host, port,
                connectTimeoutMs = 10000,
                readTimeoutMs = HANDSHAKE_TIMEOUT_MS,
                preConnect = pre,
                resolvedAddress = serverAddr,
            )
            queryTls = q
            val qMsg = ByteArray(64)
            token.copyInto(qMsg, 4)
            qMsg[60] = 0xFF.toByte(); qMsg[61] = 0xFF.toByte(); qMsg[62] = 0xFF.toByte(); qMsg[63] = 0xFF.toByte()
            q.write(qMsg)
            val reply = q.read()
            if (reply.isEmpty() || reply[0].toInt() != 0x00) {
                throw IOException(getString(R.string.vpn_query_ip_bad_reply, replyHex(reply)))
            }
            if (reply.size < 8) throw IOException(getString(R.string.vpn_query_ip_reply_too_short, reply.size))
            val ip = reply.copyOfRange(4, 8)
            val ipStr = "${ip[0].toInt() and 0xFF}.${ip[1].toInt() and 0xFF}.${ip[2].toInt() and 0xFF}.${ip[3].toInt() and 0xFF}"
            val ipRev = byteArrayOf(ip[3], ip[2], ip[1], ip[0])
            VpnRuntime.log(getString(R.string.vpn_log_got_internal_ip, ipStr))

            val builder = Builder()
                .setSession(getString(R.string.vpn_session_name))
                .setMtu(mtu)
                .addAddress(ipStr, 32)
                dnsServers.forEach { server -> builder.addDnsServer(server) }
            // 路由完全来自服务端下发（EasyConnect 的 /por/rclist.csp），不再本地硬编码校内网段。
            val validRoutes = routes.mapNotNull { Ipv4Cidr.normalizeCidr(it) }
                .filter { !Ipv4Cidr.isLoopbackCidr(it) }
                .distinct()
            val routeLabel: String
            if (validRoutes.isEmpty()) {
                // 配置缺失/解析失败时与服务端默认一致，回退全量隧道由网关转发。
                builder.addRoute("0.0.0.0", 0)
                routeLabel = getString(R.string.vpn_log_route_all)
                VpnRuntime.log(getString(R.string.vpn_log_route_fallback))
            } else {
                for (cidr in validRoutes) {
                    val addr = cidr.substringBefore('/')
                    val prefix = cidr.substringAfter('/').toIntOrNull() ?: continue
                    builder.addRoute(addr, prefix)
                }
                // 服务端 DNS 服务器逐个 /32 走隧道，确保 DNS 包不会落到物理网卡
                val addedDnsRoutes = HashSet<String>()
                dnsServers.filter { isValidIpv4(it) }.forEach { server ->
                    if (addedDnsRoutes.add(server)) builder.addRoute(server, 32)
                }
                routeLabel = getString(R.string.vpn_log_route_server, validRoutes.size)
            }
            VpnRuntime.log(
                getString(
                    R.string.vpn_log_server_config,
                    validRoutes.size,
                    dnsServers.joinToString(", "),
                    dnsFilter.joinToString(", "),
                ),
            )
            builder.setBlocking(true)
            val pfd = builder.establish() ?: throw IOException(getString(R.string.vpn_establish_null))
            tun = pfd
            VpnRuntime.clientIp.value = ipStr
            VpnRuntime.phase.value = VpnPhase.CONNECTED
            VpnRuntime.log(
                getString(
                    R.string.vpn_log_tun_up,
                    mtu,
                    dnsServers.joinToString(", "),
                    routeLabel,
                ),
            )
            updateNotification(getString(R.string.vpn_connected_ip, ipStr))

            val tunIn = FileInputStream(pfd.fileDescriptor)
            val tunOut = FileOutputStream(pfd.fileDescriptor)
            val dnsForwarder = DnsForwarder(
                campusServers = buildCampusDns(dnsServers),
                filterRules = dnsFilter,
                hostMap = dnsHosts,
            )
            this@CampusVpnService.dnsForwarder = dnsForwarder

            Thread(
                { txLoop(host, port, serverAddr, token, ipRev, tunIn, tunOut, dnsForwarder, mtu) },
                "campus-vpn-tx",
            ).start()
            Thread({ rxLoop(host, port, serverAddr, token, ipRev, tunOut) }, "campus-vpn-rx").start()
        } catch (e: Exception) {
            fail(getString(R.string.vpn_connect_failed, errDetail(e)))
        }
    }

    private fun frame(cmd: Int, token: ByteArray, ipRev: ByteArray): ByteArray {
        val m = ByteArray(64)
        m[0] = cmd.toByte()
        token.copyInto(m, 4)
        ipRev.copyInto(m, 60)
        return m
    }

    private fun rxLoop(host: String, port: Int, address: InetAddress, token: ByteArray, ipRev: ByteArray, tunOut: FileOutputStream) {
        var attempts = 0
        while (running && attempts < 5) {
            try {
                VpnRuntime.log(getString(R.string.vpn_log_stream_connecting, "rx", attempts + 1))
                val pre = makePreConnect()
                val tls = L3ipTlsClient(
                    host, port,
                    connectTimeoutMs = 10000,
                    readTimeoutMs = HANDSHAKE_TIMEOUT_MS,
                    preConnect = pre,
                    resolvedAddress = address,
                )
                rxTls = tls
                tls.write(frame(0x06, token, ipRev))
                val reply = tls.read()
                if (reply.isEmpty() || reply[0].toInt() != 0x01) {
                    throw IOException(getString(R.string.vpn_rx_handshake_bad_reply, replyHex(reply)))
                }
                // 握手完成后的 rx 流改为阻塞等待服务器推送数据
                tls.setReadTimeout(0)
                VpnRuntime.log(getString(R.string.vpn_log_rx_up))
                while (running) {
                    val packet = tls.read()
                    if (packet.isEmpty()) continue
                    if (packet[0].toInt() shr 4 != 4) {
                        VpnRuntime.log(getString(R.string.vpn_log_rx_non_ipv4, packet.size))
                        continue
                    }
                    synchronized(tunWriteLock) { tunOut.write(packet) }
                }
            } catch (e: Exception) {
                if (!running) break
                attempts++
                VpnRuntime.log(getString(R.string.vpn_log_rx_closed, attempts, errDetail(e)))
                runCatching { rxTls?.close() }
                rxTls = null
                if (attempts >= 5) fail(getString(R.string.vpn_rx_retry_limit))
                else runCatching { Thread.sleep(1000) }
            }
        }
    }

    private fun txLoop(
        host: String,
        port: Int,
        address: InetAddress,
        token: ByteArray,
        ipRev: ByteArray,
        tunIn: FileInputStream,
        tunOut: FileOutputStream,
        dnsForwarder: DnsForwarder,
        mtu: Int,
    ) {
        var attempts = 0
        while (running && attempts < 5) {
            try {
                VpnRuntime.log(getString(R.string.vpn_log_stream_connecting, "tx", attempts + 1))
                val pre = makePreConnect()
                val tls = L3ipTlsClient(
                    host, port,
                    connectTimeoutMs = 10000,
                    readTimeoutMs = HANDSHAKE_TIMEOUT_MS,
                    preConnect = pre,
                    resolvedAddress = address,
                )
                txTls = tls
                tls.write(frame(0x05, token, ipRev))
                val reply = tls.read()
                if (reply.isEmpty() || reply[0].toInt() != 0x02) {
                    throw IOException(getString(R.string.vpn_tx_handshake_bad_reply, replyHex(reply)))
                }
                // 握手完成后的 tx 流保持阻塞写
                tls.setReadTimeout(0)
                VpnRuntime.log(getString(R.string.vpn_log_tx_up))
                val buf = ByteArray(32768)
                val selfIp = byteArrayOf(ipRev[3], ipRev[2], ipRev[1], ipRev[0])
                while (running) {
                    val n = tunIn.read(buf)
                    if (n <= 0) continue
                    // 只转发源地址为本次分配 IP 的 IPv4 包：
                    // 1) tun 接口会自动产生 IPv6 链路本地/MLD 包（L3IP 网关只支持 IPv4，收到会关闭连接）；
                    // 2) VPN 刚建立时偶发残留底层网卡源地址的包，也不属于隧道流量。
                    val version = (buf[0].toInt() and 0xFF) ushr 4
                    val srcMatches = n >= 20 && buf[12] == selfIp[0] && buf[13] == selfIp[1] &&
                        buf[14] == selfIp[2] && buf[15] == selfIp[3]
                    if (version != 4 || !srcMatches) continue
                    // UDP/53 DNS 查询：L3IP 网关转发 UDP DNS 一直无回包，因此不写入隧道、
                    // 不等待隧道回包，直接派发到 DNS 线程池经非 VPN 直连网络走 TCP DNS
                    // （服务端下发的域名规则/hosts 决定走服务端 DNS 还是公网 DNS），响应写回 tun。
                    val dnsQuery = DnsPacket.parseQuery(buf, n)
                    if (dnsQuery != null) {
                        val directNet = runCatching {
                            DirectNetwork(this@CampusVpnService).selectDirectNetwork()
                        }.getOrNull()
                        dispatchDnsQuery(directNet, dnsQuery, tunOut, dnsForwarder, mtu)
                        continue
                    }
                    tls.write(buf.copyOf(n))
                }
            } catch (e: Exception) {
                if (!running) break
                attempts++
                VpnRuntime.log(getString(R.string.vpn_log_tx_closed, attempts, errDetail(e)))
                runCatching { txTls?.close() }
                txTls = null
                if (attempts >= 5) fail(getString(R.string.vpn_tx_retry_limit))
                else runCatching { Thread.sleep(1000) }
            }
        }
    }

    /** 服务端 DNS 列表：tun 配置的 DNS（去重保序）；公网 DNS 仅用于未匹配服务端域名规则的直连回退。 */
    private fun buildCampusDns(dnsServers: List<String>): List<String> {
        val ordered = LinkedHashSet<String>()
        dnsServers.map { it.trim() }.filter { it.isNotEmpty() }.forEach { ordered.add(it) }
        return ordered.toList()
    }

    private fun ensureDnsExecutor(): ExecutorService = synchronized(dnsExecutorLock) {
        dnsExecutor?.takeIf { !it.isShutdown } ?: Executors.newFixedThreadPool(4) { r ->
            Thread(r, "campus-vpn-dns").apply { isDaemon = true }
        }.also { dnsExecutor = it }
    }

    private fun shutdownDnsExecutor() {
        synchronized(dnsExecutorLock) {
            runCatching { dnsExecutor?.shutdownNow() }
            dnsExecutor = null
        }
    }

    /**
     * 直连 DNS 转发：通过非 VPN 直连网络走 TCP DNS 解析（服务端 filter 命中的域名查
     * 服务端 DNS，其余查公网 DNS；静态 hosts 本地应答），构造 UDP 响应写回 tun。
     */
    private fun dispatchDnsQuery(
        network: android.net.Network?,
        query: DnsQuery,
        tunOut: FileOutputStream,
        forwarder: DnsForwarder,
        mtu: Int,
    ) {
        val executor = runCatching { ensureDnsExecutor() }.getOrNull() ?: return
        runCatching {
            executor.execute {
                try {
                    if (network == null || !running) return@execute
                    val response = forwarder.queryDirect(network, query.payload) { server, err ->
                        VpnRuntime.log(
                            getString(R.string.vpn_log_dns_forward_failed, server, err.javaClass.simpleName),
                        )
                    } ?: DnsPacket.buildServfail(query) ?: return@execute
                    val packet = DnsPacket.buildResponse(query, response, mtu) ?: return@execute
                    if (!running) return@execute
                    synchronized(tunWriteLock) { tunOut.write(packet) }
                } catch (e: Exception) {
                    VpnRuntime.log(getString(R.string.vpn_log_dns_forward_failed, "-", errDetail(e)))
                }
            }
        }.onFailure {
            VpnRuntime.log(getString(R.string.vpn_log_dns_forward_failed, "-", errDetail(it)))
        }
    }

    private fun fail(message: String) {
        VpnRuntime.lastError.value = message
        VpnRuntime.error(message)
        VpnRuntime.phase.value = VpnPhase.ERROR
        stopTunnel(keepError = true)
    }

    private fun stopTunnel(keepError: Boolean = false) {
        val wasRunning = running
        running = false
        if (!keepError && VpnRuntime.phase.value != VpnPhase.ERROR) VpnRuntime.phase.value = VpnPhase.STOPPING
        runCatching { queryTls?.close() }; queryTls = null
        runCatching { rxTls?.close() }; rxTls = null
        runCatching { txTls?.close() }; txTls = null
        shutdownDnsExecutor()
        dnsForwarder = null
        runCatching { tun?.close() }; tun = null
        if (!keepError) {
            if (VpnRuntime.phase.value != VpnPhase.ERROR) VpnRuntime.phase.value = VpnPhase.DISCONNECTED
            VpnRuntime.clientIp.value = null
            if (wasRunning) VpnRuntime.log(getString(R.string.vpn_log_disconnected))
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE)
            else @Suppress("DEPRECATION") stopForeground(true)
        }
        stopSelf()
    }

    /* ---------------- 通知 ---------------- */

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(NOTIF_CHANNEL, getString(R.string.vpn_title), NotificationManager.IMPORTANCE_LOW)
            ch.description = getString(R.string.vpn_notif_channel_desc)
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, NOTIF_CHANNEL)
            .setContentTitle(getString(R.string.vpn_title))
            .setContentText(text)
            .setSmallIcon(applicationInfo.icon)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIF_ID, buildNotification(text))
        }
    }

    companion object {
        // 按 applicationId 派生，避免 debug / release 双包并存时内部 action 串用；
        // release 的 APPLICATION_ID 仍为 io.github.xinya28.Nh，保持既有行为不变。
        val ACTION_START = "${BuildConfig.APPLICATION_ID}.action.VPN_START"
        val ACTION_STOP = "${BuildConfig.APPLICATION_ID}.action.VPN_STOP"
        const val EXTRA_TWFID = "twfid"
        const val EXTRA_TOKEN = "token"
        const val EXTRA_HOST = "host"
        const val EXTRA_PORT = "port"
        const val EXTRA_MTU = "mtu"
        const val EXTRA_DNS = "dns"
        const val EXTRA_DNS_SERVERS = "dns_servers"
        const val EXTRA_ROUTES = "routes"
        const val EXTRA_DNS_FILTER = "dns_filter"
        const val EXTRA_DNS_HOSTS = "dns_hosts"
        /** 服务端配置缺失时的 DNS 兜底列表（正常路径使用 rclist/conf 下发的 DNS）。 */
        val DEFAULT_DNS_SERVERS = listOf("202.119.104.10", "202.119.104.12", "210.29.128.2")
        private const val NOTIF_CHANNEL = "campus_vpn"
        private const val NOTIF_ID = 0x5650
        private const val HANDSHAKE_TIMEOUT_MS = 12000

        fun startIntent(
            context: Context,
            twfid: String,
            token: ByteArray,
            host: String = "vpn.nnu.edu.cn",
            port: Int = 443,
            mtu: Int = 1400,
            config: VpnServerConfig? = null,
        ): Intent = Intent(context, CampusVpnService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_TWFID, twfid)
            putExtra(EXTRA_TOKEN, token)
            putExtra(EXTRA_HOST, host)
            putExtra(EXTRA_PORT, port)
            putExtra(EXTRA_MTU, mtu)
            val dnsServers = config?.dnsServers?.takeIf { it.isNotEmpty() } ?: DEFAULT_DNS_SERVERS
            putStringArrayListExtra(EXTRA_DNS_SERVERS, ArrayList(dnsServers))
            putExtra(EXTRA_DNS, dnsServers.joinToString(","))
            putStringArrayListExtra(EXTRA_ROUTES, ArrayList(config?.routes.orEmpty()))
            putStringArrayListExtra(
                EXTRA_DNS_FILTER,
                ArrayList(config?.dnsFilter?.takeIf { it.isNotEmpty() } ?: listOf("*")),
            )
            putStringArrayListExtra(
                EXTRA_DNS_HOSTS,
                ArrayList(config?.dnsHosts?.map { (domain, ip) -> "$domain=$ip" }.orEmpty()),
            )
        }

        fun stopIntent(context: Context): Intent =
            Intent(context, CampusVpnService::class.java).apply { action = ACTION_STOP }
    }
}
