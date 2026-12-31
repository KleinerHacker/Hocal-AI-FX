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

import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM encryption of one blob at a time under a key the caller supplies, without any key
 * derivation. A record is a fresh random nonce followed by the ciphertext and its tag.
 *
 * It protects short lived data, the temporary files of a media store for instance; it is not the format
 * of the project file.
 *
 * @param key Key of [KEY_LENGTH] bytes, from [newKey] for instance. It is copied, so the caller can
 * overwrite its own array right away.
 */
class RecordCipher(key: ByteArray) : AutoCloseable {

    private val keyBytes: ByteArray
    private val random = SecureRandom()
    private var closed = false

    init {
        require(key.size == KEY_LENGTH) { "The key must have $KEY_LENGTH bytes" }
        keyBytes = key.copyOf()
    }

    /**
     * Encrypts [plain] into a record.
     */
    fun encrypt(plain: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_LENGTH).also(random::nextBytes)
        val encrypted = cipher(Cipher.ENCRYPT_MODE, nonce).doFinal(plain)
        return nonce + encrypted
    }

    /**
     * Decrypts a record of [encrypt].
     *
     * @throws TamperedDataException if the record was changed or cut, or belongs to another key.
     */
    fun decrypt(record: ByteArray): ByteArray {
        if (record.size < NONCE_LENGTH + GCM_TAG_LENGTH) throw TamperedDataException("The record is cut")
        val nonce = record.copyOfRange(0, NONCE_LENGTH)
        return try {
            cipher(Cipher.DECRYPT_MODE, nonce).doFinal(record, NONCE_LENGTH, record.size - NONCE_LENGTH)
        } catch (e: AEADBadTagException) {
            throw TamperedDataException("The record failed its authentication", e)
        }
    }

    /**
     * Overwrites the key; the cipher cannot be used afterwards.
     */
    override fun close() {
        keyBytes.fill(0)
        closed = true
    }

    private fun cipher(mode: Int, nonce: ByteArray): Cipher {
        check(!closed) { "The cipher is closed" }
        return Cipher.getInstance(GCM_TRANSFORMATION).apply {
            init(mode, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_LENGTH * Byte.SIZE_BITS, nonce))
        }
    }

    /**
     * Fixed values of the record cipher and the generation of its keys.
     */
    companion object {
        /** Length of a key in bytes. */
        const val KEY_LENGTH: Int = 32

        /** Length of the nonce at the start of a record in bytes. */
        const val NONCE_LENGTH: Int = 12

        /**
         * A new random key, to be used as a one time password that only ever lives in memory.
         */
        fun newKey(): ByteArray = ByteArray(KEY_LENGTH).also(SecureRandom()::nextBytes)
    }
}
