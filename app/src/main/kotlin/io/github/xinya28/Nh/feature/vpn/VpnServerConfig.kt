package io.github.xinya28.Nh.feature.vpn

import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

/**
 * 深信服 EasyConnect 服务端下发的路由与 DNS 配置（来自 `/por/rclist.csp` 与 `/por/conf.csp`）。
 *
 * 兼容两种 XML 形态：
 * 1) 元素格式（官方 Android `?type=cs`）：
 *    `<Resource><Rcs><Rc><ips><host_from>..</host_from><host_to>..</host_to></ips></Rc></Rcs>
 *     <Dns><dnsserver>a;b</dnsserver><filter>..</filter><data>id:域名:IP;...</data></Dns></Resource>`
 * 2) 属性格式（开源客户端常见）：
 *    `<Rc host="10.2.0.1~10.2.0.6;10.3.1.2/255.255.0.0;域名;https://..." />
 *     <Dns dnsserver="a;b" data="..." />`
 *
 * 路由只由服务端下发（rclist 的 IP 范围转最小 CIDR），DNS 服务器、域名过滤规则与静态 hosts 同样来自服务端；
 * 客户端不再本地硬编码校内网段或域名后缀。
 */
data class VpnServerConfig(
    /** 服务端下发的最小 IPv4 CIDR 列表（已排除 127.0.0.0/8）。 */
    val routes: List<String>,
    /** 服务端下发的 DNS 服务器 IPv4 列表（已去重、去端口）。 */
    val dnsServers: List<String>,
    /** 走校内（服务端）DNS 的域名通配规则；空规则或包含 `*` 表示匹配全部域名。 */
    val dnsFilter: List<String>,
    /** 服务端静态 hosts：小写域名 → IPv4。 */
    val dnsHosts: Map<String, String>,
    val source: String? = null,
)

/** 纯 IPv4 地址/CIDR 与范围转换工具（无 Android 依赖，便于验证）。 */
object Ipv4Cidr {

    /** 解析点分 IPv4 为 0..0xFFFFFFFF 的无符号长整型；非法返回 null。 */
    fun parseIpv4(value: String): Long? {
        val parts = value.trim().split('.')
        if (parts.size != 4) return null
        var result = 0L
        for (part in parts) {
            if (part.isEmpty() || part.length > 3 || !part.all { it.isDigit() }) return null
            val n = part.toIntOrNull() ?: return null
            if (n !in 0..255) return null
            result = (result shl 8) or n.toLong()
        }
        return result
    }

    fun isValidIpv4(value: String): Boolean = parseIpv4(value) != null

    fun toIpv4(value: Long): String {
        val v = value and 0xFFFFFFFFL
        return "${(v ushr 24) and 0xFF}.${(v ushr 16) and 0xFF}.${(v ushr 8) and 0xFF}.${v and 0xFF}"
    }

    /** 掩码（如 255.255.0.0）转前缀长度；非法或非连续掩码返回 null。 */
    fun netmaskToPrefix(mask: String): Int? {
        val v = parseIpv4(mask) ?: return null
        val inv = v.inv() and 0xFFFFFFFFL
        // 连续高位 1 掩码：取反后应为连续低位 1（inv & (inv + 1) == 0）
        if ((inv and (inv + 1)) != 0L) return null
        return 32 - java.lang.Long.numberOfTrailingZeros(inv + 1)
    }

    /** 把 `a.b.c.d/len` 或 `a.b.c.d/255.255.0.0` 规范化为网络地址 CIDR；非法返回 null。 */
    fun normalizeCidr(value: String): String? {
        val s = value.trim()
        val slash = s.indexOf('/')
        if (slash <= 0) return null
        val ip = parseIpv4(s.substring(0, slash)) ?: return null
        val suffix = s.substring(slash + 1).trim()
        val prefix = if (suffix.contains('.')) netmaskToPrefix(suffix) else suffix.toIntOrNull()?.takeIf { it in 0..32 }
        prefix ?: return null
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        return "${toIpv4(ip and mask)}/$prefix"
    }

    /** 该 CIDR 是否落在 127.0.0.0/8 回环段内（网络地址首字节为 127 且前缀 >= 8）。 */
    fun isLoopbackCidr(cidr: String): Boolean {
        val s = cidr.trim()
        val slash = s.indexOf('/')
        if (slash <= 0) return s.startsWith("127.")
        val ip = parseIpv4(s.substring(0, slash)) ?: return false
        val prefix = s.substring(slash + 1).toIntOrNull() ?: return false
        return prefix >= 8 && ((ip ushr 24) and 0xFF) == 127L
    }

    /** 将闭区间 [from, to] 转为最小 IPv4 CIDR 集合（标准二分对齐算法），排除 127.0.0.0/8。 */
    fun rangeToCidrs(from: String, to: String): List<String> {
        val start = parseIpv4(from) ?: return emptyList()
        val end = parseIpv4(to) ?: return emptyList()
        if (start > end) return emptyList()
        val out = mutableListOf<String>()
        val lo127 = parseIpv4("127.0.0.0") ?: return emptyList()
        val hi127 = parseIpv4("127.255.255.255") ?: return emptyList()
        fun chunk(a: Long, b: Long) {
            var cur = a
            while (cur <= b) {
                val remaining = b - cur + 1
                val align = if (cur == 0L) (1L shl 32) else (cur and -cur)
                var size = if (align > (1L shl 32)) (1L shl 32) else align
                while (size > remaining) size = size shr 1
                val prefix = 32 - java.lang.Long.numberOfTrailingZeros(size)
                out.add("${toIpv4(cur)}/$prefix")
                cur += size
            }
        }
        if (end < lo127 || start > hi127) {
            chunk(start, end)
        } else {
            if (start < lo127) chunk(start, lo127 - 1)
            if (end > hi127) chunk(hi127 + 1, end)
        }
        return out
    }
}

/** 兼容解析 `/por/rclist.csp`、`/por/conf.csp` 的服务端配置。 */
object VpnServerConfigParser {

    private const val CONF_DNS_DEFAULT = "*"

    /**
     * 解析 rclist.csp（及可选 conf.csp 作为 DNS 兜底）。
     * 解析失败时返回容错结果：仍尽量保留 DNS/域名规则，routes 可能为空（由服务层决定兜底全隧道）。
     */
    fun parseRclist(xml: String, confXml: String? = null, source: String? = "rclist.csp"): VpnServerConfig {
        val routes = ArrayList<String>()
        val dnsRaw = ArrayList<String>()
        val filterRaw = ArrayList<String>()
        val dataRaw = ArrayList<String>()

        val doc = parseDom(xml)
        if (doc != null) {
            val rcNodes = ArrayList<Element>()
            collectElements(doc, "rc", rcNodes)
            for (rc in rcNodes) {
                rc.getAttribute("host")?.takeIf { it.isNotBlank() }?.let { parseHostAttr(it, routes) }
                val ipsNodes = ArrayList<Element>()
                collectElements(rc, "ips", ipsNodes)
                for (ips in ipsNodes) {
                    val from = firstChildText(ips, "host_from")
                    val to = firstChildText(ips, "host_to")
                    if (!from.isNullOrBlank() && !to.isNullOrBlank()) {
                        Ipv4Cidr.rangeToCidrs(from, to).forEach { routes.add(it) }
                    }
                }
            }
            val dnsNodes = ArrayList<Element>()
            collectElements(doc, "dns", dnsNodes)
            for (dns in dnsNodes) {
                dns.getAttribute("dnsserver")?.takeIf { it.isNotBlank() }?.let { dnsRaw.add(it) }
                dns.getAttribute("filter")?.takeIf { it.isNotBlank() }?.let { filterRaw.add(it) }
                dns.getAttribute("data")?.takeIf { it.isNotBlank() }?.let { dataRaw.add(it) }
                collectText(dns, "dnsserver", dnsRaw)
                collectText(dns, "filter", filterRaw)
                collectText(dns, "data", dataRaw)
            }
        } else {
            // XML 无法解析时用正则兜底（属性格式或元素格式的常见片段）。
            parseWithRegex(xml, routes, dnsRaw, filterRaw, dataRaw)
        }

        var dnsServers = normalizeDnsServers(dnsRaw)
        if (dnsServers.isEmpty() && !confXml.isNullOrBlank()) {
            dnsServers = parseConfDns(confXml)
        }
        val filter = parseFilter(filterRaw)
        val hosts = parseHosts(dataRaw)
        return VpnServerConfig(
            routes = normalizeRoutes(routes),
            dnsServers = dnsServers,
            dnsFilter = filter,
            dnsHosts = hosts,
            source = source,
        )
    }

    /** 从 conf.csp 提取 `iptunDns` / `iptunDnsBak` 属性（或同名元素）作为 DNS 兜底。 */
    fun parseConfDns(xml: String): List<String> {
        if (xml.isBlank()) return emptyList()
        val raw = ArrayList<String>()
        val attrRegex = Regex("""(?i)iptunDnsBak\s*=\s*["']([^"']*)["']|iptunDns\s*=\s*["']([^"']*)["']""")
        attrRegex.findAll(xml).forEach { m ->
            val v = m.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: ""
            if (v.isNotBlank()) raw.add(v)
        }
        val elemRegex = Regex("""(?is)<iptunDns(?:Bak)?[^>]*>(.*?)</iptunDns(?:Bak)?>""")
        elemRegex.findAll(xml).forEach { m -> raw.add(m.groupValues[1]) }
        return normalizeDnsServers(raw)
    }

    /** 解析 `;` 分隔的 DNS 列表，去端口、校验 IPv4、去重保序。 */
    fun normalizeDnsServers(chunks: List<String>): List<String> {
        val ordered = LinkedHashSet<String>()
        for (chunk in chunks) {
            chunk.split(';', ',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { item ->
                val host = item.substringBefore(':').trim()
                if (Ipv4Cidr.isValidIpv4(host)) ordered.add(host)
            }
        }
        return ordered.toList()
    }

    /** 解析 `<Dns><filter>`：`;` 分隔，去空项；为空视为 `*`（匹配全部域名）。 */
    fun parseFilter(chunks: List<String>): List<String> {
        val rules = LinkedHashSet<String>()
        for (chunk in chunks) {
            chunk.split(';').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.forEach { rules.add(it) }
        }
        return if (rules.isEmpty()) listOf(CONF_DNS_DEFAULT) else rules.toList()
    }

    /** 解析 `<Dns><data>`：`id:域名:IP` 或 `id#域名#IP`，返回 域名→IP。 */
    fun parseHosts(chunks: List<String>): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (chunk in chunks) {
            chunk.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { entry ->
                val parts = entry.split(':', '#').map { it.trim() }
                val domain: String
                val ip: String
                if (parts.size >= 3) {
                    domain = parts[1]
                    ip = parts[2]
                } else if (parts.size == 2) {
                    domain = parts[0]
                    ip = parts[1]
                } else {
                    return@forEach
                }
                val key = domain.trimEnd('.').lowercase()
                if (key.isNotEmpty() && Ipv4Cidr.isValidIpv4(ip)) map[key] = ip
            }
        }
        return map
    }

    /** 解析 `Rc` 的 `host` 属性（`;` 分隔）：范围 `a~b`、CIDR `a/len`、`a/mask`、单 IP；域名/URL 忽略。 */
    fun parseHostAttr(host: String, out: MutableList<String>) {
        for (raw in host.split(';')) {
            val token = raw.trim()
            if (token.isEmpty()) continue
            if (token.contains("://") || token.contains('#')) continue
            if (token.contains('~')) {
                val pair = token.split('~', limit = 2)
                if (pair.size == 2) Ipv4Cidr.rangeToCidrs(pair[0].trim(), pair[1].trim()).forEach { out.add(it) }
                continue
            }
            if (token.contains('/')) {
                Ipv4Cidr.normalizeCidr(token)?.let { out.add(it) }
                continue
            }
            if (Ipv4Cidr.isValidIpv4(token)) out.add("$token/32")
            // 其余（域名条目等）忽略
        }
    }

    private fun normalizeRoutes(routes: List<String>): List<String> {
        val ordered = LinkedHashSet<String>()
        for (r in routes) {
            val norm = Ipv4Cidr.normalizeCidr(r) ?: continue
            if (Ipv4Cidr.isLoopbackCidr(norm)) continue
            ordered.add(norm)
        }
        return ordered.toList()
    }

    private fun parseDom(xml: String): org.w3c.dom.Document? = runCatching {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        val builder = factory.newDocumentBuilder()
        builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        builder.parse(InputSource(StringReader(xml.trim())))
    }.getOrNull()

    private fun collectElements(node: Node, tag: String, out: MutableList<Element>) {
        if (node is Element && node.tagName.equals(tag, ignoreCase = true)) out.add(node)
        val children = node.childNodes
        for (i in 0 until children.length) collectElements(children.item(i), tag, out)
    }

    private fun firstChildText(parent: Element, tag: String): String? {
        var found: String? = null
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child is Element && child.tagName.equals(tag, ignoreCase = true)) {
                val text = child.textContent?.trim()
                if (!text.isNullOrEmpty()) {
                    found = text
                    break
                }
            }
        }
        return found
    }

    private fun collectText(parent: Element, tag: String, out: MutableList<String>) {
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child is Element && child.tagName.equals(tag, ignoreCase = true)) {
                val text = child.textContent?.trim()
                if (!text.isNullOrEmpty()) out.add(text)
            }
        }
    }

    private fun parseWithRegex(
        xml: String,
        routes: MutableList<String>,
        dnsRaw: MutableList<String>,
        filterRaw: MutableList<String>,
        dataRaw: MutableList<String>,
    ) {
        val hostFromTo = Regex("""(?is)<host_from>\s*([^<]+?)\s*</host_from>\s*<host_to>\s*([^<]+?)\s*</host_to>""")
        hostFromTo.findAll(xml).forEach { m ->
            Ipv4Cidr.rangeToCidrs(m.groupValues[1], m.groupValues[2]).forEach { routes.add(it) }
        }
        val hostAttr = Regex("""(?i)\bhost\s*=\s*["']([^"']*)["']""")
        hostAttr.findAll(xml).forEach { m -> parseHostAttr(m.groupValues[1], routes) }
        val dnsAttr = Regex("""(?i)\bdnsserver\s*=\s*["']([^"']*)["']""")
        dnsAttr.findAll(xml).forEach { m -> dnsRaw.add(m.groupValues[1]) }
        val filterAttr = Regex("""(?i)\bfilter\s*=\s*["']([^"']*)["']""")
        filterAttr.findAll(xml).forEach { m -> filterRaw.add(m.groupValues[1]) }
        val dataAttr = Regex("""(?i)\bdata\s*=\s*["']([^"']*)["']""")
        dataAttr.findAll(xml).forEach { m -> dataRaw.add(m.groupValues[1]) }
        val dnsTag = Regex("""(?is)<dnsserver[^>]*>(.*?)</dnsserver>""")
        dnsTag.findAll(xml).forEach { m -> dnsRaw.add(m.groupValues[1]) }
        val filterTag = Regex("""(?is)<filter[^>]*>(.*?)</filter>""")
        filterTag.findAll(xml).forEach { m -> filterRaw.add(m.groupValues[1]) }
        val dataTag = Regex("""(?is)<data[^>]*>(.*?)</data>""")
        dataTag.findAll(xml).forEach { m -> dataRaw.add(m.groupValues[1]) }
    }
}

/** 域名通配匹配：`*` 任意序列，`?` 单个字符，大小写不敏感；无规则或包含单字符 `*` 规则即匹配全部。 */
fun matchesDnsFilter(name: String?, rules: List<String>): Boolean {
    val cleaned = rules.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
    if (cleaned.isEmpty() || cleaned.contains("*")) return true
    val n = name?.trim()?.trimEnd('.')?.lowercase()
    if (n.isNullOrEmpty()) return false
    return cleaned.any { wildcardMatch(it, n) }
}

private fun wildcardMatch(pattern: String, text: String): Boolean {
    var p = 0
    var t = 0
    var star = -1
    var match = 0
    while (t < text.length) {
        if (p < pattern.length && (pattern[p] == '?' || pattern[p] == text[t])) {
            p++
            t++
        } else if (p < pattern.length && pattern[p] == '*') {
            star = p
            match = t
            p++
        } else if (star != -1) {
            p = star + 1
            match++
            t = match
        } else {
            return false
        }
    }
    while (p < pattern.length && pattern[p] == '*') p++
    return p == pattern.length
}
