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
import org.junit.jupiter.api.Test

/**
 * Regression test of the binary formats: the reference file `block-cipher-v1.bin` holds the parameter block,
 * used as authenticated header, followed by two encrypted blocks. It was built from the format description
 * alone, independently of this library.
 */
class BlockCipherRT {

    /**
     * Use case: data written in the fixed format stays readable.
     */
    @Test
    fun `reference file is decrypted`() {
        val file = BlockCipherRT::class.java.getResourceAsStream("block-cipher-v1.bin")!!.use { it.readBytes() }
        val expected = ByteArray(70_000) { ((it * 31) % 251).toByte() }

        val input = file.inputStream()
        val parameters = CryptoParameters.read(input)
        val key = KeyDerivation.openKey("reference password".toCharArray(), parameters)
        val header = file.copyOf(CryptoParameters.ENCODED_LENGTH)

        assertArrayEquals(expected, BlockDecryptingInputStream(input, key, header).use { it.readBytes() })
    }
}
