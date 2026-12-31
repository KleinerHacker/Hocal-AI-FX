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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.EOFException

/**
 * Tests of [CryptoParameters].
 */
class CryptoParametersTest {

    private fun parameters(
        derivationId: Int = CryptoParameters.DERIVATION_PBKDF2_SHA256,
        iterations: Int = CryptoParameters.MIN_ITERATIONS,
        salt: ByteArray = ByteArray(CryptoParameters.SALT_LENGTH) { 1 },
        baseIv: ByteArray = ByteArray(CryptoParameters.IV_LENGTH) { 2 },
        blockSize: Int = CryptoParameters.BLOCK_SIZE,
        checkValue: ByteArray = ByteArray(CryptoParameters.CHECK_VALUE_LENGTH) { 3 },
    ) = CryptoParameters(derivationId, iterations, salt, baseIv, blockSize, checkValue)

    /**
     * Use case: the binary form has the fixed length and is read back, consuming exactly that many bytes.
     */
    @Test
    fun `binary form is read back`() {
        val input = ByteArrayInputStream(parameters().toByteArray() + byteArrayOf(42))

        val read = CryptoParameters.read(input)

        assertEquals(CryptoParameters.ENCODED_LENGTH, read.toByteArray().size)
        assertArrayEquals(parameters().toByteArray(), read.toByteArray())
        assertEquals(42, input.read())
    }

    /**
     * Use case: parameters that end too early are told apart from unsupported ones.
     */
    @Test
    fun `cut binary form is refused`() {
        assertThrows(EOFException::class.java) {
            CryptoParameters.read(ByteArrayInputStream(parameters().toByteArray().copyOf(10)))
        }
    }

    /**
     * Use case: an unknown derivation, a value outside of the limits or a field of the wrong length is
     * refused, so a crafted file cannot demand unbounded time or memory.
     */
    @Test
    fun `unsupported values are refused`() {
        val refused = listOf<() -> CryptoParameters>(
            { parameters(derivationId = 2) },
            { parameters(iterations = CryptoParameters.MIN_ITERATIONS - 1) },
            { parameters(iterations = CryptoParameters.MAX_ITERATIONS + 1) },
            { parameters(blockSize = CryptoParameters.MIN_BLOCK_SIZE - 1) },
            { parameters(blockSize = CryptoParameters.MAX_BLOCK_SIZE + 1) },
            { parameters(salt = ByteArray(1)) },
            { parameters(baseIv = ByteArray(1)) },
            { parameters(checkValue = ByteArray(1)) },
        )

        refused.forEach { assertThrows(UnsupportedCryptoParametersException::class.java) { it() } }
    }

    /**
     * Use case: the arrays handed out are copies, so nobody can change the parameters from outside.
     */
    @Test
    fun `arrays are handed out as copies`() {
        val parameters = parameters()

        parameters.salt[0] = 9
        parameters.baseIv[0] = 9
        parameters.checkValue[0] = 9

        assertArrayEquals(parameters().toByteArray(), parameters.toByteArray())
    }
}
