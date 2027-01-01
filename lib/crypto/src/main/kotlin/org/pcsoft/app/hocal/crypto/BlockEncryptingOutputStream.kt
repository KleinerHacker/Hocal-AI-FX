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

import java.io.IOException
import java.io.OutputStream
import java.util.Objects
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts everything written into it block wise with AES-256-GCM into [output].
 *
 * The last block is only known at the end, so [close] has to be called; without it the data cannot be
 * decrypted. [flush] cannot push out a block that is not full yet. [close] does NOT close [output].
 *
 * @param output Receives the encrypted blocks.
 * @param key Key from [KeyDerivation.createKey]; it can be used for one stream only.
 * @param header Plain data in front of the encrypted content; it is not written here, but authenticated
 * with every block, so a reader detects any change of it.
 */
class BlockEncryptingOutputStream internal constructor(
    private val output: OutputStream,
    private val secretKey: SecretKeySpec,
    private val baseIv: ByteArray,
    header: ByteArray,
    blockSize: Int,
) : OutputStream() {

    /**
     * A stream that encrypts into [output] with [key] and claims the key for this encryption; [header] is authenticated
     * with every block.
     */
    constructor(output: OutputStream, key: DerivedKey, header: ByteArray) : this(
        output,
        key.secretKey().also { key.claimEncryption() },
        key.parameters.baseIv,
        header,
        key.parameters.blockSize,
    )

    private val headerBytes = header.copyOf()
    private val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
    private val buffer = ByteArray(blockSize)
    private var filled = 0
    private var counter = 0L
    private var closed = false

    override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

    override fun write(b: ByteArray, off: Int, len: Int) {
        Objects.checkFromIndexSize(off, len, b.size)
        if (closed) throw IOException("The stream is closed")
        var offset = off
        var remaining = len
        while (remaining > 0) {
            // A full buffer is only emitted once more data follows, else it may be the last block.
            if (filled == buffer.size) emit(last = false)
            val count = minOf(remaining, buffer.size - filled)
            b.copyInto(buffer, filled, offset, offset + count)
            filled += count
            offset += count
            remaining -= count
        }
    }

    override fun flush() = output.flush()

    override fun close() {
        if (closed) return
        closed = true
        try {
            emit(last = true)
            output.flush()
        } finally {
            buffer.fill(0)
        }
    }

    private fun emit(last: Boolean) {
        cipher.initBlock(Cipher.ENCRYPT_MODE, secretKey, baseIv, counter, headerBytes, last)
        output.write(cipher.doFinal(buffer, 0, filled))
        counter++
        filled = 0
    }
}
