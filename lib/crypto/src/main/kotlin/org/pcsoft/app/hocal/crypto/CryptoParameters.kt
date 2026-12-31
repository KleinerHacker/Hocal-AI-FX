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

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.ByteBuffer

/**
 * Everything a reader needs, besides the password, before it can decrypt the first block. None of it is
 * secret.
 *
 * The binary form has the fixed length [ENCODED_LENGTH], all numbers big endian: derivation id (1 byte),
 * iterations (4 bytes), salt ([SALT_LENGTH] bytes), base IV ([IV_LENGTH] bytes), block size (4 bytes),
 * check value ([CHECK_VALUE_LENGTH] bytes).
 *
 * @property derivationId Key derivation that turns the password into the key.
 * @property iterations Iteration count of the key derivation.
 * @property blockSize Number of plain bytes of every block but the last one.
 * @throws UnsupportedCryptoParametersException if a value is unknown or outside of the accepted limits.
 */
class CryptoParameters(
    val derivationId: Int,
    val iterations: Int,
    salt: ByteArray,
    baseIv: ByteArray,
    val blockSize: Int,
    checkValue: ByteArray,
) {

    private val saltBytes = salt.copyOf()
    private val baseIvBytes = baseIv.copyOf()
    private val checkValueBytes = checkValue.copyOf()

    init {
        if (derivationId != DERIVATION_PBKDF2_SHA256) unsupported("key derivation $derivationId")
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) unsupported("iteration count $iterations")
        if (blockSize !in MIN_BLOCK_SIZE..MAX_BLOCK_SIZE) unsupported("block size $blockSize")
        if (saltBytes.size != SALT_LENGTH) unsupported("salt length ${saltBytes.size}")
        if (baseIvBytes.size != IV_LENGTH) unsupported("IV length ${baseIvBytes.size}")
        if (checkValueBytes.size != CHECK_VALUE_LENGTH) unsupported("check value length ${checkValueBytes.size}")
    }

    /** Salt of the key derivation, as a copy. */
    val salt: ByteArray get() = saltBytes.copyOf()

    /** IV the IV of every block is derived from, as a copy. */
    val baseIv: ByteArray get() = baseIvBytes.copyOf()

    /** Value that tells whether a derived key is the right one, as a copy. */
    val checkValue: ByteArray get() = checkValueBytes.copyOf()

    /**
     * The binary form of these parameters.
     */
    fun toByteArray(): ByteArray {
        val bytes = ByteArrayOutputStream(ENCODED_LENGTH)
        DataOutputStream(bytes).use {
            it.writeByte(derivationId)
            it.writeInt(iterations)
            it.write(saltBytes)
            it.write(baseIvBytes)
            it.writeInt(blockSize)
            it.write(checkValueBytes)
        }
        return bytes.toByteArray()
    }

    private fun unsupported(what: String): Nothing =
        throw UnsupportedCryptoParametersException("Unsupported crypto parameter: $what")

    /**
     * Limits, fixed values and reading of [CryptoParameters].
     */
    companion object {
        /** Id of PBKDF2 with HMAC-SHA256. */
        const val DERIVATION_PBKDF2_SHA256: Int = 1

        /** Lowest accepted iteration count, also the count used for writing. */
        const val MIN_ITERATIONS: Int = 600_000

        /** Highest accepted iteration count, so a crafted file cannot keep a reader busy for ever. */
        const val MAX_ITERATIONS: Int = 10_000_000

        /** Length of the salt in bytes. */
        const val SALT_LENGTH: Int = 16

        /** Length of the base IV in bytes. */
        const val IV_LENGTH: Int = 12

        /** Length of the check value in bytes. */
        const val CHECK_VALUE_LENGTH: Int = 32

        /** Block size used for writing. */
        const val BLOCK_SIZE: Int = 64 * 1024

        /** Smallest accepted block size. */
        const val MIN_BLOCK_SIZE: Int = 4 * 1024

        /** Largest accepted block size, which bounds the memory a reader needs per block. */
        const val MAX_BLOCK_SIZE: Int = 1024 * 1024

        /** Length of the binary form in bytes. */
        const val ENCODED_LENGTH: Int = 1 + 4 + SALT_LENGTH + IV_LENGTH + 4 + CHECK_VALUE_LENGTH

        /**
         * Reads the binary form from [input], exactly [ENCODED_LENGTH] bytes. The stream is left open.
         *
         * @throws EOFException if the stream ends before.
         * @throws UnsupportedCryptoParametersException if a value is unknown or outside of the accepted limits.
         */
        fun read(input: InputStream): CryptoParameters {
            val bytes = input.readNBytes(ENCODED_LENGTH)
            if (bytes.size < ENCODED_LENGTH) throw EOFException("Crypto parameters are cut")
            val buffer = ByteBuffer.wrap(bytes)
            val derivationId = buffer.get().toInt()
            val iterations = buffer.getInt()
            val salt = ByteArray(SALT_LENGTH).also { buffer.get(it) }
            val baseIv = ByteArray(IV_LENGTH).also { buffer.get(it) }
            val blockSize = buffer.getInt()
            val checkValue = ByteArray(CHECK_VALUE_LENGTH).also { buffer.get(it) }
            return CryptoParameters(derivationId, iterations, salt, baseIv, blockSize, checkValue)
        }
    }
}
