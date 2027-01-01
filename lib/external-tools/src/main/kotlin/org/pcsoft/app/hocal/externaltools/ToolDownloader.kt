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

package org.pcsoft.app.hocal.externaltools

import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** Downloads one file and computes its SHA-256 on the way. */
internal class ToolDownloader(private val connectTimeout: Duration, private val idleTimeout: Duration) {

    /**
     * Writes the content behind [url] into [target].
     *
     * @param onFraction called with how much is there, from 0 to 1, if the server tells the size
     * @return the SHA-256 of the written content as hexadecimal text
     * @throws IOException if the server refuses, the connection breaks or nothing arrives for [idleTimeout]
     */
    fun download(url: URI, target: Path, onFraction: (Double) -> Unit): String {
        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(connectTimeout)
            .build()
        try {
            val response = answerOf(client, url)
            return response.body().use { body ->
                if (response.statusCode() != 200) throw IOException("The server answers ${response.statusCode()} for $url")
                val size = response.headers().firstValueAsLong("content-length").orElse(-1)
                copy(body, target, size, onFraction)
            }
        } finally {
            // Not close(): that would wait for a connection that no longer delivers anything.
            client.shutdownNow()
        }
    }

    // A timeout of the request itself would limit the whole download on newer versions of Java.
    private fun answerOf(client: HttpClient, url: URI): HttpResponse<InputStream> {
        val pending = client.sendAsync(HttpRequest.newBuilder(url).build(), HttpResponse.BodyHandlers.ofInputStream())
        try {
            return pending.get(connectTimeout.toMillis(), TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            pending.cancel(true)
            throw IOException("The server does not answer for $url", e)
        } catch (e: ExecutionException) {
            throw IOException("The download of $url fails", e.cause)
        }
    }

    private fun copy(body: InputStream, target: Path, size: Long, onFraction: (Double) -> Unit): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val received = AtomicLong()
        val stalled = AtomicBoolean()
        val watchdog = Executors.newSingleThreadScheduledExecutor { task ->
            Thread(task, "hocal-download-watchdog").apply { isDaemon = true }
        }
        try {
            var seen = -1L
            // Nothing new within a whole period ends the download; closing the body releases the waiting read.
            watchdog.scheduleAtFixedRate({
                val current = received.get()
                if (current == seen) {
                    stalled.set(true)
                    body.close()
                }
                seen = current
            }, idleTimeout.toMillis(), idleTimeout.toMillis(), TimeUnit.MILLISECONDS)

            Files.newOutputStream(target).use { output ->
                val buffer = ByteArray(BUFFER_SIZE)
                var percent = -1
                while (true) {
                    val length = body.read(buffer)
                    if (length < 0) break
                    output.write(buffer, 0, length)
                    digest.update(buffer, 0, length)
                    val total = received.addAndGet(length.toLong())
                    if (size > 0) {
                        val now = (total * 100 / size).toInt().coerceAtMost(100)
                        if (now != percent) {
                            percent = now
                            onFraction(now / 100.0)
                        }
                    }
                }
            }
        } catch (e: IOException) {
            if (stalled.get()) throw IOException("Nothing has arrived for $idleTimeout", e)
            throw e
        } finally {
            watchdog.shutdownNow()
        }
        if (stalled.get()) throw IOException("Nothing has arrived for $idleTimeout")
        if (size >= 0 && received.get() != size) throw IOException("Only ${received.get()} of $size bytes have arrived")
        return HexFormat.of().formatHex(digest.digest())
    }

    private companion object {
        private const val BUFFER_SIZE = 64 * 1024
    }
}
