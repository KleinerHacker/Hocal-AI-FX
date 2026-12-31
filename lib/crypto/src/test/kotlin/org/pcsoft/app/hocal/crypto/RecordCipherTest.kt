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

/**
 * Tests of [RecordCipher].
 */
class RecordCipherTest {

    private val plain = "temporary media content".toByteArray()

    /**
     * Use case: a blob, an empty one included, is read back, also after the caller overwrote its key array.
     */
    @Test
    fun `record is decrypted again`() {
        val key = RecordCipher.newKey()
        val cipher = RecordCipher(key)
        key.fill(0)

        assertArrayEquals(plain, cipher.decrypt(cipher.encrypt(plain)))
        assertArrayEquals(ByteArray(0), cipher.decrypt(cipher.encrypt(ByteArray(0))))
    }

    /**
     * Use case: every record has its own nonce, so the same content never gives the same record.
     */
    @Test
    fun `every record has its own nonce`() {
        val cipher = RecordCipher(RecordCipher.newKey())

        val first = cipher.encrypt(plain)
        val second = cipher.encrypt(plain)

        assertFalse(first.copyOf(RecordCipher.NONCE_LENGTH).contentEquals(second.copyOf(RecordCipher.NONCE_LENGTH)))
        assertFalse(first.contentEquals(second))
        assertEquals(RecordCipher.NONCE_LENGTH + plain.size + 16, first.size)
    }

    /**
     * Use case: a record cannot be read with another one time password.
     */
    @Test
    fun `another key cannot read a record`() {
        val record = RecordCipher(RecordCipher.newKey()).encrypt(plain)

        assertThrows(TamperedDataException::class.java) { RecordCipher(RecordCipher.newKey()).decrypt(record) }
    }

    /**
     * Use case: a changed byte in the nonce, the content or the tag is detected.
     */
    @ParameterizedTest
    @ValueSource(ints = [0, RecordCipher.NONCE_LENGTH, 50])
    fun `a changed record is detected`(position: Int) {
        val cipher = RecordCipher(RecordCipher.newKey())
        val record = cipher.encrypt(plain)
        record[position] = (record[position] + 1).toByte()

        assertThrows(TamperedDataException::class.java) { cipher.decrypt(record) }
    }

    /**
     * Use case: a record too short to hold a nonce and a tag is detected.
     */
    @Test
    fun `a cut record is detected`() {
        assertThrows(TamperedDataException::class.java) {
            RecordCipher(RecordCipher.newKey()).decrypt(ByteArray(20))
        }
    }

    /**
     * Use case: only keys of 256 bits are accepted.
     */
    @Test
    fun `a key of another length is refused`() {
        assertThrows(IllegalArgumentException::class.java) { RecordCipher(ByteArray(16)) }
    }

    /**
     * Use case: after closing, the key is gone and the cipher cannot be used.
     */
    @Test
    fun `a closed cipher is refused`() {
        val cipher = RecordCipher(RecordCipher.newKey())
        cipher.close()

        assertThrows(IllegalStateException::class.java) { cipher.encrypt(plain) }
    }
}
