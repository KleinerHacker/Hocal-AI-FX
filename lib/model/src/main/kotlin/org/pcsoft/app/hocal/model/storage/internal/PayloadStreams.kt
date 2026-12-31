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

import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/**
 * Keeps a `ZipOutputStream` from closing the stream of the caller.
 */
internal class NonClosingOutputStream(output: OutputStream) : FilterOutputStream(output) {

    override fun write(b: ByteArray, off: Int, len: Int) = out.write(b, off, len)

    override fun close() = flush()
}

/**
 * The content of a project file together with the hash it has to have. Closing this stream does not close
 * the file behind it.
 *
 * @param content The readable content.
 * @param digest Collects the bytes as they stand in the file, below a decryption.
 * @param expected Hash the header holds.
 */
internal class VerifyingInputStream(
    private val content: InputStream,
    private val digest: MessageDigest,
    private val expected: ByteArray,
) : InputStream() {

    private val matches by lazy {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (content.read(buffer) >= 0) {
            // Everything has to pass the digest, also what nobody is interested in.
        }
        MessageDigest.isEqual(digest.digest(), expected)
    }

    override fun read(): Int = content.read()

    override fun read(b: ByteArray, off: Int, len: Int): Int = content.read(b, off, len)

    override fun available(): Int = content.available()

    /**
     * Reads everything that is left, which also lets a decrypting stream verify its last block, and compares
     * the hash.
     *
     * @throws DamagedProjectFileException if the content does not have the expected hash.
     */
    fun verify() {
        if (!matches) throw DamagedProjectFileException("The content does not match the hash of the header")
    }
}
