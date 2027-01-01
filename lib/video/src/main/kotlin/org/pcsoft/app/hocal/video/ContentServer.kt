/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.video

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.HexFormat
import java.util.concurrent.Executors

/**
 * Serves one [ContentSource] over HTTP to FFmpeg: on the loopback address only, under an address with a random token,
 * with ranges so that FFmpeg can seek, and to several connections at once. [close] ends it; its address is invalid
 * afterwards.
 */
internal class ContentServer(private val content: ContentSource) : AutoCloseable {

    private val path = "/" + HexFormat.of().formatHex(ByteArray(TOKEN_LENGTH).also(SecureRandom()::nextBytes))

    private val threads = Executors.newCachedThreadPool { task ->
        Thread(task, "hocal-content-server").apply { isDaemon = true }
    }

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getByName(HOST), 0), 0).apply {
        createContext("/", this@ContentServer::handle)
        executor = threads
        start()
    }

    /** The address the content is read from. */
    val address: String = "http://$HOST:${server.address.port}$path"

    override fun close() {
        server.stop(0)
        threads.shutdownNow()
    }

    private fun handle(exchange: HttpExchange) {
        try {
            respond(exchange)
        } catch (_: IOException) {
            // FFmpeg closes a connection as soon as it has what it needs; a content that cannot be read ends it as well.
        } finally {
            runCatching { exchange.close() }
        }
    }

    private fun respond(exchange: HttpExchange) {
        if (exchange.requestURI.path != path) return exchange.sendResponseHeaders(NOT_FOUND, NO_BODY)
        if (exchange.requestMethod != "GET") return exchange.sendResponseHeaders(BAD_METHOD, NO_BODY)

        val size = content.size
        val range = exchange.requestHeaders.getFirst("Range")?.let { RANGE.matchEntire(it.trim()) }
        var start = 0L
        var end = size - 1
        if (range != null) {
            val (first, last) = range.destructured
            if (first.isEmpty()) {
                // The last so many bytes.
                start = maxOf(0, size - (last.toLongOrNull() ?: 0))
            } else {
                start = first.toLongOrNull() ?: size
                end = minOf(end, last.toLongOrNull() ?: end)
            }
            if (start > end) {
                exchange.responseHeaders.set("Content-Range", "bytes */$size")
                return exchange.sendResponseHeaders(UNSATISFIABLE, NO_BODY)
            }
            exchange.responseHeaders.set("Content-Range", "bytes $start-$end/$size")
        }

        exchange.responseHeaders.set("Accept-Ranges", "bytes")
        exchange.responseHeaders.set("Content-Type", "application/octet-stream")
        val length = end - start + 1
        exchange.sendResponseHeaders(if (range == null) OK else PARTIAL, if (length == 0L) NO_BODY else length)
        if (length > 0) send(exchange, start, length)
    }

    private fun send(exchange: HttpExchange, start: Long, length: Long) {
        val buffer = ByteArray(BUFFER_SIZE)
        try {
            content.open().use { channel ->
                channel.position(start)
                var left = length
                while (left > 0) {
                    val count = channel.read(ByteBuffer.wrap(buffer, 0, minOf(left, buffer.size.toLong()).toInt()))
                    if (count < 0) throw IOException("The content ends before its size")
                    exchange.responseBody.write(buffer, 0, count)
                    left -= count
                }
            }
        } finally {
            buffer.fill(0)
        }
    }

    private companion object {
        const val HOST = "127.0.0.1"
        const val TOKEN_LENGTH = 32
        const val BUFFER_SIZE = 64 * 1024

        const val OK = 200
        const val PARTIAL = 206
        const val NOT_FOUND = 404
        const val BAD_METHOD = 405
        const val UNSATISFIABLE = 416
        const val NO_BODY = -1L

        val RANGE = Regex("""bytes=(\d*)-(\d*)""")
    }
}
