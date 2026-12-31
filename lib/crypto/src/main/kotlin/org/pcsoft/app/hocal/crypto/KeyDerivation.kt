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

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password based derivation of the AES key of the block ciphers, by PBKDF2 with HMAC-SHA256.
 *
 * Both functions consume the password: the array passed in is overwritten before they return, also when
 * they fail. A caller that needs it again passes a copy.
 */
object KeyDerivation {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val MAC_ALGORITHM = "HmacSHA256"
    private const val KEY_BITS = 256
    private val CHECK_LABEL = "hocal-password-check".toByteArray(Charsets.US_ASCII)

    private val random = SecureRandom()

    /**
     * Derives a key for writing, with a new random salt and base IV. The key can encrypt exactly one stream.
     *
     * @throws IllegalArgumentException if the password is empty.
     * @throws UnsupportedCryptoParametersException if [iterations] is outside of the accepted limits.
     */
    fun createKey(password: CharArray, iterations: Int = CryptoParameters.MIN_ITERATIONS): DerivedKey =
        consuming(password) {
            if (iterations !in CryptoParameters.MIN_ITERATIONS..CryptoParameters.MAX_ITERATIONS) {
                throw UnsupportedCryptoParametersException("Unsupported crypto parameter: iteration count $iterations")
            }
            val salt = ByteArray(CryptoParameters.SALT_LENGTH).also(random::nextBytes)
            val baseIv = ByteArray(CryptoParameters.IV_LENGTH).also(random::nextBytes)
            val key = derive(password, salt, iterations)
            val parameters = CryptoParameters(
                CryptoParameters.DERIVATION_PBKDF2_SHA256,
                iterations,
                salt,
                baseIv,
                CryptoParameters.BLOCK_SIZE,
                checkValueOf(key),
            )
            DerivedKey(parameters, key, encryptionAllowed = true)
        }

    /**
     * Derives the key for reading data that was encrypted with [parameters]. The key cannot encrypt.
     *
     * @throws IllegalArgumentException if the password is empty.
     * @throws WrongPasswordException if the password does not belong to [parameters].
     */
    fun openKey(password: CharArray, parameters: CryptoParameters): DerivedKey =
        consuming(password) {
            val key = derive(password, parameters.salt, parameters.iterations)
            if (!MessageDigest.isEqual(checkValueOf(key), parameters.checkValue)) {
                key.fill(0)
                throw WrongPasswordException()
            }
            DerivedKey(parameters, key, encryptionAllowed = false)
        }

    private inline fun <T> consuming(password: CharArray, action: () -> T): T =
        try {
            require(password.isNotEmpty()) { "The password must not be empty" }
            action()
        } finally {
            password.fill('\u0000')
        }

    private fun derive(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun checkValueOf(key: ByteArray): ByteArray =
        Mac.getInstance(MAC_ALGORITHM).run {
            init(SecretKeySpec(key, MAC_ALGORITHM))
            doFinal(CHECK_LABEL)
        }
}

/**
 * A key derived from a password, together with the parameters it was derived with. [close] overwrites it.
 *
 * @property parameters Parameters a reader needs to derive the same key.
 */
class DerivedKey internal constructor(
    val parameters: CryptoParameters,
    private val key: ByteArray,
    private var encryptionAllowed: Boolean,
) : AutoCloseable {

    private var closed = false

    internal fun secretKey(): SecretKeySpec {
        check(!closed) { "The key is closed" }
        return SecretKeySpec(key, "AES")
    }

    /**
     * Grants the one encryption a key is good for: a second stream under the same key and base IV would
     * repeat the IVs of the first one, which breaks AES-GCM.
     */
    internal fun claimEncryption() {
        check(encryptionAllowed) { "This key cannot encrypt (another stream)" }
        encryptionAllowed = false
    }

    override fun close() {
        key.fill(0)
        closed = true
    }
}
