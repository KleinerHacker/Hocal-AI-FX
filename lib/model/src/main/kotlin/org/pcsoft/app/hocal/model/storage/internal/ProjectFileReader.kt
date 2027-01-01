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
import org.pcsoft.app.hocal.crypto.TamperedDataException
import org.pcsoft.app.hocal.crypto.WrongPasswordException
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.ProjectNameRules
import org.pcsoft.app.hocal.model.project.manifest.ManifestException
import org.pcsoft.app.hocal.model.project.manifest.ManifestReader
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectFileHeader
import org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Reads a project file sequentially, without ever seeking in it. The content is compared with the hash of
 * the header, so a damaged file is refused.
 *
 * The media content goes into the given [MediaStore], which is expected to be the new, empty store of the
 * project being opened. If reading fails, what was already written into it is removed again. A given
 * password array is overwritten before a read function returns.
 *
 * A version may have a thumbnail in the file, which goes into the store as well. A version without one, or with one
 * that is unusable, is no error; [missingThumbnails] tells which versions these are.
 *
 * @param limits Bounds a file has to keep.
 * @param acceptThumbnail Tells whether a thumbnail is usable. The storage does not look into thumbnails, so by default
 * every one of a known kind is; a refused one counts as missing.
 */
class ProjectFileReader(
    private val limits: StorageLimits = StorageLimits(),
    private val acceptThumbnail: (Thumbnail) -> Boolean = { true },
) {

    /**
     * Reads the plain header of the file at [path] only; no password is needed.
     */
    fun readHeader(path: Path): ProjectFileHeader = Files.newInputStream(path).use { HeaderBlock.read(it).info }

    /**
     * Reads the project file at [path].
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the file cannot be read as a project.
     */
    fun read(path: Path, store: MediaStore, password: CharArray? = null): Project =
        try {
            Files.newInputStream(path).buffered().use { read(it, store, password) }
        } finally {
            password?.fill('\u0000')
        }

    /**
     * Reads a project file from [input], which must end with the file. The stream is left open.
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the content cannot be read as a project.
     */
    fun read(input: InputStream, store: MediaStore, password: CharArray? = null): Project {
        var key: DerivedKey? = null
        try {
            val header = HeaderBlock.read(input)
            if (header.info.encrypted) {
                if (password == null) throw ProjectPasswordRequiredException()
                if (password.isEmpty()) throw WrongProjectPasswordException()
                key = header.openKey(password)
            }
            return readContent(header.contentInput(input, key), store)
        } catch (e: WrongPasswordException) {
            throw WrongProjectPasswordException(e)
        } catch (e: TamperedDataException) {
            throw TamperedProjectFileException(e)
        } catch (e: ZipException) {
            throw DamagedProjectFileException("The ZIP content is broken", e)
        } catch (e: EOFException) {
            throw DamagedProjectFileException("The file is cut", e)
        } finally {
            key?.close()
            password?.fill('\u0000')
        }
    }

    private fun readContent(content: VerifyingInputStream, store: MediaStore): Project {
        val written = ArrayList<UUID>()
        var complete = false
        try {
            val project = ZipInputStream(content).use { zip ->
                try {
                    val project = readProject(zip)
                    val missing = readEntries(zip, project.zipEntries(), store, written)
                    content.verify()
                    if (missing.isNotEmpty()) invalid("Missing ZIP entries: $missing")
                    project
                } catch (e: InvalidProjectFileException) {
                    // A damaged file is reported as damaged, not as whatever the damage made of it.
                    content.verify()
                    throw e
                }
            }
            complete = true
            return project
        } finally {
            if (!complete) written.forEach(store::remove)
        }
    }

    private fun readProject(zip: ZipInputStream): Project {
        if (nextEntry(zip)?.name != ProjectFileFormat.MANIFEST_ENTRY_NAME) {
            invalid("The first ZIP entry is not ${ProjectFileFormat.MANIFEST_ENTRY_NAME}")
        }
        val manifest = readBounded(zip, limits.maxManifestSize, ProjectFileFormat.MANIFEST_ENTRY_NAME)
        val project = try {
            ManifestReader.read(ByteArrayInputStream(manifest))
        } catch (e: ManifestException) {
            throw InvalidProjectFileException("${ProjectFileFormat.MANIFEST_ENTRY_NAME} is malformed", e)
        }
        ProjectValidator.validate(project)
        return project
    }

    /**
     * Reads the entries behind `manifest.yaml` and returns the names of [layout] the ZIP has to hold but does not.
     */
    private fun readEntries(
        zip: ZipInputStream,
        layout: Map<String, ZipContent>,
        store: MediaStore,
        written: MutableList<UUID>,
    ): Set<String> {
        val required = layout.filterValues { it !is ZipContent.Thumbnail }.keys
        if (required.size + 1 > limits.maxEntries) invalid("The project has too many ZIP entries")
        val seen = HashSet<String>()
        while (true) {
            val name = nextEntry(zip)?.name ?: break
            checkPath(name)
            // A thumbnail is listed without its kind, which only the file itself tells.
            val kind = name.substringAfterLast('.', "")
            val stem = name.removeSuffix(kind)
            val isThumbnail = ProjectNameRules.isValidExtension(kind) && layout[stem] is ZipContent.Thumbnail
            val key = if (isThumbnail) stem else name
            val content = layout[key]?.takeIf { isThumbnail || it !is ZipContent.Thumbnail }
                ?: invalid("Unknown ZIP entry '$name'")
            if (!seen.add(key)) invalid("Duplicate ZIP entry '$name'")
            when (content) {
                ZipContent.Directory -> if (zip.read() >= 0) invalid("The directory entry '$name' has content")
                is ZipContent.Version -> {
                    written.add(content.id)
                    // Streamed into the store, so a large version is never held in memory.
                    store.write(content.id, BoundedEntry(zip, limits.maxMediaSize, name))
                }
                is ZipContent.Thumbnail -> {
                    val bytes = readThumbnail(zip, name)
                    // The writer places a thumbnail behind its version; anywhere else it counts as missing.
                    // A kind nobody knows, for instance of a newer version of the application, counts as missing as well.
                    val type = ThumbnailType.forKey(kind)
                    val thumbnail = if (bytes != null && type != null) Thumbnail(type, bytes) else null
                    if (thumbnail != null && content.id in store && acceptThumbnail(thumbnail)) {
                        store.writeThumbnail(content.id, thumbnail)
                    }
                }
            }
        }
        return required - seen
    }

    /**
     * The thumbnail in the current entry, or `null` if it is unusable. That never fails the load, because a thumbnail
     * can be created again; damage of the file itself is still found by the hash of the header.
     */
    private fun readThumbnail(zip: ZipInputStream, name: String): ByteArray? {
        val bytes = try {
            readBounded(zip, limits.maxThumbnailSize, name)
        } catch (_: ZipException) {
            return null
        }
        return bytes.takeIf { it.isNotEmpty() }
    }

    // Entry names are never used as paths of the file system; a climbing one is refused all the same.
    private fun checkPath(name: String) {
        if (name.startsWith("/") || '\\' in name || ':' in name || name.split('/').any { it == ".." }) {
            invalid("Unsafe ZIP entry name '$name'")
        }
    }

    private fun nextEntry(zip: ZipInputStream): ZipEntry? =
        try {
            zip.nextEntry
        } catch (e: IllegalArgumentException) {
            throw DamagedProjectFileException("A ZIP entry name is broken", e)
        }

    private fun readBounded(zip: ZipInputStream, limit: Int, name: String): ByteArray {
        val bytes = zip.readNBytes(limit + 1)
        if (bytes.size > limit) invalid("The ZIP entry '$name' is too large")
        return bytes
    }

    private fun invalid(message: String): Nothing = throw InvalidProjectFileException(message)

    // The current entry of the ZIP, refused as soon as it holds more than [limit] bytes. The ZIP is not closed.
    private inner class BoundedEntry(
        private val zip: InputStream,
        private val limit: Int,
        private val name: String,
    ) : InputStream() {

        private var total = 0L

        override fun read(): Int = zip.read().also { if (it >= 0) count(1) }

        override fun read(b: ByteArray, off: Int, len: Int): Int = zip.read(b, off, len).also { if (it > 0) count(it) }

        private fun count(bytes: Int) {
            total += bytes
            if (total > limit) invalid("The ZIP entry '$name' is too large")
        }
    }
}
