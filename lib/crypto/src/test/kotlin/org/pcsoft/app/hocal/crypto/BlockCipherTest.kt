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
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Tests of [BlockEncryptingOutputStream] and [BlockDecryptingInputStream].
 */
class BlockCipherTest {

    private companion object {
        const val BLOCK = CryptoParameters.BLOCK_SIZE
        const val TAG = 16
        val HEADER = "plain header".toByteArray()

        fun content(size: Int) = ByteArray(size) { (it % 249).toByte() }

        fun encrypt(plain: ByteArray): Pair<CryptoParameters, ByteArray> {
            val output = ByteArrayOutputStream()
            val key = KeyDerivation.createKey("secret".toCharArray())
            BlockEncryptingOutputStream(output, key, HEADER).use { it.write(plain) }
            return key.parameters to output.toByteArray()
        }

        /** Three blocks, shared by the tests that damage them, with a key for reading. */
        val sample by lazy { encrypt(content(2 * BLOCK + 100)) }
        val sampleKey by lazy { KeyDerivation.openKey("secret".toCharArray(), sample.first) }

        fun decrypt(key: DerivedKey, data: ByteArray, header: ByteArray = HEADER): ByteArray =
            BlockDecryptingInputStream(ByteArrayInputStream(data), key, header).use { it.readBytes() }

        fun assertTampered(data: ByteArray, header: ByteArray = HEADER) {
            assertThrows(TamperedDataException::class.java) { decrypt(sampleKey, data, header) }
        }
    }

    /**
     * Use case: content of several blocks, written in pieces and single bytes, is read back unchanged.
     */
    @Test
    fun `content written in pieces is read back`() {
        val plain = content(BLOCK * 2 + 17)
        val output = ByteArrayOutputStream()
        val key = KeyDerivation.createKey("secret".toCharArray())
        BlockEncryptingOutputStream(output, key, HEADER).use { stream ->
            stream.write(plain[0].toInt())
            stream.write(plain, 1, 100)
            stream.write(plain, 101, plain.size - 101)
            stream.flush()
        }

        val readKey = KeyDerivation.openKey("secret".toCharArray(), key.parameters)
        val input = BlockDecryptingInputStream(ByteArrayInputStream(output.toByteArray()), readKey, HEADER)

        assertEquals(0, input.read(ByteArray(0)))
        assertEquals(plain[0].toInt() and 0xff, input.read())
        assertEquals(BLOCK - 1, input.available())
        assertArrayEquals(plain.copyOfRange(1, plain.size), input.readBytes())
        assertEquals(-1, input.read())
    }

    /**
     * Use case: empty content, and content that ends at or around a block boundary, is stored with one tag
     * per block and read back unchanged.
     */
    @ParameterizedTest
    @ValueSource(ints = [0, BLOCK - 1, BLOCK, BLOCK + 1, 2 * BLOCK])
    fun `content at block boundaries is read back`(size: Int) {
        val (parameters, data) = encrypt(content(size))
        val blocks = maxOf(1, (size + BLOCK - 1) / BLOCK)

        assertEquals(size + blocks * TAG, data.size)
        val key = KeyDerivation.openKey("secret".toCharArray(), parameters)
        assertArrayEquals(content(size), decrypt(key, data))
    }

    /**
     * Use case: a changed byte in any block is detected.
     */
    @ParameterizedTest
    @ValueSource(ints = [0, BLOCK + TAG + 5, 2 * (BLOCK + TAG) + 100 + TAG - 1])
    fun `a changed byte is detected`(position: Int) {
        val data = sample.second.copyOf()
        data[position] = (data[position] + 1).toByte()

        assertTampered(data)
    }

    /**
     * Use case: data cut at a block boundary, inside a block, below the size of a tag or completely is
     * detected.
     */
    @ParameterizedTest
    @ValueSource(ints = [0, 8, BLOCK, BLOCK + TAG, 2 * (BLOCK + TAG), 2 * (BLOCK + TAG) + 50])
    fun `cut data is detected`(length: Int) {
        assertTampered(sample.second.copyOf(length))
    }

    /**
     * Use case: bytes appended behind the last block are detected.
     */
    @Test
    fun `appended data is detected`() {
        assertTampered(sample.second + ByteArray(40))
    }

    /**
     * Use case: two blocks that change places are detected, although each of them is genuine.
     */
    @Test
    fun `swapped blocks are detected`() {
        val data = sample.second
        val chunk = BLOCK + TAG

        assertTampered(
            data.copyOfRange(chunk, 2 * chunk) + data.copyOfRange(0, chunk) + data.copyOfRange(2 * chunk, data.size),
        )
    }

    /**
     * Use case: a header that differs from the one the content was written with is detected.
     */
    @Test
    fun `a changed header is detected`() {
        assertTampered(sample.second, "other header".toByteArray())
    }

    /**
     * Use case: a key can encrypt one stream only, since a second one would repeat the IVs, and a key for
     * reading cannot encrypt at all.
     */
    @Test
    fun `a key encrypts one stream only`() {
        val key = KeyDerivation.createKey("secret".toCharArray())
        BlockEncryptingOutputStream(ByteArrayOutputStream(), key, HEADER).close()

        assertThrows(IllegalStateException::class.java) {
            BlockEncryptingOutputStream(ByteArrayOutputStream(), key, HEADER)
        }
        assertThrows(IllegalStateException::class.java) {
            BlockEncryptingOutputStream(ByteArrayOutputStream(), sampleKey, HEADER)
        }
    }

    /**
     * Use case: a closed key cannot be used any more.
     */
    @Test
    fun `a closed key is refused`() {
        val key = KeyDerivation.openKey("secret".toCharArray(), sample.first)
        key.close()

        assertThrows(IllegalStateException::class.java) {
            BlockDecryptingInputStream(ByteArrayInputStream(sample.second), key, HEADER)
        }
    }

    /**
     * Use case: closing the encrypting stream twice writes the last block once, leaves the wrapped stream
     * open, and writing afterwards fails.
     */
    @Test
    fun `closing finishes the content and leaves the wrapped stream open`() {
        var closed = false
        val output = object : ByteArrayOutputStream() {
            override fun close() {
                closed = true
            }
        }
        val stream = BlockEncryptingOutputStream(output, KeyDerivation.createKey("secret".toCharArray()), HEADER)

        stream.close()
        stream.close()

        assertEquals(TAG, output.size())
        assertFalse(closed)
        assertThrows(IOException::class.java) { stream.write(1) }
    }
}
