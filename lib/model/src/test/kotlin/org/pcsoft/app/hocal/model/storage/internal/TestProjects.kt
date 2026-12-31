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

import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * The reference project of the storage tests, the same one the reference files hold, and helpers to build
 * project files.
 */
object TestProjects {

    /** Folder `Portraits` in the project root. */
    val PORTRAITS: UUID = UUID.fromString("11111111-1111-4111-8111-111111111111")

    /** Empty folder `Drafts` inside `Portraits`. */
    val DRAFTS: UUID = UUID.fromString("22222222-2222-4222-8222-222222222222")

    /** Media file `Anna` inside `Portraits`. */
    val ANNA: UUID = UUID.fromString("33333333-3333-4333-8333-333333333333")

    /** First version of `Anna`. */
    val ANNA_FIRST: UUID = UUID.fromString("44444444-4444-4444-8444-444444444444")

    /** Second version of `Anna`. */
    val ANNA_SECOND: UUID = UUID.fromString("55555555-5555-4555-8555-555555555555")

    /** Media file `Sunset` in the project root. */
    val SUNSET: UUID = UUID.fromString("66666666-6666-4666-8666-666666666666")

    /** Only version of `Sunset`. */
    val SUNSET_FIRST: UUID = UUID.fromString("77777777-7777-4777-8777-777777777777")

    /** Media content of the reference project by history entry. */
    val contents: Map<UUID, String> = mapOf(
        ANNA_FIRST to "content of Anna version 1",
        ANNA_SECOND to "content of Anna version 2",
        SUNSET_FIRST to "content of Sunset",
    )

    /** The bytes every PNG begins with. */
    private val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    /** Content that stands for a thumbnail; the storage does not look into it. */
    fun thumbnail(text: String): ByteArray = pngSignature + text.toByteArray()

    /** Thumbnails of the reference project by history entry, one for every version. */
    val thumbnails: Map<UUID, ByteArray> = mapOf(
        ANNA_FIRST to thumbnail("thumbnail of Anna version 1"),
        ANNA_SECOND to thumbnail("thumbnail of Anna version 2"),
        SUNSET_FIRST to thumbnail("thumbnail of Sunset"),
    )

    /** A fresh instance of the reference project. */
    fun project(): Project {
        fun entry(id: UUID, extension: String, created: String, data: HistoryEntryData = OriginalEntryData, name: String = "") =
            HistoryEntry(id, extension, Instant.parse(created), data, name)

        val anna = ProjectMedia(
            ANNA,
            "Anna",
            mutableListOf(
                entry(ANNA_FIRST, "png", "2026-01-01T10:16:00Z"),
                entry(ANNA_SECOND, "png", "2026-01-02T11:30:00Z", FilterEntryData(NegativeFilterSettings), "Negative"),
            ),
        )
        val sunset = ProjectMedia(SUNSET, "Sunset", mutableListOf(entry(SUNSET_FIRST, "png", "2026-01-01T12:00:00Z")))
        return Project(
            ProjectInfo(
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-02T11:30:00Z"),
            ),
            mutableListOf(
                ProjectFolder(
                    PORTRAITS,
                    "Portraits",
                    mutableListOf(ProjectFolder(DRAFTS, "Drafts")),
                    mutableListOf(anna),
                ),
            ),
            mutableListOf(sunset),
        )
    }

    /** A memory store that holds the content of the reference project. */
    fun store(): MemoryMediaStore =
        MemoryMediaStore().also { store -> contents.forEach { (id, text) -> store.write(id, text.toByteArray()) } }

    /** Like [store], with the thumbnail of every version. */
    fun storeWithThumbnails(): MemoryMediaStore =
        store().also { store -> thumbnails.forEach { (id, bytes) -> store.writeThumbnail(id, Thumbnail(ThumbnailType.IMAGE, bytes)) } }

    /** The reference project with the content of [store] as a project file, encrypted if a password is given. */
    fun fileBytes(password: String? = null, store: MediaStore = TestProjects.store()): ByteArray {
        val path = Files.createTempFile("hocal-test-", ".hai")
        return try {
            ProjectFileWriter().write(project(), store, path, password?.toCharArray())
            Files.readAllBytes(path)
        } finally {
            Files.delete(path)
        }
    }

    /** A ZIP with the given entries, in their order; directories and files are stored uncompressed. */
    fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            for ((name, content) in entries) {
                val entry = ZipEntry(name)
                entry.method = ZipEntry.STORED
                entry.size = content.size.toLong()
                entry.compressedSize = content.size.toLong()
                entry.crc = CRC32().apply { update(content) }.value
                zip.putNextEntry(entry)
                zip.write(content)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    /** A plain project file around the given ZIP entries, however wrong they are. */
    fun plainFile(vararg entries: Pair<String, ByteArray>): ByteArray = plainFileOf(zip(*entries))

    /** A plain project file around [content], with the matching hash in its header. */
    fun plainFileOf(content: ByteArray): ByteArray =
        "HOCALPRJ".toByteArray() + byteArrayOf(0, 1, 0) +
            MessageDigest.getInstance("SHA-512").digest(content) + content
}
