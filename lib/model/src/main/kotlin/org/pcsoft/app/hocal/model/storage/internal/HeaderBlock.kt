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

import org.pcsoft.app.hocal.crypto.BlockDecryptingInputStream
import org.pcsoft.app.hocal.crypto.BlockEncryptingOutputStream
import org.pcsoft.app.hocal.crypto.CryptoParameters
import org.pcsoft.app.hocal.crypto.DerivedKey
import org.pcsoft.app.hocal.crypto.KeyDerivation
import org.pcsoft.app.hocal.crypto.UnsupportedCryptoParametersException
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.NewerProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectFileHeader
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.nio.channels.SeekableByteChannel
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

/**
 * The plain header of a project file, never encrypted: magic `HOCALPRJ`, file version (2 bytes, big
 * endian), mode (1 byte: 0 plain, 1 AES-256-GCM), if encrypted the [CryptoParameters], and the SHA-512
 * hash of everything behind the header as it stands in the file.
 *
 * The hash finds damage, such as a cut or partly copied file; it is no protection against deliberate
 * changes. The encrypted content is authenticated with the header without the hash.
 *
 * The block keeps its crypto parameters, its bytes and the hash to itself, so the streams of the content
 * are created here.
 *
 * @property info What the header tells.
 */
internal class HeaderBlock private constructor(
    val info: ProjectFileHeader,
    private val parameters: CryptoParameters?,
    private val bytes: ByteArray,
    private val contentHash: ByteArray?,
) {

    /**
     * The key that opens the content of this encrypted file. The password array is overwritten.
     *
     * @throws org.pcsoft.app.hocal.crypto.WrongPasswordException if the password does not open the file.
     */
    fun openKey(password: CharArray): DerivedKey =
        KeyDerivation.openKey(password, checkNotNull(parameters) { "A plain file has no key" })

    /**
     * The stream the content behind this header is read from: decrypting with [key] if the header says so.
     * Its [VerifyingInputStream.verify] checks the content against the hash. Only a header that was read
     * has one.
     */
    fun contentInput(input: InputStream, key: DerivedKey?): VerifyingInputStream {
        val expected = checkNotNull(contentHash) { "Only a header that was read knows the hash of its content" }
        val raw = DigestInputStream(input, newDigest())
        val content = if (info.encrypted) BlockDecryptingInputStream(raw, required(key), bytes) else raw
        return VerifyingInputStream(content, raw.messageDigest, expected)
    }

    private fun contentOutput(output: OutputStream, key: DerivedKey?): OutputStream =
        if (info.encrypted) BlockEncryptingOutputStream(output, required(key), bytes) else NonClosingOutputStream(output)

    // Content under an encrypted header must never pass in the clear.
    private fun required(key: DerivedKey?): DerivedKey = checkNotNull(key) { "An encrypted file needs a key" }

    companion object {
        private val MAGIC = "HOCALPRJ".toByteArray(Charsets.US_ASCII)
        private const val VERSION_LENGTH = 2
        private const val MODE_PLAIN = 0
        private const val MODE_AES_GCM = 1
        private const val HASH_ALGORITHM = "SHA-512"
        private const val HASH_LENGTH = 64

        /** The header of a new file of the current version, encrypted if [parameters] are given. */
        fun of(parameters: CryptoParameters?): HeaderBlock = create(parameters, contentHash = null)

        /**
         * Writes a whole file to [channel]: the header [block], then what [content] writes, encrypted with
         * [key] if the header says so. The hash is filled into the header afterwards, so the channel has to
         * be seekable. It is left open, positioned behind the content.
         */
        fun write(
            channel: SeekableByteChannel,
            block: HeaderBlock,
            key: DerivedKey?,
            content: (OutputStream) -> Unit,
        ) {
            val output = Channels.newOutputStream(channel)
            output.write(block.bytes)
            val hashPosition = channel.position()
            output.write(ByteArray(HASH_LENGTH))
            val digest = newDigest()
            val stream = block.contentOutput(DigestOutputStream(output, digest), key)
            content(stream)
            stream.close()
            val end = channel.position()
            channel.position(hashPosition)
            output.write(digest.digest())
            channel.position(end)
        }

        /**
         * Reads the header from [input] and not a byte more. The stream is left open.
         */
        fun read(input: InputStream): HeaderBlock {
            if (!input.readNBytes(MAGIC.size).contentEquals(MAGIC)) {
                throw InvalidProjectFileException("The file is no Hocal AI project file")
            }
            val versionBytes = input.readNBytes(VERSION_LENGTH)
            if (versionBytes.size < VERSION_LENGTH) cut()
            val version = ByteBuffer.wrap(versionBytes).getShort().toInt() and 0xffff
            if (version > ProjectFileFormat.FILE_VERSION) throw NewerProjectFileException(version)
            if (version < ProjectFileFormat.FILE_VERSION) {
                throw InvalidProjectFileException("Unknown file version $version")
            }
            val parameters = when (val mode = input.read()) {
                MODE_PLAIN -> null
                MODE_AES_GCM -> readParameters(input)
                -1 -> cut()
                else -> throw InvalidProjectFileException("Unknown header mode $mode")
            }
            val contentHash = input.readNBytes(HASH_LENGTH)
            if (contentHash.size < HASH_LENGTH) cut()
            return create(parameters, contentHash)
        }

        private fun create(parameters: CryptoParameters?, contentHash: ByteArray?): HeaderBlock {
            val version = ProjectFileFormat.FILE_VERSION
            val mode = if (parameters == null) MODE_PLAIN else MODE_AES_GCM
            val versionBytes = ByteBuffer.allocate(VERSION_LENGTH).putShort(version.toShort()).array()
            val bytes = MAGIC + versionBytes + byteArrayOf(mode.toByte()) + (parameters?.toByteArray() ?: ByteArray(0))
            return HeaderBlock(ProjectFileHeader(version, parameters != null), parameters, bytes, contentHash)
        }

        private fun newDigest(): MessageDigest = MessageDigest.getInstance(HASH_ALGORITHM)

        private fun readParameters(input: InputStream): CryptoParameters =
            try {
                CryptoParameters.read(input)
            } catch (e: EOFException) {
                throw DamagedProjectFileException("The file header is cut", e)
            } catch (e: UnsupportedCryptoParametersException) {
                throw InvalidProjectFileException("The file header has unsupported crypto parameters", e)
            }

        private fun cut(): Nothing = throw DamagedProjectFileException("The file header is cut")
    }
}
