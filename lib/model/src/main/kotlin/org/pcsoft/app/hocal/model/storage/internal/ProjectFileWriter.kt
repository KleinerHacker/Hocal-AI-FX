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

import org.pcsoft.app.hocal.crypto.DerivedKey
import org.pcsoft.app.hocal.crypto.KeyDerivation
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.manifest.ManifestException
import org.pcsoft.app.hocal.model.project.manifest.ManifestWriter
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectFileException
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.pcsoft.app.hocal.thumbnail.Thumbnail

/**
 * Writes a project file: the plain header followed by a ZIP with `manifest.yaml` first and the media files
 * as the tree of the project places them, encrypted as a whole if a password is given.
 *
 * The project is validated and compared with the media store before the first byte is written. A given
 * password array is overwritten before a write function returns, so a caller that saves again passes a copy.
 *
 * Every thumbnail the store holds is written behind its version. A thumbnail that is damaged or too large is left out
 * and never fails the save, because it can be created again.
 *
 * @param limits Bounds the written file has to keep.
 */
class ProjectFileWriter(private val limits: StorageLimits = StorageLimits()) {

    /**
     * Writes [project] to [path]. The content goes into a temporary file beside it first, which then
     * replaces the target atomically, so a failed save leaves the previous file as it was.
     *
     * @throws InvalidProjectFileException if the project must not be written.
     */
    fun write(project: Project, store: MediaStore, path: Path, password: CharArray? = null) {
        prepare(project, store, path, password).commit()
    }

    /**
     * Writes [project] completely into a temporary file beside [path] and returns it, without touching [path]. The
     * writing is interruptible: if the thread is interrupted, the channel closes, the temporary file is deleted and
     * the call fails. The caller replaces the target with [PreparedProjectFile.commit] or drops the file with
     * [PreparedProjectFile.discard].
     *
     * @throws InvalidProjectFileException if the project must not be written.
     */
    fun prepare(project: Project, store: MediaStore, path: Path, password: CharArray? = null): PreparedProjectFile {
        try {
            val target = path.toAbsolutePath()
            val temporary = target.resolveSibling(".${target.fileName}.${UUID.randomUUID()}.tmp")
            try {
                FileChannel.open(temporary, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use { channel ->
                    write(project, store, channel, password)
                    channel.force(true)
                }
            } catch (e: Throwable) {
                try {
                    Files.deleteIfExists(temporary)
                } catch (suppressed: Exception) {
                    e.addSuppressed(suppressed)
                }
                throw e
            }
            return PreparedProjectFile(temporary, target)
        } finally {
            password?.fill('\u0000')
        }
    }

    /**
     * Writes [project] to [channel], from its current position on. The channel has to be seekable, because
     * the header gets the hash of the content after the content was written. It is left open.
     *
     * @throws InvalidProjectFileException if the project must not be written.
     */
    fun write(project: Project, store: MediaStore, channel: SeekableByteChannel, password: CharArray? = null) {
        var key: DerivedKey? = null
        try {
            ProjectValidator.validate(project)
            val layout = project.zipEntries()
            checkContent(layout, store)
            val yaml = encode(project)

            key = password?.let { KeyDerivation.createKey(it) }
            val header = HeaderBlock.of(key?.parameters)
            HeaderBlock.write(channel, header, key) { content ->
                ZipOutputStream(content).use { zip -> writeEntries(zip, yaml, layout, store) }
            }
        } finally {
            key?.close()
            password?.fill('\u0000')
        }
    }

    private fun checkContent(layout: Map<String, ZipContent>, store: MediaStore) {
        if (layout.values.count { it !is ZipContent.Thumbnail } + 1 > limits.maxEntries) {
            invalid("The project has too many ZIP entries")
        }
        for ((id) in layout.values.filterIsInstance<ZipContent.Version>()) {
            if (id !in store) invalid("The media store has no content for $id")
            if (store.size(id) > limits.maxMediaSize) invalid("The media content of $id is too large")
        }
    }

    private fun encode(project: Project): ByteArray {
        val bytes = ByteArrayOutputStream()
        try {
            ManifestWriter.write(project, bytes)
        } catch (e: ManifestException) {
            val entry = ProjectFileFormat.MANIFEST_ENTRY_NAME
            throw InvalidProjectFileException("The project cannot be written as $entry", e)
        }
        if (bytes.size() > limits.maxManifestSize) invalid("${ProjectFileFormat.MANIFEST_ENTRY_NAME} is too large")
        return bytes.toByteArray()
    }

    private fun writeEntries(
        zip: ZipOutputStream,
        yaml: ByteArray,
        layout: Map<String, ZipContent>,
        store: MediaStore,
    ) {
        zip.putNextEntry(entry(ProjectFileFormat.MANIFEST_ENTRY_NAME))
        zip.write(yaml)
        zip.closeEntry()
        for ((name, content) in layout) {
            when (content) {
                ZipContent.Directory -> writeStored(zip, name, ByteArray(0), 0)
                // Streamed out of the store, so a large version is never held in memory.
                is ZipContent.Version -> writeStored(zip, name, store.size(content.id), store.crc(content.id)) { output ->
                    store.open(content.id).use { Channels.newInputStream(it).transferTo(output) }
                }
                is ZipContent.Thumbnail -> readThumbnail(store, content.id)?.let { thumbnail ->
                    val bytes = thumbnail.content
                    writeStored(zip, name + thumbnail.type.key, bytes, CRC32().apply { update(bytes) }.value)
                }
            }
        }
    }

    private fun writeStored(zip: ZipOutputStream, name: String, content: ByteArray, crc: Long) {
        writeStored(zip, name, content.size.toLong(), crc) { it.write(content) }
    }

    private fun writeStored(zip: ZipOutputStream, name: String, size: Long, crc: Long, content: (OutputStream) -> Unit) {
        val entry = entry(name)
        entry.method = ZipEntry.STORED
        entry.size = size
        entry.compressedSize = size
        entry.crc = crc
        zip.putNextEntry(entry)
        content(zip)
        zip.closeEntry()
    }

    // Only errors of the thumbnail itself are ignored; one of the disk or an interruption still ends the save.
    private fun readThumbnail(store: MediaStore, id: UUID): Thumbnail? =
        try {
            store.readThumbnail(id)?.takeIf { it.content.size <= limits.maxThumbnailSize }
        } catch (_: ProjectFileException) {
            null
        }

    // A fixed local time: the file does not depend on the time or the time zone it was written in.
    private fun entry(name: String): ZipEntry = ZipEntry(name).apply { setTimeLocal(ENTRY_TIME) }

    private fun invalid(message: String): Nothing = throw InvalidProjectFileException(message)

    private companion object {
        val ENTRY_TIME: LocalDateTime = LocalDateTime.of(2000, 1, 1, 0, 0)
    }
}
