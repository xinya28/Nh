package io.github.xinya28.nnuhelper.feature.vpn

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
import io.github.xinya28.nnuhelper.MainActivity
import io.github.xinya28.nnuhelper.net.DirectNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class VpnPhase { DISCONNECTED, CONNECTING, CONNECTED, STOPPING, ERROR }

/** 跨页面共享的 VPN 运行状态（VpnScreen / SelfVpnScreen 订阅）。 */
object VpnRuntime {
    val phase = MutableStateFlow(VpnPhase.DISCONNECTED)
    val clientIp = MutableStateFlow<String?>(null)
    val lastError = MutableStateFlow<String?>(null)
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs

    fun log(msg: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _logs.update { (it + "[$ts] $msg").takeLast(200) }
    }

    fun reset() {
        phase.value = VpnPhase.CONNECTING
        clientIp.value = null
        lastError.value = null
        _logs.value = emptyList()
    }
}

/**
 * 自建校园 VPN 服务：深信服 L3IP over 自实现 TLS 1.2（见 L3ipTlsClient / REPORT / PROTOCOL.md）。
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

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                VpnRuntime.log("收到断开请求")
                stopTunnel()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startForeground(NOTIF_ID, buildNotification("正在连接校园 VPN…"))
                val host = intent.getStringExtra(EXTRA_HOST) ?: "vpn.nnu.edu.cn"
                val port = intent.getIntExtra(EXTRA_PORT, 443)
                val twfid = intent.getStringExtra(EXTRA_TWFID).orEmpty()
                val token = intent.getByteArrayExtra(EXTRA_TOKEN)
                val mtu = intent.getIntExtra(EXTRA_MTU, 1400)
                val dns = intent.getStringExtra(EXTRA_DNS) ?: "114.114.114.114"
                val routeAll = intent.getBooleanExtra(EXTRA_ROUTE_ALL, true)
                if (token == null || token.size != 48 || twfid.isEmpty()) {
                    fail("参数缺失：token 必须 48 字节且 TWFID 非空（请先登录门户获取）")
                    return START_NOT_STICKY
                }
                if (running) {
                    VpnRuntime.log("已有连接在运行，忽略重复启动")
                    return START_STICKY
                }
                running = true
                VpnRuntime.reset()
                tunnelThread = Thread({ startTunnel(host, port, token, mtu, dns, routeAll) }, "campus-vpn-start").apply { start() }
                return START_STICKY
            }
            else -> {
                if (!running) stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    override fun onRevoke() {
        VpnRuntime.log("系统撤销 VPN 授权，断开连接")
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

    private fun makePreConnect(): (Socket) -> Unit {
        val net = underlyingNetwork()
        return { socket ->
            runCatching { protect(socket) }.onFailure { VpnRuntime.log("protect 失败: ${it.message}") }
            if (net != null) runCatching { net.bindSocket(socket) }
        }
    }

    private fun startTunnel(host: String, port: Int, token: ByteArray, mtu: Int, dns: String, routeAll: Boolean) {
        try {
            VpnRuntime.log("连接 $host:$port（query-ip）…")
            val pre = makePreConnect()
            val q = L3ipTlsClient(host, port, connectTimeoutMs = 10000, readTimeoutMs = 12000, preConnect = pre)
            queryTls = q
            val qMsg = ByteArray(64)
            token.copyInto(qMsg, 4)
            qMsg[60] = 0xFF.toByte(); qMsg[61] = 0xFF.toByte(); qMsg[62] = 0xFF.toByte(); qMsg[63] = 0xFF.toByte()
            q.write(qMsg)
            val reply = q.read()
            if (reply.isEmpty() || reply[0].toInt() != 0x00) {
                throw IOException("query-ip 返回异常: ${reply.take(16).joinToString("") { "%02x".format(it) }}")
            }
            if (reply.size < 8) throw IOException("query-ip 回复过短: ${reply.size}")
            val ip = reply.copyOfRange(4, 8)
            val ipStr = "${ip[0].toInt() and 0xFF}.${ip[1].toInt() and 0xFF}.${ip[2].toInt() and 0xFF}.${ip[3].toInt() and 0xFF}"
            val ipRev = byteArrayOf(ip[3], ip[2], ip[1], ip[0])
            VpnRuntime.log("获得 VPN 内网 IP：$ipStr")

            val builder = Builder()
                .setSession("NNU Helper 校园 VPN")
                .setMtu(mtu)
                .addAddress(ipStr, 32)
                .addDnsServer(dns)
            if (routeAll) {
                builder.addRoute("0.0.0.0", 0)
            } else {
                // 仅校内网段 + 常见私网走 VPN（按需；默认 routeAll=true）
                builder.addRoute("10.0.0.0", 8)
                builder.addRoute("172.16.0.0", 12)
                builder.addRoute("192.168.0.0", 16)
                builder.addRoute("210.29.0.0", 16)
            }
            builder.setBlocking(true)
            val pfd = builder.establish() ?: throw IOException("VpnService.Builder.establish() 返回 null（未获授权或被其它 VPN 占用）")
            tun = pfd
            VpnRuntime.clientIp.value = ipStr
            VpnRuntime.phase.value = VpnPhase.CONNECTED
            VpnRuntime.log("tun 已建立（MTU=$mtu, DNS=$dns, 路由=${if (routeAll) "0.0.0.0/0" else "校内网段"}）")
            updateNotification("已连接 · $ipStr")

            val tunIn = FileInputStream(pfd.fileDescriptor)
            val tunOut = FileOutputStream(pfd.fileDescriptor)

            Thread({ txLoop(host, port, token, ipRev, tunIn) }, "campus-vpn-tx").start()
            Thread({ rxLoop(host, port, token, ipRev, tunOut) }, "campus-vpn-rx").start()
        } catch (e: Exception) {
            fail("连接失败：${e.message}")
        }
    }

    private fun frame(cmd: Int, token: ByteArray, ipRev: ByteArray): ByteArray {
        val m = ByteArray(64)
        m[0] = cmd.toByte()
        token.copyInto(m, 4)
        ipRev.copyInto(m, 56)
        return m
    }

    private fun rxLoop(host: String, port: Int, token: ByteArray, ipRev: ByteArray, tunOut: FileOutputStream) {
        var attempts = 0
        while (running && attempts < 5) {
            try {
                val pre = makePreConnect()
                val tls = L3ipTlsClient(host, port, connectTimeoutMs = 10000, readTimeoutMs = 0, preConnect = pre)
                rxTls = tls
                tls.write(frame(0x06, token, ipRev))
                val reply = tls.read()
                if (reply.isEmpty() || reply[0].toInt() != 0x01) {
                    throw IOException("rx 握手回复异常: ${reply.take(16).joinToString("") { "%02x".format(it) }}")
                }
                VpnRuntime.log("rx 流已建立")
                while (running) {
                    val packet = tls.read()
                    if (packet.isEmpty()) continue
                    if (packet[0].toInt() shr 4 != 4) {
                        VpnRuntime.log("rx 收到非 IPv4 数据（${packet.size}B），忽略")
                        continue
                    }
                    tunOut.write(packet)
                }
            } catch (e: Exception) {
                if (!running) break
                attempts++
                VpnRuntime.log("rx 流断开（第 $attempts 次）：${e.message}")
                runCatching { rxTls?.close() }
                rxTls = null
                if (attempts >= 5) fail("rx 流重试次数超限")
                else runCatching { Thread.sleep(1000) }
            }
        }
    }

    private fun txLoop(host: String, port: Int, token: ByteArray, ipRev: ByteArray, tunIn: FileInputStream) {
        var attempts = 0
        while (running && attempts < 5) {
            try {
                val pre = makePreConnect()
                val tls = L3ipTlsClient(host, port, connectTimeoutMs = 10000, readTimeoutMs = 0, preConnect = pre)
                txTls = tls
                tls.write(frame(0x05, token, ipRev))
                val reply = tls.read()
                if (reply.isEmpty() || reply[0].toInt() != 0x02) {
                    throw IOException("tx 握手回复异常: ${reply.take(16).joinToString("") { "%02x".format(it) }}")
                }
                VpnRuntime.log("tx 流已建立")
                val buf = ByteArray(32768)
                while (running) {
                    val n = tunIn.read(buf)
                    if (n > 0) tls.write(buf.copyOf(n))
                }
            } catch (e: Exception) {
                if (!running) break
                attempts++
                VpnRuntime.log("tx 流断开（第 $attempts 次）：${e.message}")
                runCatching { txTls?.close() }
                txTls = null
                if (attempts >= 5) fail("tx 流重试次数超限")
                else runCatching { Thread.sleep(1000) }
            }
        }
    }

    private fun fail(message: String) {
        VpnRuntime.lastError.value = message
        VpnRuntime.log(message)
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
        runCatching { tun?.close() }; tun = null
        if (!keepError) {
            if (VpnRuntime.phase.value != VpnPhase.ERROR) VpnRuntime.phase.value = VpnPhase.DISCONNECTED
            VpnRuntime.clientIp.value = null
            if (wasRunning) VpnRuntime.log("已断开")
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
            val ch = NotificationChannel(NOTIF_CHANNEL, "校园 VPN", NotificationManager.IMPORTANCE_LOW)
            ch.description = "自建校园 VPN 连接状态"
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
            .setContentTitle("校园 VPN")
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
        const val ACTION_START = "io.github.xinya28.nnuhelper.action.VPN_START"
        const val ACTION_STOP = "io.github.xinya28.nnuhelper.action.VPN_STOP"
        const val EXTRA_TWFID = "twfid"
        const val EXTRA_TOKEN = "token"
        const val EXTRA_HOST = "host"
        const val EXTRA_PORT = "port"
        const val EXTRA_MTU = "mtu"
        const val EXTRA_DNS = "dns"
        const val EXTRA_ROUTE_ALL = "route_all"
        private const val NOTIF_CHANNEL = "campus_vpn"
        private const val NOTIF_ID = 0x5650

        fun startIntent(
            context: Context,
            twfid: String,
            token: ByteArray,
            host: String = "vpn.nnu.edu.cn",
            port: Int = 443,
            mtu: Int = 1400,
            dns: String = "114.114.114.114",
            routeAll: Boolean = true,
        ): Intent = Intent(context, CampusVpnService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_TWFID, twfid)
            putExtra(EXTRA_TOKEN, token)
            putExtra(EXTRA_HOST, host)
            putExtra(EXTRA_PORT, port)
            putExtra(EXTRA_MTU, mtu)
            putExtra(EXTRA_DNS, dns)
            putExtra(EXTRA_ROUTE_ALL, routeAll)
        }

        fun stopIntent(context: Context): Intent =
            Intent(context, CampusVpnService::class.java).apply { action = ACTION_STOP }
    }
}
