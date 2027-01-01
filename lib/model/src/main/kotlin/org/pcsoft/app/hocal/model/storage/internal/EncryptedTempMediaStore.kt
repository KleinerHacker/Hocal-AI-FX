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

import org.pcsoft.app.hocal.crypto.RecordCipher
import org.pcsoft.app.hocal.crypto.SeekableBlockCipher
import org.pcsoft.app.hocal.crypto.TamperedDataException
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.CRC32
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * A [MediaStore] in an own temporary directory below [parent].
 *
 * No content is ever written to disk in the clear, whether the project itself is encrypted or not: every
 * instance generates its own random key as a one time password, holds it in memory only and encrypts every
 * file with it. The key has nothing to do with the password of the project. [close] deletes the files and
 * overwrites the key; files that survive an unclean shutdown can never be read again. Content is encrypted block by
 * block, so it is written and read without being held in memory and can be read from any position.
 *
 * @param parent Existing directory the own directory of the store is created in, by default the temporary
 * directory of the system.
 */
class EncryptedTempMediaStore(
    parent: Path = Path.of(System.getProperty("java.io.tmpdir")),
) : MediaStore {

    /** The own directory of this store; nobody outside this library needs to know where it is. */
    internal val directory: Path = Files.createTempDirectory(parent, "hocal-media-")

    // Content is encrypted block by block, a thumbnail as one record; both with the same one time key.
    private val cipher: RecordCipher
    private val blocks: SeekableBlockCipher
    // Read by several threads at once: a save or an export reads while an import writes.
    private val entries = ConcurrentHashMap<UUID, Entry>()
    // The entries that have a thumbnail, with its kind.
    private val thumbnails = ConcurrentHashMap<UUID, ThumbnailType>()
    @Volatile
    private var closed = false

    init {
        val key = RecordCipher.newKey()
        cipher = RecordCipher(key)
        blocks = SeekableBlockCipher(key)
        key.fill(0)
    }

    override fun write(id: UUID, content: InputStream) {
        checkOpen()
        entries.remove(id)
        removeThumbnail(id)
        val crc = CRC32()
        var size = 0L
        val file = file(id)
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        try {
            Files.newOutputStream(file).use { output ->
                blocks.encryptingStream(output).use { encrypted ->
                    while (true) {
                        val count = content.read(buffer)
                        if (count < 0) break
                        crc.update(buffer, 0, count)
                        size += count
                        encrypted.write(buffer, 0, count)
                    }
                }
            }
        } catch (e: Throwable) {
            runCatching { Files.deleteIfExists(file) }.exceptionOrNull()?.let(e::addSuppressed)
            throw e
        } finally {
            buffer.fill(0)
        }
        entries[id] = Entry(size, crc.value)
    }

    override fun open(id: UUID): SeekableByteChannel {
        val entry = entry(id)
        val file = try {
            FileChannel.open(file(id), StandardOpenOption.READ)
        } catch (e: NoSuchFileException) {
            throw DamagedProjectFileException("The temporary file of $id is gone", e)
        }
        var opened = false
        try {
            val content = blocks.decryptingChannel(file)
            if (content.size() != entry.size) throw TamperedDataException("The temporary file of $id changed its size")
            opened = true
            return StoredContent(content)
        } catch (e: TamperedDataException) {
            throw TamperedProjectFileException(e)
        } finally {
            if (!opened) file.close()
        }
    }

    override fun contains(id: UUID): Boolean {
        checkOpen()
        return entries.containsKey(id)
    }

    override fun size(id: UUID): Long = entry(id).size

    override fun crc(id: UUID): Long = entry(id).crc

    // The encrypted file is copied as it is: the content stays encrypted and is never held in memory.
    override fun copy(source: UUID, target: UUID) {
        val entry = entry(source)
        if (source == target) return
        entries.remove(target)
        removeThumbnail(target)
        try {
            Files.copy(file(source), file(target), StandardCopyOption.REPLACE_EXISTING)
        } catch (e: NoSuchFileException) {
            throw DamagedProjectFileException("The temporary file of $source is gone", e)
        }
        entries[target] = entry
        thumbnails[source]?.let { type ->
            try {
                Files.copy(thumbnailFile(source), thumbnailFile(target), StandardCopyOption.REPLACE_EXISTING)
                thumbnails[target] = type
            } catch (_: NoSuchFileException) {
                // A lost thumbnail is no reason to refuse the content; the copy simply has none.
            }
        }
    }

    override fun writeThumbnail(id: UUID, thumbnail: Thumbnail) {
        entry(id)
        Files.write(thumbnailFile(id), cipher.encrypt(thumbnail.content))
        thumbnails[id] = thumbnail.type
    }

    override fun readThumbnail(id: UUID): Thumbnail? {
        checkOpen()
        return thumbnails[id]?.let { Thumbnail(it, load(thumbnailFile(id), id)) }
    }

    override fun hasThumbnail(id: UUID): Boolean {
        checkOpen()
        return thumbnails.containsKey(id)
    }

    override fun remove(id: UUID) {
        checkOpen()
        entries.remove(id)
        Files.deleteIfExists(file(id))
        removeThumbnail(id)
    }

    override fun clear() {
        checkOpen()
        entries.clear()
        thumbnails.clear()
        deleteFiles()
    }

    override fun close() {
        if (closed) return
        closed = true
        cipher.close()
        blocks.close()
        entries.clear()
        thumbnails.clear()
        if (Files.exists(directory)) {
            deleteFiles()
            Files.delete(directory)
        }
    }

    // Every file of the directory, not only the known ones: a failed write may have left a partial file.
    private fun deleteFiles() {
        Files.newDirectoryStream(directory).use { files -> files.forEach(Files::delete) }
    }

    private fun removeThumbnail(id: UUID) {
        if (thumbnails.remove(id) != null) Files.deleteIfExists(thumbnailFile(id))
    }

    private fun load(file: Path, id: UUID): ByteArray =
        try {
            cipher.decrypt(Files.readAllBytes(file))
        } catch (e: TamperedDataException) {
            throw TamperedProjectFileException(e)
        } catch (e: NoSuchFileException) {
            throw DamagedProjectFileException("The temporary file of $id is gone", e)
        }

    private fun entry(id: UUID): Entry {
        checkOpen()
        return entries[id] ?: throw NoSuchElementException("No media content for $id")
    }

    private fun file(id: UUID): Path = directory.resolve(id.toString())

    private fun thumbnailFile(id: UUID): Path = directory.resolve("$id.thumb")

    private fun checkOpen() = check(!closed) { "The media store is closed" }

    private class Entry(val size: Long, val crc: Long)

    // Reports a changed block as what it is for a project, like every other reading of the store.
    private class StoredContent(private val content: SeekableByteChannel) : SeekableByteChannel by content {

        override fun read(dst: ByteBuffer): Int =
            try {
                content.read(dst)
            } catch (e: TamperedDataException) {
                throw TamperedProjectFileException(e)
            }

        override fun position(newPosition: Long): SeekableByteChannel = apply { content.position(newPosition) }
    }
}
