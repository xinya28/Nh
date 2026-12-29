package io.github.xinya28.Nh.feature.vpn

import android.net.Network
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** 从 tun 读出的 UDP/53 DNS 查询（已剥离 IP 头与 UDP 头）。 */
internal data class DnsQuery(
    val srcIp: ByteArray,
    val srcPort: Int,
    val dstIp: ByteArray,
    val dstPort: Int,
    val payload: ByteArray,
)

/**
 * 本地 DNS 转发器：把 tun 里发往系统 DNS（UDP/53）的查询，
 * 通过非 VPN 直连网络以 TCP DNS 发到上游服务器，再构造 UDP 响应包写回 tun。
 *
 * 背景：L3IP 隧道对 UDP DNS 无回包，系统解析器拿不到结果导致域名完全不解析；
 * 而 TCP 直连 IP 是通的，因此统一改走非 VPN 网络的 TCP DNS（长度前缀帧）。
 * 多个上游并发竞速（先到先用），避免某个不可达 DNS 逐个超时拖慢解析。
 */
internal class DnsForwarder(
    private val upstreamServers: List<String>,
) {

    private class QueryOutcome(
        val server: String,
        val data: ByteArray?,
        val error: Throwable?,
    )

    private val pool = Executors.newCachedThreadPool { r ->
        Thread(r, "campus-vpn-dns-upstream").apply { isDaemon = true }
    }

    /**
     * 并发向所有上游发起查询，返回最先成功的 DNS 响应负载；全部失败或超时返回 null。
     * 失败通过 [onFailure] 回调（仅含服务器地址与异常类型，不记录查询内容）。
     */
    fun query(network: Network, payload: ByteArray, onFailure: (String, Throwable) -> Unit): ByteArray? {
        if (upstreamServers.isEmpty()) return null
        val queue = LinkedBlockingQueue<QueryOutcome>()
        for (server in upstreamServers) {
            pool.execute {
                try {
                    queue.offer(QueryOutcome(server, queryServer(network, server, payload), null))
                } catch (e: Exception) {
                    queue.offer(QueryOutcome(server, null, e))
                }
            }
        }
        val deadlineNanos = System.nanoTime() + TOTAL_TIMEOUT_MS * 1_000_000L
        var failed = 0
        var lastFailure: QueryOutcome? = null
        while (failed < upstreamServers.size) {
            val remainMs = (deadlineNanos - System.nanoTime()) / 1_000_000L
            if (remainMs <= 0L) break
            val outcome = queue.poll(remainMs, TimeUnit.MILLISECONDS) ?: break
            if (outcome.data != null) return outcome.data
            failed++
            lastFailure = outcome
        }
        lastFailure?.let { onFailure(it.server, it.error ?: IOException("timeout")) }
        return null
    }

    /** 关闭转发器：停止尚未跑完的上游探测（后续查询结果会被丢弃）。 */
    fun close() {
        pool.shutdownNow()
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
        private const val CONNECT_TIMEOUT_MS = 2000
        private const val READ_TIMEOUT_MS = 2000
        private const val TOTAL_TIMEOUT_MS = 2500L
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
