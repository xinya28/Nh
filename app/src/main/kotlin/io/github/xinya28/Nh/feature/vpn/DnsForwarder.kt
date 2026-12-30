package io.github.xinya28.Nh.feature.vpn

import android.net.Network
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** 从 tun 读出的 UDP/53 DNS 查询（已剥离 IP 头与 UDP 头）。 */
internal data class DnsQuery(
    val srcIp: ByteArray,
    val srcPort: Int,
    val dstIp: ByteArray,
    val dstPort: Int,
    val payload: ByteArray,
)

/** 公网兜底 DNS：只用于非校内域名的直连回退。 */
private val DEFAULT_PUBLIC_SERVERS = listOf("223.5.5.5", "114.114.114.114")

/**
 * 本地 DNS 转发器：
 * 1) 优先走 VPN 隧道：DNS 查询原样写入 L3IP tx 流，rx 流收到回包后照常写回 tun（系统解析器直接拿到应答）；
 *    本类负责登记等待中的查询，并从 rx 流回包中按「DNS 事务 ID + 客户端端口」识别对应应答。
 * 2) 隧道超时未回包时，才通过非 VPN 直连网络以 TCP DNS 回退：
 *    - 校内域名（nnu.edu.cn / njnu.edu.cn 及校内反向解析域）只允许校内 DNS 解析，失败返回 SERVFAIL，
 *      绝不让公网 DNS 抢先返回错误结果；
 *    - 校外域名依次尝试公网 DNS。
 */
internal class DnsForwarder(
    private val campusServers: List<String>,
    private val publicServers: List<String> = DEFAULT_PUBLIC_SERVERS,
) {

    /** 一条已写入隧道、等待 rx 流回包的 DNS 查询。 */
    class TunnelPending internal constructor(internal val key: Int) {
        private val latch = CountDownLatch(1)

        @Volatile
        private var answered = false

        internal fun complete() {
            answered = true
            latch.countDown()
        }

        /** 等待隧道回包；返回 true 表示隧道已应答（rx 流已把回包写回 tun）。 */
        fun await(timeoutMs: Long): Boolean {
            if (!answered) {
                runCatching { latch.await(timeoutMs, TimeUnit.MILLISECONDS) }
            }
            return answered
        }
    }

    private val pending = ConcurrentHashMap<Int, TunnelPending>()
    private val pool = Executors.newCachedThreadPool { r ->
        Thread(r, "campus-vpn-dns-upstream").apply { isDaemon = true }
    }

    /** 登记一条已写入隧道的 DNS 查询，供 rx 流回包匹配；无法取事务 ID 时返回 null。 */
    fun registerTunnelQuery(query: DnsQuery): TunnelPending? {
        val txid = DnsPacket.transactionId(query.payload) ?: return null
        val key = (txid shl 16) or (query.srcPort and 0xFFFF)
        val p = TunnelPending(key)
        pending[key] = p
        return p
    }

    /** 取消登记（隧道超时或回退完成后调用）。 */
    fun cancelPending(pendingQuery: TunnelPending?) {
        if (pendingQuery != null) pending.remove(pendingQuery.key, pendingQuery)
    }

    /** rx 流收到隧道回包时调用：若是 DNS 应答且命中等待中的查询，则标记该查询已由隧道应答。 */
    fun onTunnelResponse(packet: ByteArray) {
        val key = DnsPacket.responseKey(packet) ?: return
        pending.remove(key)?.complete()
    }

    /** 隧道超时后的直连 TCP DNS 回退；校内域名只查校内 DNS，校外域名只查公网 DNS。 */
    fun queryDirect(
        network: Network,
        payload: ByteArray,
        onFailure: (String, Throwable) -> Unit,
    ): ByteArray? {
        val servers = if (isCampusName(DnsPacket.queryName(payload))) campusServers else publicServers
        for (server in servers) {
            try {
                return queryServer(network, server, payload)
            } catch (e: Exception) {
                onFailure(server, e)
            }
        }
        return null
    }

    /** 判断域名是否属于校内（nnu.edu.cn / njnu.edu.cn 及其子域、校内网段反向解析域）。 */
    fun isCampusName(name: String?): Boolean {
        if (name.isNullOrEmpty()) return false
        val n = name.trimEnd('.').lowercase()
        return CAMPUS_SUFFIXES.any { suffix -> n == suffix || n.endsWith(".$suffix") }
    }

    /** 关闭转发器：停止尚未跑完的探测并清空等待表。 */
    fun close() {
        pool.shutdownNow()
        pending.clear()
    }

    /** 通过指定非 VPN 网络建立 TCP 连接，发送 2 字节长度前缀 + DNS 查询，读回长度前缀 + 响应。 */
    private fun queryServer(network: Network, server: String, payload: ByteArray): ByteArray {
        val socket = network.socketFactory.createSocket() as Socket
        socket.use { s ->
            s.tcpNoDelay = true
            s.connect(InetSocketAddress(server, DNS_PORT), CONNECT_TIMEOUT_MS)
            s.soTimeout = READ_TIMEOUT_MS
            val out = DataOutputStream(BufferedOutputStream(s.getOutputStream()))
            out.writeShort(payload.size)
            out.write(payload)
            out.flush()
            val input = DataInputStream(BufferedInputStream(s.getInputStream()))
            val length = input.readUnsignedShort()
            if (length <= 0) throw IOException("DNS TCP 响应为空")
            val data = ByteArray(length)
            input.readFully(data)
            return data
        }
    }

    companion object {
        private const val DNS_PORT = 53
        private const val CONNECT_TIMEOUT_MS = 1500
        private const val READ_TIMEOUT_MS = 1800

        /** 校内域名后缀（含校内网段 202.119.0.0/16、210.29.0.0/16 的反向解析域）。 */
        private val CAMPUS_SUFFIXES = listOf(
            "nnu.edu.cn",
            "njnu.edu.cn",
            "119.202.in-addr.arpa",
            "29.210.in-addr.arpa",
        )

    }
}

/** IPv4 + UDP + DNS 报文解析与响应构造（全部使用无符号位运算并做边界检查）。 */
internal object DnsPacket {

    /** 解析 IPv4 包；仅当它是 UDP 且目的端口为 53、负载为合法 DNS 报文时才返回结果。 */
    fun parseQuery(buf: ByteArray, length: Int): DnsQuery? {
        if (length < 28) return null
        val version = (buf[0].toInt() and 0xFF) ushr 4
        if (version != 4) return null
        val ihl = (buf[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        if ((buf[9].toInt() and 0xFF) != 17) return null
        // 忽略分片包（DNS 查询通常不分片，分片交给隧道旧路径）
        val frag = u16(buf, 6)
        if ((frag and 0x3FFF) != 0) return null
        val ipTotal = u16(buf, 2)
        if (ipTotal < ihl + 8 || ipTotal > length) return null
        val srcPort = u16(buf, ihl)
        val dstPort = u16(buf, ihl + 2)
        if (dstPort != 53) return null
        val udpLen = u16(buf, ihl + 4)
        if (udpLen < 8) return null
        val payloadStart = ihl + 8
        val payloadEnd = minOf(ipTotal, ihl + udpLen)
        if (payloadEnd - payloadStart < 12) return null
        return DnsQuery(
            srcIp = buf.copyOfRange(12, 16),
            srcPort = srcPort,
            dstIp = buf.copyOfRange(16, 20),
            dstPort = dstPort,
            payload = buf.copyOfRange(payloadStart, payloadEnd),
        )
    }

    /** DNS 报文事务 ID（前 2 字节）；过短返回 null。 */
    fun transactionId(payload: ByteArray): Int? {
        if (payload.size < 12) return null
        return ((payload[0].toInt() and 0xFF) shl 8) or (payload[1].toInt() and 0xFF)
    }

    /**
     * 从 IPv4 回包中提取匹配键 (DNS 事务 ID << 16 | 客户端端口)；
     * 非 IPv4 / 非 UDP 源端口 53 / 过短的包返回 null。
     */
    fun responseKey(packet: ByteArray): Int? {
        if (packet.size < 28) return null
        if (((packet[0].toInt() and 0xFF) ushr 4) != 4) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        val payloadStart = ihl + 8
        if (ihl < 20 || packet.size < payloadStart + 12) return null
        if ((packet[9].toInt() and 0xFF) != 17) return null
        if (u16(packet, ihl) != 53) return null
        val dstPort = u16(packet, ihl + 2)
        val ipTotal = u16(packet, 2)
        if (ipTotal < payloadStart + 12 || ipTotal > packet.size) return null
        val txid = u16(packet, payloadStart)
        return (txid shl 16) or (dstPort and 0xFFFF)
    }

    /** 解析 DNS 问题段中的 QNAME（小写，不含末尾点）；解析失败返回 null。 */
    fun queryName(payload: ByteArray): String? {
        if (payload.size < 12) return null
        val qdCount = ((payload[4].toInt() and 0xFF) shl 8) or (payload[5].toInt() and 0xFF)
        if (qdCount <= 0) return null
        val sb = StringBuilder()
        var i = 12
        while (i < payload.size) {
            val len = payload[i].toInt() and 0xFF
            if (len == 0) {
                val out = sb.toString().lowercase()
                return out.ifEmpty { null }
            }
            if (len > 63 || i + 1 + len > payload.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(payload, i + 1, len, Charsets.US_ASCII))
            i += 1 + len
        }
        return null
    }

    /**
     * 构造 SERVFAIL 响应负载（保留问题段、清空资源记录计数）：
     * 校内域名经校内 DNS 仍无法解析时用它快速失败，避免解析器把上游失败误当成 NXDOMAIN 缓存。
     */
    fun buildServfail(query: DnsQuery): ByteArray? {
        val q = query.payload
        if (q.size < 12) return null
        val qd = ((q[4].toInt() and 0xFF) shl 8) or (q[5].toInt() and 0xFF)
        if (qd <= 0) return null
        var i = 12
        var terminated = false
        while (i < q.size) {
            val len = q[i].toInt() and 0xFF
            if (len == 0) {
                i += 1
                terminated = true
                break
            }
            if (len > 63 || i + 1 + len > q.size) return null
            i += 1 + len
        }
        if (!terminated || i + 4 > q.size) return null
        val questionEnd = i + 4
        val out = q.copyOf(questionEnd)
        // 保留 Opcode 与 RD，置 QR=1
        out[2] = ((q[2].toInt() and 0x79) or 0x80).toByte()
        // 保留 CD，置 RA=1、RCODE=2（SERVFAIL）
        out[3] = ((q[3].toInt() and 0x10) or 0x80 or 0x02).toByte()
        out[6] = 0; out[7] = 0
        out[8] = 0; out[9] = 0
        out[10] = 0; out[11] = 0
        return out
    }

    /**
     * 根据原查询与 DNS 响应构造写回 tun 的 IPv4 + UDP 包。
     * 响应超过 MTU 可承载上限时截断并置 DNS TC 位（UDP 校验和置 0，IPv4 允许）。
     */
    fun buildResponse(query: DnsQuery, dnsResponse: ByteArray, mtu: Int): ByteArray? {
        if (dnsResponse.size < 12) return null
        val maxPayload = mtu - 28
        if (maxPayload < 12) return null
        val payload: ByteArray
        if (dnsResponse.size <= maxPayload) {
            payload = dnsResponse
        } else {
            val cut = minOf(512, maxPayload)
            if (cut < 12) return null
            payload = dnsResponse.copyOf(cut)
            // DNS 头部第 3 字节的 0x02 为 TC（截断）位
            payload[2] = (payload[2].toInt() or 0x02).toByte()
        }
        val udpLen = 8 + payload.size
        val totalLen = 20 + udpLen
        if (totalLen > 0xFFFF) return null
        val out = ByteArray(totalLen)
        out[0] = 0x45 // IPv4, IHL=5
        out[2] = (totalLen ushr 8).toByte()
        out[3] = totalLen.toByte()
        out[4] = 0
        out[5] = 0
        out[8] = 64 // TTL
        out[9] = 17 // UDP
        // 源 IP = 原查询的目的 IP（DNS 服务器），目的 IP = 原查询的源 IP（客户端）
        query.dstIp.copyInto(out, 12)
        query.srcIp.copyInto(out, 16)
        val checksum = ipHeaderChecksum(out)
        out[10] = (checksum ushr 8).toByte()
        out[11] = checksum.toByte()
        // UDP 头：源端口 53，目的端口 = 原查询源端口，校验和置 0
        out[20] = 0
        out[21] = 53
        out[22] = (query.srcPort ushr 8).toByte()
        out[23] = query.srcPort.toByte()
        out[24] = (udpLen ushr 8).toByte()
        out[25] = udpLen.toByte()
        out[26] = 0
        out[27] = 0
        payload.copyInto(out, 28)
        return out
    }

    /** IPv4 首部校验和（首部 20 字节，校验和字段按 0 计算）。 */
    private fun ipHeaderChecksum(header: ByteArray): Int {
        var sum = 0L
        for (i in 0 until 20 step 2) {
            sum += u16(header, i).toLong()
        }
        while ((sum shr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return sum.inv().toInt() and 0xFFFF
    }

    private fun u16(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
}
