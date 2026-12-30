package io.github.xinya28.Nh.feature.vpn

import android.net.Network
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/** 从 tun 读出的 UDP/53 DNS 查询（已剥离 IP 头与 UDP 头）。 */
internal data class DnsQuery(
    val srcIp: ByteArray,
    val srcPort: Int,
    val dstIp: ByteArray,
    val dstPort: Int,
    val payload: ByteArray,
)

/** 公网 DNS：只用于未匹配服务端域名规则的解析。 */
private val DEFAULT_PUBLIC_SERVERS = listOf("223.5.5.5", "114.114.114.114")

/**
 * 本地 DNS 转发器：经非 VPN 直连网络以 TCP DNS 解析（L3IP 网关转发 UDP DNS 无回包，不走隧道）。
 * 上游 DNS 服务器、域名过滤规则与静态 hosts 全部来自服务端下发的 [VpnServerConfig]（rclist.csp）：
 * - `<Dns><data>` 中的静态 hosts 直接本地构造 A 记录应答；
 * - 命中 `<Dns><filter>` 规则的域名走服务端下发的校内 DNS，未命中的走公网 DNS；
 * - 服务端未下发规则（空或 `*`）时所有域名都走服务端 DNS。
 */
internal class DnsForwarder(
    private val campusServers: List<String>,
    private val publicServers: List<String> = DEFAULT_PUBLIC_SERVERS,
    private val filterRules: List<String> = listOf("*"),
    private val hostMap: Map<String, String> = emptyMap(),
) {

    /** 直连 TCP DNS 解析；先查静态 hosts，再按服务端域名规则选择校内或公网 DNS。 */
    fun queryDirect(
        network: Network,
        payload: ByteArray,
        onFailure: (String, Throwable) -> Unit,
    ): ByteArray? {
        val name = DnsPacket.queryName(payload)
        val qtype = DnsPacket.queryType(payload)
        if (qtype == DnsPacket.TYPE_A && name != null) {
            val mapped = hostMap[name.lowercase().trimEnd('.')]
            if (mapped != null) {
                DnsPacket.buildHostAnswer(payload, mapped)?.let { return it }
            }
        }
        val servers = if (matchesDnsFilter(name, filterRules)) campusServers else publicServers
        for (server in servers) {
            try {
                return queryServer(network, server, payload)
            } catch (e: Exception) {
                onFailure(server, e)
            }
        }
        return null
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
    }
}

/** IPv4 + UDP + DNS 报文解析与响应构造（全部使用无符号位运算并做边界检查）。 */
internal object DnsPacket {

    const val TYPE_A = 1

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

    /** 解析首个问题的 QTYPE；解析失败返回 null。 */
    fun queryType(payload: ByteArray): Int? {
        val qEnd = questionEnd(payload) ?: return null
        if (qEnd + 4 > payload.size) return null
        // questionEnd 指向 qtype 起始（qname 之后）
        return ((payload[qEnd].toInt() and 0xFF) shl 8) or (payload[qEnd + 1].toInt() and 0xFF)
    }

    /**
     * 根据原查询与 IPv4 构造 A 记录应答（用于服务端 `<Dns><data>` 静态 hosts）：
     * 保留问题段、QR=1、RA=1、RCODE=0、ANCOUNT=1，answer name 用 0xC00C 指针指向问题段域名。
     */
    fun buildHostAnswer(payload: ByteArray, ip: String): ByteArray? {
        if (payload.size < 12) return null
        val ipLong = Ipv4Cidr.parseIpv4(ip) ?: return null
        val qEnd = questionEnd(payload) ?: return null
        if (qEnd + 4 > payload.size) return null
        val qtype = ((payload[qEnd].toInt() and 0xFF) shl 8) or (payload[qEnd + 1].toInt() and 0xFF)
        val qclass = ((payload[qEnd + 2].toInt() and 0xFF) shl 8) or (payload[qEnd + 3].toInt() and 0xFF)
        if (qtype != TYPE_A || qclass != 1) return null
        val questionEnd = qEnd + 4
        val out = ByteArray(questionEnd + 16)
        payload.copyInto(out, 0, 0, questionEnd)
        // 保留 Opcode 与 RD，置 QR=1、RA=1、RCODE=0
        out[2] = ((payload[2].toInt() and 0x79) or 0x80).toByte()
        out[3] = ((payload[3].toInt() and 0x10) or 0x80).toByte()
        out[4] = 0; out[5] = payload[5] // QDCOUNT 保留
        out[6] = 0; out[7] = 1 // ANCOUNT = 1
        out[8] = 0; out[9] = 0 // NSCOUNT
        out[10] = 0; out[11] = 0 // ARCOUNT
        var i = questionEnd
        out[i++] = 0xC0.toByte(); out[i++] = 0x0C.toByte()
        out[i++] = 0; out[i++] = 1 // TYPE A
        out[i++] = 0; out[i++] = 1 // CLASS IN
        out[i++] = 0; out[i++] = 0; out[i++] = 0; out[i++] = 60 // TTL 60
        out[i++] = 0; out[i++] = 4 // RDLENGTH
        out[i++] = ((ipLong ushr 24) and 0xFF).toByte()
        out[i++] = ((ipLong ushr 16) and 0xFF).toByte()
        out[i++] = ((ipLong ushr 8) and 0xFF).toByte()
        out[i] = (ipLong and 0xFF).toByte()
        return out
    }

    /** 返回问题段 qname 结束（qtype 起始）的偏移；无问题或格式非法返回 null。 */
    private fun questionEnd(payload: ByteArray): Int? {
        if (payload.size < 12) return null
        val qdCount = ((payload[4].toInt() and 0xFF) shl 8) or (payload[5].toInt() and 0xFF)
        if (qdCount <= 0) return null
        var i = 12
        while (i < payload.size) {
            val len = payload[i].toInt() and 0xFF
            if (len == 0) return i + 1
            if (len > 63 || i + 1 + len > payload.size) return null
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
