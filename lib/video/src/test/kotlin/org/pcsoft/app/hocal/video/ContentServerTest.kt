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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Duration
import java.util.concurrent.CompletableFuture

/**
 * Tests of [ContentServer] over real connections of the local machine.
 */
class ContentServerTest {

    @TempDir
    lateinit var folder: Path

    private val bytes = ByteArray(200_000) { (it % 251).toByte() }

    private val client = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build()

    private fun source(): ContentSource {
        val file = Files.write(folder.resolve("content.bin"), bytes)
        return object : ContentSource {
            override val size: Long = bytes.size.toLong()

            override fun open(): SeekableByteChannel = FileChannel.open(file, StandardOpenOption.READ)
        }
    }

    private fun request(address: String, range: String? = null): HttpRequest {
        val request = HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(10))
        if (range != null) request.header("Range", range)
        return request.build()
    }

    private fun get(address: String, range: String? = null) =
        client.send(request(address, range), HttpResponse.BodyHandlers.ofByteArray())

    /** Use case: the whole content is served under the address with the token, on the loopback interface only. */
    @Test
    fun `the whole content is served`() {
        ContentServer(source()).use { server ->
            val response = get(server.address)

            assertTrue(server.address.startsWith("http://127.0.0.1:"))
            assertEquals(200, response.statusCode())
            assertEquals("bytes", response.headers().firstValue("Accept-Ranges").get())
            assertArrayEquals(bytes, response.body())
        }
    }

    /** Use case: a range is served, with an open end, as the last bytes and with an end behind the content. */
    @Test
    fun `ranges are served`() {
        ContentServer(source()).use { server ->
            val middle = get(server.address, "bytes=100000-100009")
            assertEquals(206, middle.statusCode())
            assertEquals("bytes 100000-100009/200000", middle.headers().firstValue("Content-Range").get())
            assertArrayEquals(bytes.copyOfRange(100_000, 100_010), middle.body())

            assertArrayEquals(bytes.copyOfRange(199_990, 200_000), get(server.address, "bytes=199990-").body())
            assertArrayEquals(bytes.copyOfRange(199_995, 200_000), get(server.address, "bytes=-5").body())
            assertArrayEquals(bytes.copyOfRange(199_998, 200_000), get(server.address, "bytes=199998-999999").body())
            assertEquals(416, get(server.address, "bytes=200000-").statusCode())
        }
    }

    /** Use case: several connections are served at once. */
    @Test
    fun `several connections are served at once`() {
        ContentServer(source()).use { server ->
            val responses = (0 until 6).map {
                client.sendAsync(request(server.address), HttpResponse.BodyHandlers.ofByteArray())
            }
            CompletableFuture.allOf(*responses.toTypedArray()).join()

            responses.forEach { assertArrayEquals(bytes, it.join().body()) }
        }
    }

    /** Use case: without the token nothing is served, and nothing but reading is allowed. */
    @Test
    fun `a wrong token is refused`() {
        ContentServer(source()).use { server ->
            val wrong = server.address.substringBeforeLast('/') + "/0123456789abcdef"
            assertEquals(404, get(wrong).statusCode())
            assertEquals(404, get(server.address + "x").statusCode())

            val post = HttpRequest.newBuilder(URI.create(server.address)).POST(HttpRequest.BodyPublishers.noBody()).build()
            assertEquals(405, client.send(post, HttpResponse.BodyHandlers.discarding()).statusCode())
        }
    }

    /** Use case: every server has a token of its own, and a closed one cannot be reached any more. */
    @Test
    fun `a closed server is gone`() {
        val first = ContentServer(source())
        ContentServer(source()).use { second ->
            assertTrue(first.address.substringAfterLast('/') != second.address.substringAfterLast('/'))
        }
        first.close()

        assertThrows(IOException::class.java) { get(first.address) }
    }
}
