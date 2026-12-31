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

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import java.io.ByteArrayInputStream
import java.security.DigestInputStream
import java.security.MessageDigest

/**
 * Tests of [VerifyingInputStream].
 */
class PayloadStreamsTest {

    private val bytes = "content of a project file".toByteArray()

    private fun sha512(bytes: ByteArray) = MessageDigest.getInstance("SHA-512").digest(bytes)

    private fun stream(expected: ByteArray): VerifyingInputStream {
        val input = DigestInputStream(ByteArrayInputStream(bytes), MessageDigest.getInstance("SHA-512"))
        return VerifyingInputStream(input, input.messageDigest, expected)
    }

    /**
     * Use case: content read only partly is verified as a whole, also more than once.
     */
    @Test
    fun `matching content is accepted`() {
        val input = stream(sha512(bytes))

        assertEquals(bytes.size, input.available())
        assertEquals('c'.code, input.read())
        assertEquals(6, input.read(ByteArray(6)))

        assertDoesNotThrow { input.verify() }
        assertDoesNotThrow { input.verify() }
        assertEquals(-1, input.read())
    }

    /**
     * Use case: content with another hash is damaged.
     */
    @Test
    fun `other content is refused`() {
        val input = stream(sha512(bytes.copyOf(bytes.size - 1)))

        assertThrows(DamagedProjectFileException::class.java) { input.verify() }
    }
}
