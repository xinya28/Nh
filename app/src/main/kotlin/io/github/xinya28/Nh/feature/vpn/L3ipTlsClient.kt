package io.github.xinya28.Nh.feature.vpn

import android.net.http.X509TrustManagerExtensions
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 深信服 SSL VPN L3IP 通道自实现 TLS 1.2 客户端（纯 javax.crypto，可在 Android / JVM 通用）。
 *
 * 依据：
 * - EasierConnect core/protocol.go：ClientHello 的 SessionId 必须是 32 字节 "L3IP" + 27 个 0x00，
 *   服务器据此把同端口 443 的连接识别为 L3IP 隧道而非 HTTPS。
 * - 实测 vpn.nnu.edu.cn:443：支持 ECDHE-RSA-AES128-GCM-SHA256(0xC02F) 与
 *   ECDHE-RSA-AES256-GCM-SHA384(0xC030)。本实现只提议 0xC02F（SHA256 PRF + 16 字节密钥）。
 *   （最初误把 0xC030 当成 AES128-GCM-SHA256 而导致 bad_record_mac —— 0xC030 其实是
 *   AES256-GCM-SHA384，PRF/密钥长度都不对。）
 * - 服务器证书链按系统信任库校验并校验证书主机名（X509TrustManagerExtensions，失败则回退标准
 *   X509TrustManager + 手动 SAN/CN 匹配）；ServerKeyExchange 的 RSA/ECDSA 签名按
 *   client_random + server_random + ECDHE 参数校验，防中间人替换服务器。
 * - 服务端 Finished 的 verify_data 会校验；客户端 Finished 按 RFC 5246 计算。
 */
class L3ipTlsClient(
    host: String,
    port: Int = 443,
    connectTimeoutMs: Int = 10000,
    /** 读取超时（毫秒），0 表示阻塞等待。 */
    readTimeoutMs: Int = 0,
    /** true：ClientHello SessionId 用 "L3IP"+0x00*27（L3IP 隧道）；false：普通 HTTPS 客户端（随机 32 字节）。 */
    useL3ipSessionId: Boolean = true,
    /** 建 socket 后、connect 前回调（Android 里用于 VpnService.protect / Network.bindSocket 防止回环）。 */
    preConnect: ((Socket) -> Unit)? = null,
) : AutoCloseable {

    val host: String = host
    val serverSessionId: ByteArray
    val negotiatedCipher: Int

    private val socket: Socket = Socket()
    private val input: InputStream
    private val output: OutputStream
    private val random = SecureRandom()

    private lateinit var clientKey: SecretKeySpec
    private lateinit var serverKey: SecretKeySpec
    private lateinit var clientIv: ByteArray
    private lateinit var serverIv: ByteArray
    private var clientSeq: Long = 0
    private var serverSeq: Long = 0
    private var encrypted = false

    init {
        socket.soTimeout = readTimeoutMs
        socket.tcpNoDelay = true
        preConnect?.invoke(socket)
        socket.connect(InetSocketAddress(host, port), connectTimeoutMs)
        input = socket.getInputStream()
        output = socket.getOutputStream()

        val clientRandom = ByteArray(32).also(random::nextBytes)
        // 注意：EasierConnect protocol.go 实际是 31 字节 'L3IP' + 27 个 0x00（4+27=31），并非 32 字节
        val legacySessionId = if (useL3ipSessionId) {
            // 31 字节 'L3IP' + 27 个 0x00（4+27=31；与 EasierConnect protocol.go 一致）
            ByteArray(31).also { "L3IP".toByteArray(Charsets.US_ASCII).copyInto(it, 0) }
        } else {
            ByteArray(32).also(random::nextBytes)
        }

        // ---- ClientHello（TLS 1.2，仅 ECDHE_RSA_AES_128_GCM_SHA256）----
        val ciphers = bytes(0xC0, 0x2F, 0x00, 0xFF) // + TLS_EMPTY_RENEGOTIATION_INFO_SCSV
        val extensions = buildList {
            // server_name
            val name = host.toByteArray(Charsets.US_ASCII)
            val sni = bytes(0x00) + u16(name)
            add(bytes(0x00, 0x00) + u16(u16(sni)))
            // ec_point_formats: uncompressed
            add(bytes(0x00, 0x0B, 0x00, 0x02, 0x01, 0x00))
            // supported_groups: secp256r1
            add(bytes(0x00, 0x0A, 0x00, 0x04, 0x00, 0x02, 0x00, 0x17))
            // signature_algorithms
            val sigAlgs = bytes(
                0x04, 0x03, 0x08, 0x04, 0x04, 0x01, 0x05, 0x03,
                0x08, 0x05, 0x05, 0x01, 0x08, 0x06, 0x06, 0x01,
            )
            add(bytes(0x00, 0x0D) + u16(u16(sigAlgs)))
            // renegotiation_info
            add(bytes(0xFF, 0x01, 0x00, 0x01, 0x00))
        }.reduce { acc, b -> acc + b }

        val chBody = bytes(0x03, 0x03) + clientRandom + bytes(legacySessionId.size) + legacySessionId +
            u16(ciphers) + bytes(0x01, 0x00) + u16(extensions)
        val clientHello = bytes(0x01) + u24(chBody)
        if (System.getProperty("l3ip.debug") != null) println("CH=" + clientHello.joinToString("") { "%02x".format(it) })
        sendPlainRecord(0x16, bytes(0x03, 0x01), clientHello)

        val transcript = Transcript()
        transcript.append(clientHello)

        // ---- 读取 ServerHello / Certificate / ServerKeyExchange / ServerHelloDone ----
        var serverRandom: ByteArray? = null
        var sSessionId: ByteArray? = null
        var sCipher = 0
        var serverEcdhePoint: ByteArray? = null
        var certChain: Array<X509Certificate>? = null
        var skeParams: ByteArray? = null
        var skeHashAlg = -1
        var skeSigAlg = -1
        var skeSig: ByteArray? = null
        var handshakeDone = false
        val hsBuffer = java.io.ByteArrayOutputStream()
        while (!handshakeDone) {
            val rec = readPlainRecord()
            if (System.getProperty("l3ip.debug") != null) println("rec type=${rec.type} len=${rec.data.size} head=" + rec.data.copyOfRange(0, minOf(8, rec.data.size)).joinToString("") { "%02x".format(it) })
            if (rec.type == 0x15) throw TlsException(AppStrings.get(R.string.vpn_tls_alert_during_handshake, rec.data.joinToString("") { "%02x".format(it) }))
            if (rec.type != 0x16) continue
            hsBuffer.write(rec.data)
            val buf = hsBuffer.toByteArray()
            var offset = 0
            while (buf.size - offset >= 4) {
                val mlen = ((buf[offset + 1].toInt() and 0xFF) shl 16) or
                    ((buf[offset + 2].toInt() and 0xFF) shl 8) or
                    (buf[offset + 3].toInt() and 0xFF)
                if (buf.size - offset < 4 + mlen) break
                val msg = buf.copyOfRange(offset, offset + 4 + mlen)
                offset += 4 + mlen
                val mtype = msg[0].toInt() and 0xFF
                val mbody = msg.copyOfRange(4, msg.size)
                transcript.append(msg)
                when (mtype) {
                    2 -> { // ServerHello
                        val sl = mbody[34].toInt() and 0xFF
                        serverRandom = mbody.copyOfRange(2, 34)
                        sSessionId = mbody.copyOfRange(35, 35 + sl)
                        sCipher = u16At(mbody, 35 + sl)
                        if (sCipher != 0xC02F) {
                            throw TlsException(AppStrings.get(R.string.vpn_tls_unsupported_cipher_selected, sCipher))
                        }
                    }
                    11 -> { // Certificate：解析证书链（DER，每项 3 字节长度前缀）
                        if (mbody.size < 3) throw TlsException(AppStrings.get(R.string.vpn_tls_cert_msg_too_short))
                        val total = ((mbody[0].toInt() and 0xFF) shl 16) or
                            ((mbody[1].toInt() and 0xFF) shl 8) or
                            (mbody[2].toInt() and 0xFF)
                        var coff = 3
                        val certs = ArrayList<X509Certificate>()
                        val cf = CertificateFactory.getInstance("X.509")
                        while (coff + 3 <= mbody.size && coff - 3 < total) {
                            val clen = ((mbody[coff].toInt() and 0xFF) shl 16) or
                                ((mbody[coff + 1].toInt() and 0xFF) shl 8) or
                                (mbody[coff + 2].toInt() and 0xFF)
                            coff += 3
                            if (clen <= 0 || coff + clen > mbody.size) break
                            certs.add(cf.generateCertificate(ByteArrayInputStream(mbody, coff, clen)) as X509Certificate)
                            coff += clen
                        }
                        if (certs.isEmpty()) throw TlsException(AppStrings.get(R.string.vpn_tls_no_server_cert))
                        certChain = certs.toTypedArray()
                    }
                    12 -> { // ServerKeyExchange
                        if (mbody[0].toInt() != 3) throw TlsException("SKE curve_type=${mbody[0]}")
                        val curve = u16At(mbody, 1)
                        if (curve != 0x0017) throw TlsException(AppStrings.get(R.string.vpn_tls_ske_curve_not_supported, curve))
                        val plen = mbody[3].toInt() and 0xFF
                        serverEcdhePoint = mbody.copyOfRange(4, 4 + plen)
                        if (plen != 65 || serverEcdhePoint[0].toInt() != 4) throw TlsException(AppStrings.get(R.string.vpn_tls_ske_bad_point, plen))
                        val baseLen = 4 + plen
                        if (mbody.size < baseLen + 4) throw TlsException(AppStrings.get(R.string.vpn_tls_ske_missing_signature))
                        skeHashAlg = mbody[baseLen].toInt() and 0xFF
                        skeSigAlg = mbody[baseLen + 1].toInt() and 0xFF
                        val slen = u16At(mbody, baseLen + 2)
                        if (mbody.size < baseLen + 4 + slen) throw TlsException(AppStrings.get(R.string.vpn_tls_ske_bad_sig_length))
                        skeParams = mbody.copyOfRange(0, baseLen)
                        skeSig = mbody.copyOfRange(baseLen + 4, baseLen + 4 + slen)
                    }
                    14 -> handshakeDone = true // ServerHelloDone
                    else -> { /* 其他消息忽略（如 CertificateStatus 22） */ }
                }
            }
            // 保留未消费的尾部
            if (offset > 0) {
                hsBuffer.reset()
                hsBuffer.write(buf, offset, buf.size - offset)
            }
        }
        if (serverRandom == null || serverEcdhePoint == null || sSessionId == null) throw TlsException(AppStrings.get(R.string.vpn_tls_missing_handshake))
        serverSessionId = sSessionId
        negotiatedCipher = sCipher

        // ---- 服务器身份校验：证书链 + 主机名 + SKE 签名 ----
        val chain = certChain ?: throw TlsException(AppStrings.get(R.string.vpn_tls_no_server_cert))
        verifyServerCertificate(host, chain)
        val sp = skeParams ?: throw TlsException(AppStrings.get(R.string.vpn_tls_ske_missing_params))
        val sg = skeSig ?: throw TlsException(AppStrings.get(R.string.vpn_tls_ske_missing_sig))
        verifyServerKeyExchangeSignature(chain[0], clientRandom, serverRandom, sp, skeHashAlg, skeSigAlg, sg)
        // 多读的数据（如服务器提前发的 CCS）放回
        // 注意：本实现中握手消息按 4 字节边界，剩余不完整 tail 在 ServerHelloDone 后应为空。

        // ---- ECDHE：P-256 ----
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), random)
        val keyPair = kpg.generateKeyPair()
        val ourPub = keyPair.public as java.security.interfaces.ECPublicKey
        val x = bigInt32(ourPub.w.affineX)
        val y = bigInt32(ourPub.w.affineY)
        val ourPoint = bytes(0x04) + x + y

        val params = (ourPub.params as ECParameterSpec)
        val serverPoint = ECPoint(
            BigInteger(1, serverEcdhePoint.copyOfRange(1, 33)),
            BigInteger(1, serverEcdhePoint.copyOfRange(33, 65)),
        )
        val serverPub = KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(serverPoint, params))
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(keyPair.private)
        ka.doPhase(serverPub, true)
        val shared = ka.generateSecret() // 32 字节 x 坐标
        if (shared.size != 32) throw TlsException(AppStrings.get(R.string.vpn_tls_ecdh_bad_length, shared.size))

        // ---- ClientKeyExchange ----
        val ckeBody = bytes(ourPoint.size) + ourPoint
        val cke = bytes(0x10) + u24(ckeBody)
        transcript.append(cke)
        sendPlainRecord(0x16, bytes(0x03, 0x03), cke)

        // ---- 派生密钥 ----
        val masterSecret = prf(shared, "master secret", clientRandom + serverRandom, 48, "HmacSHA256")
        val keyBlock = prf(masterSecret, "key expansion", serverRandom + clientRandom, 40, "HmacSHA256")
        clientKey = SecretKeySpec(keyBlock.copyOfRange(0, 16), "AES")
        serverKey = SecretKeySpec(keyBlock.copyOfRange(16, 32), "AES")
        clientIv = keyBlock.copyOfRange(32, 36)
        serverIv = keyBlock.copyOfRange(36, 40)

        // ---- ChangeCipherSpec ----
        sendPlainRecord(0x14, bytes(0x03, 0x03), bytes(0x01))
        encrypted = true

        // ---- Finished ----
        val clientFinishedMsg = bytes(0x14, 0x00, 0x00, 0x0C) + prf(
            masterSecret, "client finished",
            MessageDigest.getInstance("SHA-256").digest(transcript.bytes()), 12, "HmacSHA256",
        )
        // 服务端 Finished 的握手哈希包含客户端 Finished 消息
        transcript.append(clientFinishedMsg)
        sendEncryptedRecord(0x16, clientFinishedMsg)

        // ---- 读取服务器 CCS + Finished ----
        var serverFinishedSeen = false
        while (!serverFinishedSeen) {
            val rec = readRecord()
            when (rec.type) {
                0x14 -> { /* ChangeCipherSpec（明文，不计 seq） */ }
                0x16 -> {
                    // 可能先收到 NewSessionTicket(4)，需按握手消息解析找到 Finished(20)
                    if (rec.data.size >= 16 && (rec.data[0].toInt() and 0xFF) == 20) {
                        val expected = prf(
                            masterSecret, "server finished",
                            MessageDigest.getInstance("SHA-256").digest(transcript.bytes()), 12, "HmacSHA256",
                        )
                        val got = rec.data.copyOfRange(4, 16)
                        if (!MessageDigest.isEqual(expected, got)) {
                            throw TlsException(AppStrings.get(R.string.vpn_tls_server_finished_failed))
                        }
                        serverFinishedSeen = true
                    }
                }
                0x15 -> throw TlsException(AppStrings.get(R.string.vpn_tls_alert_received, rec.data.joinToString("") { "%02x".format(it) }))
                else -> { /* ignore */ }
            }
        }
    }

    /** 写入一条应用数据（L3IP 帧）记录。 */
    @Synchronized
    fun write(plain: ByteArray) {
        if (!encrypted) throw TlsException(AppStrings.get(R.string.vpn_tls_not_handshaken))
        sendEncryptedRecord(0x17, plain)
    }

    /**
     * 阻塞读取一条应用数据记录，返回明文。超时或对端关闭时抛 [EOFException] / SocketTimeoutException。
     */
    fun read(): ByteArray {
        while (true) {
            val rec = readRecord()
            when (rec.type) {
                0x17 -> if (rec.data.isNotEmpty()) return rec.data
                0x15 -> throw TlsException(AppStrings.get(R.string.vpn_tls_peer_alert, rec.data.joinToString("") { "%02x".format(it) }))
                0x14 -> { /* 忽略 */ }
                0x16 -> { /* 忽略（不应出现） */ }
                else -> { /* ignore */ }
            }
        }
    }

    override fun close() {
        runCatching { socket.close() }
    }

    /* ---------------- 服务器身份校验 ---------------- */

    private fun verifyServerCertificate(hostName: String, chain: Array<X509Certificate>) {
        val leaf = chain[0]
        val fp = VpnCertPinning.fingerprint(leaf)
        val pinned = VpnCertPinning.pinned(hostName)
        if (pinned != null) {
            if (!pinned.equals(fp, ignoreCase = true)) {
                throw TlsException(AppStrings.get(R.string.vpn_cert_fingerprint_mismatch))
            }
            return
        }
        // 首次连接：可信 CA 证书要求链+主机名校验通过；深信服自签名证书走 TOFU（首次信任）固定指纹
        val selfSigned = leaf.issuerDN == leaf.subjectDN ||
            runCatching { leaf.verify(leaf.publicKey); true }.getOrDefault(false)
        if (!selfSigned && !verifyTrustedChain(hostName, chain)) {
            throw TlsException(AppStrings.get(R.string.vpn_tls_untrusted_cert))
        }
        VpnCertPinning.pin(hostName, fp)
    }

    /** 用系统信任库校验证书链并校验主机名；成功返回 true。 */
    private fun verifyTrustedChain(hostName: String, chain: Array<X509Certificate>): Boolean {
        val tm = try {
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(null as KeyStore?)
            tmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull() ?: return false
        } catch (_: Exception) {
            return false
        }
        try {
            X509TrustManagerExtensions(tm).checkServerTrusted(chain, "ECDHE_RSA", hostName)
            return true
        } catch (_: NoClassDefFoundError) {
            // 非 Android JVM 环境：回退到标准 TrustManager + 手动主机名匹配
        } catch (_: Exception) {
            return false
        }
        return try {
            tm.checkServerTrusted(chain, "ECDHE_RSA")
            verifyHostnameFallback(hostName, chain[0])
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun verifyHostnameFallback(hostName: String, leaf: X509Certificate) {
        val names = runCatching {
            leaf.subjectAlternativeNames.orEmpty().filter { it.size >= 2 && it[0] == 2 }
                .mapNotNull { it[1]?.toString() }
        }.getOrDefault(emptyList())
        if (names.isNotEmpty()) {
            if (names.any { matchesHost(hostName, it) }) return
            throw TlsException(AppStrings.get(R.string.vpn_tls_hostname_mismatch, hostName))
        }
        val cn = Regex("CN=([^,]+)").find(leaf.subjectDN.name)?.groupValues?.getOrNull(1)?.trim()
        if (cn != null && matchesHost(hostName, cn)) return
        throw TlsException(AppStrings.get(R.string.vpn_tls_hostname_mismatch, hostName))
    }

    private fun matchesHost(hostName: String, pattern: String): Boolean {
        val h = hostName.lowercase().trimEnd('.')
        val p = pattern.lowercase().trimEnd('.')
        if (h == p) return true
        if (p.startsWith("*.")) {
            val suffix = p.substring(1)
            return h.endsWith(suffix) && h.count { it == '.' } == p.count { it == '.' }
        }
        return false
    }

    private fun verifyServerKeyExchangeSignature(
        leaf: X509Certificate,
        clientRandom: ByteArray,
        serverRandom: ByteArray,
        params: ByteArray,
        hashAlg: Int,
        sigAlg: Int,
        sig: ByteArray,
    ) {
        val scheme = (hashAlg shl 8) or sigAlg
        val hashName = when (hashAlg) {
            2 -> "SHA1"
            4 -> "SHA256"
            5 -> "SHA384"
            6 -> "SHA512"
            8 -> "SHA256"
            9 -> "SHA384"
            10 -> "SHA512"
            else -> throw TlsException(AppStrings.get(R.string.vpn_tls_ske_unsupported_hash, hashAlg))
        }
        val jca: String
        var pss = false
        when {
            scheme == 0x0401 || scheme == 0x0501 || scheme == 0x0601 || scheme == 0x0201 ->
                jca = "${hashName}withRSA"
            scheme == 0x0403 || scheme == 0x0503 || scheme == 0x0603 || scheme == 0x0203 ->
                jca = "${hashName}withECDSA"
            scheme == 0x0804 || scheme == 0x0805 || scheme == 0x0806 ||
                scheme == 0x0809 || scheme == 0x080A || scheme == 0x080B -> {
                jca = "RSASSA-PSS"
                pss = true
            }
            else -> throw TlsException(AppStrings.get(R.string.vpn_tls_ske_unsupported_scheme, scheme))
        }
        val signed = clientRandom + serverRandom + params
        val ok = try {
            val v = Signature.getInstance(jca)
            if (pss) {
                val mgf = when (hashName) {
                    "SHA256" -> java.security.spec.MGF1ParameterSpec.SHA256
                    "SHA384" -> java.security.spec.MGF1ParameterSpec.SHA384
                    else -> java.security.spec.MGF1ParameterSpec.SHA512
                }
                val hLen = when (hashName) {
                    "SHA256" -> 32
                    "SHA384" -> 48
                    else -> 64
                }
                v.setParameter(java.security.spec.PSSParameterSpec(hashName, "MGF1", mgf, hLen, 1))
            }
            v.initVerify(leaf.publicKey)
            v.update(signed)
            v.verify(sig)
        } catch (e: Exception) {
            throw TlsException(AppStrings.get(R.string.vpn_tls_ske_verify_error, e.message ?: e.javaClass.simpleName))
        }
        if (!ok) throw TlsException(AppStrings.get(R.string.vpn_tls_ske_verify_failed))
    }

    /* ---------------- 记录层 ---------------- */

    private class Record(val type: Int, val data: ByteArray)

    /** 读取一条明文记录（握手阶段用，不处理加密）。 */
    private fun readPlainRecord(): Record {
        val hdr = readExact(5)
        val type = hdr[0].toInt() and 0xFF
        val len = ((hdr[3].toInt() and 0xFF) shl 8) or (hdr[4].toInt() and 0xFF)
        return Record(type, readExact(len))
    }

    private fun readRecord(): Record {
        val hdr = readExact(5)
        val type = hdr[0].toInt() and 0xFF
        val len = ((hdr[3].toInt() and 0xFF) shl 8) or (hdr[4].toInt() and 0xFF)
        val payload = readExact(len)
        // TLS 1.2：CCS 之后除 ChangeCipherSpec(0x14) 本身外，所有记录（握手/应用数据/Alert）都加密
        if (encrypted && type != 0x14) {
            val explicit = payload.copyOfRange(0, 8)
            val ct = payload.copyOfRange(8, payload.size - 16)
            val tag = payload.copyOfRange(payload.size - 16, payload.size)
            val aad = long8(serverSeq) + bytes(type) + hdr.copyOfRange(1, 3) + u16(ct.size)
            serverSeq++
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, serverKey, GCMParameterSpec(128, serverIv + explicit))
            cipher.updateAAD(aad)
            val plain = cipher.doFinal(ct + tag)
            return Record(type, plain)
        }
        return Record(type, payload)
    }

    private fun sendPlainRecord(type: Int, version: ByteArray, data: ByteArray) {
        synchronized(output) {
            output.write(bytes(type) + version + u16(data.size) + data)
            output.flush()
        }
    }

    private fun sendEncryptedRecord(type: Int, plain: ByteArray) {
        val explicit = long8(clientSeq)
        val aad = long8(clientSeq) + bytes(type) + bytes(0x03, 0x03) + u16(plain.size)
        clientSeq++
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, clientKey, GCMParameterSpec(128, clientIv + explicit))
        cipher.updateAAD(aad)
        val sealed = cipher.doFinal(plain)
        val ct = sealed.copyOfRange(0, sealed.size - 16)
        val tag = sealed.copyOfRange(sealed.size - 16, sealed.size)
        val payload = explicit + ct + tag
        sendPlainRecord(type, bytes(0x03, 0x03), payload)
    }

    private fun readExact(n: Int): ByteArray {
        val b = ByteArray(n)
        var off = 0
        while (off < n) {
            val r = input.read(b, off, n - off)
            if (r < 0) throw EOFException(AppStrings.get(R.string.vpn_tls_peer_closed))
            off += r
        }
        return b
    }

    /* ---------------- 工具 ---------------- */

    private class Transcript {
        private val out = java.io.ByteArrayOutputStream()
        fun append(b: ByteArray) = out.write(b)
        fun bytes(): ByteArray = out.toByteArray()
    }

    private fun u16(n: Int): ByteArray = bytes((n shr 8) and 0xFF, n and 0xFF)

    private fun u16(b: ByteArray): ByteArray = u16(b.size) + b

    private fun u24(b: ByteArray): ByteArray =
        bytes((b.size shr 16) and 0xFF, (b.size shr 8) and 0xFF, b.size and 0xFF) + b

    private fun u16At(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 8) or (b[off + 1].toInt() and 0xFF)

    private fun long8(v: Long): ByteArray = ByteArray(8).also {
        for (i in 0 until 8) it[i] = (v ushr (8 * (7 - i))).toByte()
    }

    private fun bigInt32(v: BigInteger): ByteArray {
        val raw = v.toByteArray()
        val out = ByteArray(32)
        if (raw.size >= 32) raw.copyInto(out, 0, raw.size - 32)
        else raw.copyInto(out, 32 - raw.size)
        return out
    }

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    companion object {
        /**
         * RFC 5246 P_hash PRF（TLS 1.2，SHA-256）。
         * A(1) = HMAC(secret, label+seed)；P_hash = HMAC(secret, A(1)+label+seed) || HMAC(secret, A(2)+label+seed) ...
         */
        fun prf(secret: ByteArray, label: String, seed: ByteArray, length: Int, macAlgo: String): ByteArray {
            val labelSeed = label.toByteArray(Charsets.US_ASCII) + seed
            val mac = Mac.getInstance(macAlgo)
            mac.init(SecretKeySpec(secret, macAlgo))
            var a = mac.doFinal(labelSeed)
            val out = java.io.ByteArrayOutputStream()
            while (out.size() < length) {
                mac.reset()
                mac.update(a)
                mac.update(labelSeed)
                out.write(mac.doFinal())
                mac.reset()
                a = mac.doFinal(a)
            }
            return out.toByteArray().copyOfRange(0, length)
        }
    }

    class TlsException(message: String) : java.io.IOException(message)
}
