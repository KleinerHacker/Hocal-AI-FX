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

import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Transformation of every cipher of this module. */
internal const val GCM_TRANSFORMATION = "AES/GCM/NoPadding"

/** Length of the authentication tag in bytes. */
internal const val GCM_TAG_LENGTH = 16

/**
 * Initialises this cipher for one block of the block format, as the encrypting and the decrypting stream
 * share it: every block is AES-256-GCM on its own, followed by its tag. The IV of a block is the base IV
 * with the block counter XORed into its last eight bytes; the authenticated data is the header followed by
 * one byte that is 1 for the last block and 0 otherwise.
 */
internal fun Cipher.initBlock(
    mode: Int,
    key: SecretKeySpec,
    baseIv: ByteArray,
    counter: Long,
    header: ByteArray,
    last: Boolean,
) {
    val iv = baseIv.copyOf()
    for (index in 0 until Long.SIZE_BYTES) {
        val position = iv.size - 1 - index
        iv[position] = (iv[position].toInt() xor (counter ushr (index * Byte.SIZE_BITS)).toInt()).toByte()
    }
    init(mode, key, GCMParameterSpec(GCM_TAG_LENGTH * Byte.SIZE_BITS, iv))
    updateAAD(header)
    updateAAD(byteArrayOf(if (last) 1 else 0))
}
