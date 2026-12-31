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

package org.pcsoft.app.hocal.model.storage.internal

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.pcsoft.app.hocal.crypto.CryptoParameters
import org.pcsoft.app.hocal.crypto.DerivedKey
import org.pcsoft.app.hocal.crypto.KeyDerivation
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.NewerProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectFileHeader
import java.io.ByteArrayInputStream
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.security.MessageDigest

/**
 * Tests of [HeaderBlock].
 */
class HeaderBlockTest {

    @TempDir
    lateinit var directory: Path

    private val parameters = CryptoParameters(
        CryptoParameters.DERIVATION_PBKDF2_SHA256,
        CryptoParameters.MIN_ITERATIONS,
        ByteArray(CryptoParameters.SALT_LENGTH) { 1 },
        ByteArray(CryptoParameters.IV_LENGTH) { 2 },
        CryptoParameters.BLOCK_SIZE,
        ByteArray(CryptoParameters.CHECK_VALUE_LENGTH) { 3 },
    )

    private val content = "content behind the header".toByteArray()
    private val hash = ByteArray(64) { 4 }

    private fun read(bytes: ByteArray) = HeaderBlock.read(ByteArrayInputStream(bytes))

    private fun header(version: Int, mode: Int) =
        "HOCALPRJ".toByteArray() + byteArrayOf((version / 256).toByte(), version.toByte(), mode.toByte())

    private fun sha512(bytes: ByteArray) = MessageDigest.getInstance("SHA-512").digest(bytes)

    private fun written(block: HeaderBlock, key: DerivedKey? = null): ByteArray {
        val path = Files.createTempFile(directory, "header", ".hai")
        FileChannel.open(path, StandardOpenOption.WRITE).use { channel ->
            HeaderBlock.write(channel, block, key) { it.write(content) }
            assertEquals(channel.size(), channel.position())
        }
        return Files.readAllBytes(path)
    }

    /**
     * Use case: a plain file is the magic, version 1, mode 0, the SHA-512 of the content and the content.
     */
    @Test
    fun `plain file is written`() {
        assertArrayEquals(header(1, 0) + sha512(content) + content, written(HeaderBlock.of(null)))
    }

    /**
     * Use case: an encrypted file holds the crypto parameters, and its hash is the one of the encrypted
     * content.
     */
    @Test
    fun `encrypted file is written`() {
        val key = KeyDerivation.createKey("secret".toCharArray())

        val bytes = written(HeaderBlock.of(key.parameters), key)

        val prefix = header(1, 1) + key.parameters.toByteArray()
        val encrypted = bytes.copyOfRange(prefix.size + 64, bytes.size)
        assertArrayEquals(prefix, bytes.copyOf(prefix.size))
        assertArrayEquals(sha512(encrypted), bytes.copyOfRange(prefix.size, prefix.size + 64))
        assertEquals(content.size + 16, encrypted.size)
    }

    /**
     * Use case: a plain header is read with its hash, and reading does not consume more; the content then
     * verifies against the hash.
     */
    @Test
    fun `plain header is read`() {
        val input = ByteArrayInputStream(header(1, 0) + sha512(content) + content)

        val block = HeaderBlock.read(input)

        assertEquals(ProjectFileHeader(1, encrypted = false), block.info)
        assertEquals(content.size, input.available())
        assertDoesNotThrow { block.contentInput(input, null).verify() }
    }

    /**
     * Use case: an encrypted header is told from a plain one.
     */
    @Test
    fun `encrypted header is read`() {
        val block = read(header(1, 1) + parameters.toByteArray() + hash)

        assertEquals(ProjectFileHeader(1, encrypted = true), block.info)
    }

    /**
     * Use case: without a key no content passes under an encrypted header, a plain file has no key to open,
     * and a header that was not read has no hash to verify against.
     */
    @Test
    fun `content never passes in the clear under an encrypted header`() {
        val encrypted = read(header(1, 1) + parameters.toByteArray() + hash)

        assertThrows(IllegalStateException::class.java) { written(HeaderBlock.of(parameters)) }
        assertThrows(IllegalStateException::class.java) {
            encrypted.contentInput(ByteArrayInputStream(ByteArray(0)), null)
        }
        assertThrows(IllegalStateException::class.java) { HeaderBlock.of(null).openKey("secret".toCharArray()) }
        assertThrows(IllegalStateException::class.java) {
            HeaderBlock.of(null).contentInput(ByteArrayInputStream(content), null)
        }
    }

    /**
     * Use case: a file that does not start with the magic is no project file.
     */
    @Test
    fun `unknown magic is refused`() {
        assertThrows(InvalidProjectFileException::class.java) { read("PK and more bytes".toByteArray()) }
    }

    /**
     * Use case: a newer file version is reported with its number, before anything behind it is looked at.
     */
    @Test
    fun `newer version is refused`() {
        val error = assertThrows(NewerProjectFileException::class.java) { read(header(258, 9)) }

        assertEquals(258, error.version)
    }

    /**
     * Use case: version 0 and an unknown mode do not exist.
     */
    @Test
    fun `unknown version and mode are refused`() {
        assertThrows(InvalidProjectFileException::class.java) { read(header(0, 0)) }
        assertThrows(InvalidProjectFileException::class.java) { read(header(1, 2)) }
    }

    /**
     * Use case: a header that ends after the magic, the version, inside the parameters or inside the hash is
     * damaged.
     */
    @ParameterizedTest
    @ValueSource(ints = [8, 9, 10, 11, 30, 80, 143])
    fun `cut header is refused`(length: Int) {
        val bytes = header(1, 1) + parameters.toByteArray() + hash
        assertTrue(length < bytes.size)

        assertThrows(DamagedProjectFileException::class.java) { read(bytes.copyOf(length)) }
    }

    /**
     * Use case: crypto parameters outside of the limits make the file invalid.
     */
    @Test
    fun `unsupported parameters are refused`() {
        val bytes = header(1, 1) + parameters.toByteArray() + hash
        bytes[11] = 7

        assertThrows(InvalidProjectFileException::class.java) { read(bytes) }
    }
}
