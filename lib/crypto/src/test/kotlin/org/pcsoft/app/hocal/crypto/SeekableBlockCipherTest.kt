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

package org.pcsoft.app.hocal.crypto

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.channels.ClosedChannelException
import java.nio.channels.FileChannel
import java.nio.channels.NonWritableChannelException
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * Tests of [SeekableBlockCipher], with blocks small enough to cross them often.
 */
class SeekableBlockCipherTest {

    @TempDir
    lateinit var folder: Path

    private val key = RecordCipher.newKey()
    private val cipher = SeekableBlockCipher(key, BLOCK)

    private fun content(size: Int) = ByteArray(size) { (it % 249).toByte() }

    private fun encrypt(plain: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        cipher.encryptingStream(output).use { it.write(plain) }
        return output.toByteArray()
    }

    private fun open(encrypted: ByteArray): SeekableByteChannel {
        val file = Files.createTempFile(folder, "content", ".bin")
        Files.write(file, encrypted)
        return cipher.decryptingChannel(FileChannel.open(file, StandardOpenOption.READ))
    }

    private fun SeekableByteChannel.read(from: Long, count: Int): ByteArray {
        position(from)
        val buffer = ByteBuffer.allocate(count)
        while (buffer.hasRemaining() && read(buffer) >= 0) {
            // Read until the wanted bytes are there or the content ends.
        }
        return buffer.array().copyOf(buffer.position())
    }

    /** Use case: content of any size is read back unchanged and tells its clear size. */
    @ParameterizedTest
    @ValueSource(ints = [0, 1, BLOCK - 1, BLOCK, BLOCK + 1, 3 * BLOCK, 3 * BLOCK + 5])
    fun `content is read back`(size: Int) {
        open(encrypt(content(size))).use { channel ->
            assertEquals(size.toLong(), channel.size())
            assertArrayEquals(content(size), channel.read(0, size + 1))
        }
    }

    /** Use case: any position is read directly, also across the border of two blocks and backwards. */
    @Test
    fun `any position is read`() {
        val plain = content(5 * BLOCK + 7)
        open(encrypt(plain)).use { channel ->
            assertArrayEquals(plain.copyOfRange(3 * BLOCK - 3, 3 * BLOCK + 9), channel.read(3L * BLOCK - 3, 12))
            assertArrayEquals(plain.copyOfRange(5, 10), channel.read(5, 5))
            assertArrayEquals(plain.copyOfRange(5 * BLOCK, plain.size), channel.read(5L * BLOCK, 100))
            assertEquals(5L * BLOCK + 7, channel.position())
            assertEquals(-1, channel.position(plain.size + 10L).read(ByteBuffer.allocate(1)))
        }
    }

    /** Use case: the encrypted form does not hold the content, and equal content looks different every time. */
    @Test
    fun `content is encrypted with a nonce of its own`() {
        val plain = "clear media content that must never reach the disk".toByteArray()

        val first = encrypt(plain)
        val second = encrypt(plain)

        assertFalse(String(first, Charsets.ISO_8859_1).contains("clear"))
        assertFalse(first.contentEquals(second))
    }

    /** Use case: a changed block is found when it is read, while other blocks can still be read. */
    @Test
    fun `a changed block is found`() {
        val encrypted = encrypt(content(3 * BLOCK))
        val changed = encrypted.copyOf()
        val inSecondBlock = SeekableBlockCipher.NONCE_LENGTH + BLOCK + TAG + 1
        changed[inSecondBlock] = (changed[inSecondBlock] + 1).toByte()

        open(changed).use { channel ->
            assertArrayEquals(content(BLOCK), channel.read(0, BLOCK))
            assertThrows(TamperedDataException::class.java) { channel.read(BLOCK.toLong(), 1) }
        }
    }

    /** Use case: a cut content is refused when it is opened, wherever it was cut. */
    @ParameterizedTest
    @ValueSource(ints = [0, 5, 20, SeekableBlockCipher.NONCE_LENGTH + BLOCK + TAG, SeekableBlockCipher.NONCE_LENGTH + BLOCK + TAG + 3])
    fun `a cut content is refused`(length: Int) {
        val encrypted = encrypt(content(3 * BLOCK))

        assertThrows(TamperedDataException::class.java) { open(encrypted.copyOf(length)).close() }
    }

    /** Use case: content of another key is refused. */
    @Test
    fun `another key cannot read`() {
        val file = Files.write(folder.resolve("foreign.bin"), encrypt(content(10)))

        SeekableBlockCipher(RecordCipher.newKey(), BLOCK).use { other ->
            FileChannel.open(file, StandardOpenOption.READ).use { channel ->
                assertThrows(TamperedDataException::class.java) { other.decryptingChannel(channel) }
            }
        }
    }

    /** Use case: the channel is read only and cannot be used after it was closed, which closes the source. */
    @Test
    fun `the channel is read only and closes its source`() {
        val file = Files.write(folder.resolve("content.bin"), encrypt(content(10)))
        val source = FileChannel.open(file, StandardOpenOption.READ)
        val channel = cipher.decryptingChannel(source)

        assertThrows(NonWritableChannelException::class.java) { channel.write(ByteBuffer.allocate(1)) }
        assertThrows(NonWritableChannelException::class.java) { channel.truncate(0) }
        assertThrows(IllegalArgumentException::class.java) { channel.position(-1) }
        assertTrue(channel.isOpen)
        channel.close()
        channel.close()

        assertFalse(channel.isOpen)
        assertFalse(source.isOpen)
        assertThrows(ClosedChannelException::class.java) { channel.read(ByteBuffer.allocate(1)) }
    }

    /** Use case: a closed cipher creates no stream and no channel any more; a key of a wrong length is refused. */
    @Test
    fun `a closed cipher and a wrong key are refused`() {
        cipher.close()

        assertThrows(IllegalStateException::class.java) { cipher.encryptingStream(ByteArrayOutputStream()) }
        assertThrows(IllegalArgumentException::class.java) { SeekableBlockCipher(ByteArray(16)) }
    }

    private companion object {
        const val BLOCK = 64
        const val TAG = 16
    }
}
