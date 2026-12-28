package io.github.xinya28.Nh.feature.auth

import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import java.io.BufferedInputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 本机回环 HTTP 回调服务（仅监听 127.0.0.1，自动分配端口）。
 *
 * 用于接收 CAS 登录成功后对 `service=http://127.0.0.1:<port>/callback` 的
 * `?ticket=ST-...` 重定向。不依赖第三方库，纯 `java.net.ServerSocket` 实现。
 */
class LoopbackCallbackServer(
    private val path: String = "/callback",
) {
    private var serverSocket: ServerSocket? = null
    private var worker: Thread? = null
    private val stopped = AtomicBoolean(false)
    private val ticketLatch = CountDownLatch(1)

    @Volatile
    private var receivedTicket: String = ""

    /** 最近一次登录失败/无票据回调的内容（仅用于状态提示）。 */
    @Volatile
    var lastError: String = ""
        private set

    val port: Int
        get() = serverSocket?.localPort ?: -1

    val serviceUrl: String
        get() = "http://127.0.0.1:$port$path"

    /** 启动监听；成功返回 true。 */
    fun start(): Boolean {
        if (serverSocket != null) return true
        return try {
            val ss = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
            ss.soTimeout = 500
            serverSocket = ss
            worker = Thread({ acceptLoop(ss) }, "cas-loopback-server").apply {
                isDaemon = true
                start()
            }
            true
        } catch (e: Exception) {
            lastError = e.message.orEmpty()
            false
        }
    }

    /** 等待 ticket；超时返回 null。 */
    fun awaitTicket(timeoutMs: Long): String? {
        val ok = ticketLatch.await(timeoutMs, TimeUnit.MILLISECONDS)
        return if (ok) receivedTicket.takeIf { it.isNotBlank() } else null
    }

    fun stop() {
        stopped.set(true)
        runCatching { serverSocket?.close() }
        serverSocket = null
        worker?.interrupt()
        worker = null
    }

    private fun acceptLoop(ss: ServerSocket) {
        while (!stopped.get()) {
            val socket = try {
                ss.accept()
            } catch (e: SocketTimeoutException) {
                continue
            } catch (e: Exception) {
                if (stopped.get()) break
                continue
            }
            runCatching { handle(socket) }
            runCatching { socket.close() }
        }
    }

    private fun handle(socket: java.net.Socket) {
        socket.soTimeout = 3000
        val input = BufferedInputStream(socket.getInputStream())
        val raw = StringBuilder()
        while (raw.length < 8192) {
            val b = input.read()
            if (b < 0) break
            raw.append(b.toChar())
            if (raw.endsWith("\r\n\r\n") || raw.endsWith("\n\n")) break
        }
        val requestLine = raw.toString().lineSequence().firstOrNull().orEmpty()
        val target = requestLine.split(" ").getOrNull(1).orEmpty()
        val reqPath = target.substringBefore('?')
        val query = target.substringAfter('?', "")
        if (reqPath != path && !reqPath.startsWith(path)) {
            respond(socket.getOutputStream(), 204, "text/plain; charset=utf-8", "")
            return
        }
        val params = query.split('&').mapNotNull { pair ->
            if (pair.isBlank()) return@mapNotNull null
            val k = URLDecoder.decode(pair.substringBefore('='), "UTF-8")
            val v = URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
            k to v
        }.toMap()
        val ticket = params["ticket"].orEmpty().trim()
        if (ticket.isNotEmpty()) {
            receivedTicket = ticket
            ticketLatch.countDown()
            val html = """
                <!doctype html><html><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width,initial-scale=1">
                <title>${AppStrings.get(R.string.auth_loopback_success_title)}</title></head>
                <body style="font-family:sans-serif;text-align:center;padding:48px 16px">
                <h2>${AppStrings.get(R.string.auth_loopback_success_title)}</h2><p>${AppStrings.get(R.string.auth_loopback_success_body)}</p></body></html>
            """.trimIndent()
            respond(socket.getOutputStream(), 200, "text/html; charset=utf-8", html)
        } else {
            lastError = params["error"].orEmpty().ifBlank { AppStrings.get(R.string.auth_loopback_no_ticket) }
            val html = """
                <!doctype html><html><head><meta charset="utf-8">
                <title>${AppStrings.get(R.string.auth_loopback_failed_title)}</title></head>
                <body style="font-family:sans-serif;text-align:center;padding:48px 16px">
                <h2>${AppStrings.get(R.string.auth_loopback_failed_title)}</h2><p>${AppStrings.get(R.string.auth_loopback_failed_body)}</p></body></html>
            """.trimIndent()
            respond(socket.getOutputStream(), 200, "text/html; charset=utf-8", html)
        }
    }

    private fun respond(out: OutputStream, code: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 $code ${if (code == 200) "OK" else "No Content"}\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.UTF_8))
        if (bytes.isNotEmpty()) out.write(bytes)
        out.flush()
    }
}
