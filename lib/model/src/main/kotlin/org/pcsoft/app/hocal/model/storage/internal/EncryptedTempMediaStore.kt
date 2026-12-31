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
import org.pcsoft.app.hocal.crypto.TamperedDataException
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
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
 * overwrites the key; files that survive an unclean shutdown can never be read again.
 *
 * @param parent Existing directory the own directory of the store is created in, by default the temporary
 * directory of the system.
 */
class EncryptedTempMediaStore(
    parent: Path = Path.of(System.getProperty("java.io.tmpdir")),
) : MediaStore {

    /** The own directory of this store; nobody outside this library needs to know where it is. */
    internal val directory: Path = Files.createTempDirectory(parent, "hocal-media-")

    private val cipher = RecordCipher.newKey().let { key -> RecordCipher(key).also { key.fill(0) } }
    // Read by several threads at once: a save or an export reads while an import writes.
    private val entries = ConcurrentHashMap<UUID, Entry>()
    // The entries that have a thumbnail, with its kind.
    private val thumbnails = ConcurrentHashMap<UUID, ThumbnailType>()
    @Volatile
    private var closed = false

    override fun write(id: UUID, content: ByteArray) {
        checkOpen()
        entries.remove(id)
        removeThumbnail(id)
        Files.write(file(id), cipher.encrypt(content))
        entries[id] = Entry(content.size.toLong(), CRC32().apply { update(content) }.value)
    }

    override fun read(id: UUID): ByteArray {
        entry(id)
        return load(file(id), id)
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
}
