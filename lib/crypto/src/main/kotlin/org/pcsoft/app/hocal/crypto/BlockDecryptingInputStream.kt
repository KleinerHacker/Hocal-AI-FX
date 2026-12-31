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

import java.io.InputStream
import java.io.PushbackInputStream
import java.util.Objects
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher

/**
 * Decrypts what a [BlockEncryptingOutputStream] wrote. A block is verified completely before any of its
 * bytes is returned.
 *
 * A cut, changed or reordered content and a changed header end in a [TamperedDataException] from [read].
 * Only the read that reaches the end of the stream proves that nothing is missing, so a consumer that
 * stops early has to drain the stream. [close] does NOT close the wrapped stream.
 *
 * @param input Delivers the encrypted blocks; it must end where the encrypted content ends.
 * @param key Key from [KeyDerivation.openKey].
 * @param header The plain data that was passed to the encrypting stream.
 */
class BlockDecryptingInputStream(
    input: InputStream,
    key: DerivedKey,
    header: ByteArray,
) : InputStream() {

    private val source = PushbackInputStream(input, 1)
    private val secretKey = key.secretKey()
    private val baseIv = key.parameters.baseIv
    private val headerBytes = header.copyOf()
    private val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
    private val chunkSize = key.parameters.blockSize + GCM_TAG_LENGTH
    private var plain = ByteArray(0)
    private var position = 0
    private var counter = 0L
    private var finished = false

    override fun read(): Int {
        val single = ByteArray(1)
        return if (read(single, 0, 1) < 0) -1 else single[0].toInt() and 0xff
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        Objects.checkFromIndexSize(off, len, b.size)
        if (len == 0) return 0
        while (position == plain.size) {
            if (finished) return -1
            nextBlock()
        }
        val count = minOf(len, plain.size - position)
        plain.copyInto(b, off, position, position + count)
        position += count
        return count
    }

    override fun available(): Int = plain.size - position

    override fun close() {
        plain.fill(0)
    }

    private fun nextBlock() {
        val chunk = source.readNBytes(chunkSize)
        if (chunk.size < GCM_TAG_LENGTH) throw TamperedDataException("The encrypted content is cut")
        val next = if (chunk.size == chunkSize) source.read() else -1
        val last = next < 0
        if (!last) source.unread(next)
        cipher.initBlock(Cipher.DECRYPT_MODE, secretKey, baseIv, counter, headerBytes, last)
        plain = try {
            cipher.doFinal(chunk)
        } catch (e: AEADBadTagException) {
            throw TamperedDataException("The encrypted content failed its authentication", e)
        }
        position = 0
        counter++
        finished = last
    }
}
