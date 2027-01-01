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

import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.ClosedChannelException
import java.nio.channels.NonWritableChannelException
import java.nio.channels.SeekableByteChannel
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts content with AES-256-GCM block by block, so that it can be read again from any position.
 *
 * Encrypted content starts with a random nonce of its own, followed by the blocks. Every block is encrypted and
 * authenticated on its own, with a nonce derived from the one of the content and the number of the block, and the last
 * block is marked as such. A changed, exchanged or cut content is therefore found.
 *
 * @param key the key of [KEY_LENGTH] bytes, see [RecordCipher.newKey]; it is copied.
 * @property blockSize number of clear bytes of a block; content can only be read with the size it was written with.
 */
class SeekableBlockCipher(key: ByteArray, private val blockSize: Int = CryptoParameters.BLOCK_SIZE) : AutoCloseable {

    private val keyBytes: ByteArray
    private val random = SecureRandom()

    @Volatile
    private var closed = false

    init {
        require(key.size == KEY_LENGTH) { "The key must have $KEY_LENGTH bytes" }
        require(blockSize in 1..CryptoParameters.MAX_BLOCK_SIZE) { "Unusable block size $blockSize" }
        keyBytes = key.copyOf()
    }

    /**
     * A stream that writes what is written into it encrypted into [output]. Closing it writes the last block and
     * overwrites the clear bytes it holds; [output] is left open.
     */
    fun encryptingStream(output: OutputStream): OutputStream {
        val secretKey = secretKey()
        val nonce = ByteArray(NONCE_LENGTH).also(random::nextBytes)
        output.write(nonce)
        return BlockEncryptingOutputStream(output, secretKey, nonce, nonce, blockSize)
    }

    /**
     * The clear content of [encrypted], which holds what an [encryptingStream] wrote and nothing else. Only the blocks
     * that are read are decrypted. Closing the returned channel overwrites the clear bytes it holds and closes
     * [encrypted]. The channel cannot be written to and is meant for one thread.
     *
     * @throws TamperedDataException if the content is cut or its last block fails its authentication; the reading of a
     * changed block fails with it as well.
     */
    fun decryptingChannel(encrypted: SeekableByteChannel): SeekableByteChannel =
        DecryptingChannel(encrypted, secretKey(), blockSize)

    /**
     * Overwrites the key; no further stream or channel can be created. Those that exist already keep working.
     */
    override fun close() {
        closed = true
        keyBytes.fill(0)
    }

    private fun secretKey(): SecretKeySpec {
        check(!closed) { "The cipher is closed" }
        return SecretKeySpec(keyBytes, "AES")
    }

    private class DecryptingChannel(
        private val encrypted: SeekableByteChannel,
        private val key: SecretKeySpec,
        private val blockSize: Int,
    ) : SeekableByteChannel {

        private val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
        private val chunkSize = blockSize + GCM_TAG_LENGTH
        private val chunk = ByteArray(chunkSize)
        private val plain = ByteArray(blockSize)
        private val nonce = ByteArray(NONCE_LENGTH)
        private val blocks: Long
        private val lastChunkSize: Int
        private val length: Long
        private var loaded = -1L
        private var position = 0L
        private var open = true

        init {
            val body = encrypted.size() - NONCE_LENGTH
            if (body < GCM_TAG_LENGTH) cut()
            blocks = (body + chunkSize - 1) / chunkSize
            lastChunkSize = (body - (blocks - 1) * chunkSize).toInt()
            if (lastChunkSize < GCM_TAG_LENGTH) cut()
            length = (blocks - 1) * blockSize + lastChunkSize - GCM_TAG_LENGTH
            encrypted.position(0)
            fill(ByteBuffer.wrap(nonce))
            // The last block proves that the content is complete, so the size can be trusted from the start.
            load(blocks - 1)
        }

        override fun read(dst: ByteBuffer): Int {
            checkOpen()
            if (!dst.hasRemaining()) return 0
            if (position >= length) return -1
            var total = 0
            while (dst.hasRemaining() && position < length) {
                val block = position / blockSize
                load(block)
                val offset = (position - block * blockSize).toInt()
                val available = (minOf(length, (block + 1) * blockSize) - position).toInt()
                val count = minOf(dst.remaining(), available)
                dst.put(plain, offset, count)
                position += count
                total += count
            }
            return total
        }

        override fun position(): Long {
            checkOpen()
            return position
        }

        override fun position(newPosition: Long): SeekableByteChannel {
            checkOpen()
            require(newPosition >= 0) { "The position must not be negative" }
            position = newPosition
            return this
        }

        override fun size(): Long {
            checkOpen()
            return length
        }

        override fun write(src: ByteBuffer): Int = throw NonWritableChannelException()

        override fun truncate(size: Long): SeekableByteChannel = throw NonWritableChannelException()

        override fun isOpen(): Boolean = open

        override fun close() {
            if (!open) return
            open = false
            plain.fill(0)
            encrypted.close()
        }

        private fun load(block: Long) {
            if (block == loaded) return
            val last = block == blocks - 1
            val size = if (last) lastChunkSize else chunkSize
            encrypted.position(NONCE_LENGTH + block * chunkSize)
            fill(ByteBuffer.wrap(chunk, 0, size))
            loaded = -1
            cipher.initBlock(Cipher.DECRYPT_MODE, key, nonce, block, nonce, last)
            try {
                cipher.doFinal(chunk, 0, size, plain, 0)
            } catch (e: AEADBadTagException) {
                throw TamperedDataException("The encrypted content failed its authentication", e)
            }
            loaded = block
        }

        private fun fill(buffer: ByteBuffer) {
            while (buffer.hasRemaining()) {
                if (encrypted.read(buffer) < 0) cut()
            }
        }

        private fun checkOpen() {
            if (!open) throw ClosedChannelException()
        }

        private fun cut(): Nothing = throw TamperedDataException("The encrypted content is cut")
    }

    /**
     * Fixed values of the encrypted form.
     */
    companion object {
        /** Length of a key in bytes. */
        const val KEY_LENGTH: Int = RecordCipher.KEY_LENGTH

        /** Length of the nonce at the start of encrypted content in bytes. */
        const val NONCE_LENGTH: Int = 12
    }
}
