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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.manifest.ManifestWriter
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.MissingThumbnails
import org.pcsoft.app.hocal.model.storage.NewerProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectFileHeader
import org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Tests of [ProjectFileReader].
 */
class ProjectFileReaderTest {

    private companion object {
        val plain by lazy { TestProjects.fileBytes() }
        val encrypted by lazy { TestProjects.fileBytes("secret") }

        /** `manifest.yaml` of a project with one media file in its root. */
        val smallProject = Project().apply {
            media.add(ProjectMedia(TestProjects.SUNSET, "Sunset", mutableListOf(HistoryEntry(TestProjects.SUNSET_FIRST, "png"))))
        }
        val yaml = "manifest.yaml" to ManifestWriter.writeString(smallProject).toByteArray()
        val folder = "${TestProjects.SUNSET}/" to ByteArray(0)
        val file = "${TestProjects.SUNSET}/${TestProjects.SUNSET_FIRST}.png" to "pixels".toByteArray()
        val thumbnailName = "${TestProjects.SUNSET}/${TestProjects.SUNSET_FIRST}.thumb.image"
    }

    @TempDir
    lateinit var directory: Path

    private fun read(
        bytes: ByteArray,
        password: String? = null,
        store: MediaStore = MemoryMediaStore(),
        limits: StorageLimits = StorageLimits(),
    ): Project = ProjectFileReader(limits).read(ByteArrayInputStream(bytes), store, password?.toCharArray())

    private inline fun <reified E : ProjectFileException> assertRefused(
        bytes: ByteArray,
        password: String? = null,
        limits: StorageLimits = StorageLimits(),
    ) {
        val store = MemoryMediaStore()

        assertThrows(E::class.java) { read(bytes, password, store, limits) }
        assertTrue(store.ids.isEmpty()) { "Content stayed in the store: ${store.ids}" }
    }

    private fun flipped(bytes: ByteArray, position: Int) =
        bytes.copyOf().also { it[position] = (it[position] + 1).toByte() }

    /** Replaces every occurrence of [old] by [new] of the same length, to build entry names ZIP writers refuse. */
    private fun patched(bytes: ByteArray, old: String, new: String): ByteArray =
        String(bytes, Charsets.ISO_8859_1).replace(old, new).toByteArray(Charsets.ISO_8859_1)

    private fun assertContents(store: MediaStore) {
        TestProjects.contents.forEach { (id, text) -> assertEquals(text, String(store.read(id))) }
    }

    /**
     * Use case: a saved file is read from its path with tree, names, history and media content.
     */
    @Test
    fun `a plain file is read from its path`() {
        val path = Files.write(directory.resolve("plain.hai"), plain)
        val store = MemoryMediaStore()

        val project = ProjectFileReader().read(path, store)

        assertEquals(TestProjects.project(), project)
        assertContents(store)
    }

    /**
     * Use case: an encrypted file is read with its password, and the password array is overwritten.
     */
    @Suppress("KotlinMisorderedAssertEqualsArguments")
    @Test
    fun `an encrypted file is read with its password`() {
        val path = Files.write(directory.resolve("encrypted.hai"), encrypted)
        val password = "secret".toCharArray()
        val store = MemoryMediaStore()

        val project = ProjectFileReader().read(path, store, password)

        assertEquals(TestProjects.project(), project)
        assertContents(store)
        assertArrayEquals(CharArray(6), password)
    }

    /**
     * Use case: reading into a directory store works as into any other.
     */
    @Test
    fun `media content goes into a directory store`() {
        EncryptedTempMediaStore(directory).use { store ->
            read(plain, store = store)

            assertContents(store)
        }
    }

    /**
     * Use case: a password given for a plain file is not needed and does no harm.
     */
    @Test
    fun `a password for a plain file is ignored`() {
        assertEquals(TestProjects.project(), read(plain, "secret"))
    }

    /**
     * Use case: the stream of the caller is not closed.
     */
    @Test
    fun `the given stream stays open`() {
        var closed = false
        val input = object : ByteArrayInputStream(plain) {
            override fun close() {
                closed = true
            }
        }

        ProjectFileReader().read(input, MemoryMediaStore())

        assertFalse(closed)
    }

    /**
     * Use case: the header tells without a password whether one is required.
     */
    @Test
    fun `the header is read without a password`() {
        val reader = ProjectFileReader()

        assertEquals(ProjectFileHeader(1, false), reader.readHeader(Files.write(directory.resolve("a.hai"), plain)))
        assertEquals(ProjectFileHeader(1, true), reader.readHeader(Files.write(directory.resolve("b.hai"), encrypted)))
    }

    /**
     * Use case: a project whose `manifest.yaml` is several megabytes large can be written and read again.
     */
    @Test
    fun `a large project is read back`() {
        val project = Project()
        val store = MemoryMediaStore()
        repeat(20_000) { index ->
            val media = ProjectMedia(name = "Media $index", history = mutableListOf(HistoryEntry(extension = "png")))
            project.media.add(media)
            store.write(media.history[0].id, ByteArray(1))
        }
        assertTrue(ManifestWriter.writeString(project).length > 3 * 1024 * 1024)
        val path = directory.resolve("large.hai")
        ProjectFileWriter().write(project, store, path)

        assertEquals(20_000, read(Files.readAllBytes(path)).media.size)
    }

    /**
     * Use case: an encrypted file cannot be read without a password.
     */
    @Test
    fun `a missing password is reported`() {
        assertRefused<ProjectPasswordRequiredException>(encrypted)
    }

    /**
     * Use case: a wrong or empty password is reported as such.
     */
    @ParameterizedTest
    @ValueSource(strings = ["", "Secret"])
    fun `a wrong password is reported`(password: String) {
        assertRefused<WrongProjectPasswordException>(encrypted, password)
    }

    /**
     * Use case: a foreign file and a newer file version are told apart.
     */
    @Test
    fun `foreign and newer files are refused`() {
        assertRefused<InvalidProjectFileException>("something else".toByteArray())
        assertRefused<NewerProjectFileException>(flipped(plain, 9))
    }

    /**
     * Use case: a changed byte of the encrypted content, of the base IV in the header, of the mode or of the
     * hash is detected; a changed check value looks like a wrong password.
     */
    @Test
    fun `manipulation of an encrypted file is detected`() {
        // Header: magic 8, version 2, mode 1, derivation 1, iterations 4, salt 16, base IV 12, block size 4,
        // check value 32, hash 64.
        assertRefused<TamperedProjectFileException>(flipped(encrypted, encrypted.size - 1), "secret")
        assertRefused<TamperedProjectFileException>(flipped(encrypted, 200), "secret")
        assertRefused<TamperedProjectFileException>(flipped(encrypted, 32), "secret")
        assertRefused<WrongProjectPasswordException>(flipped(encrypted, 50), "secret")
        assertRefused<InvalidProjectFileException>(flipped(encrypted, 10), "secret")
        assertRefused<DamagedProjectFileException>(flipped(encrypted, 100), "secret")
    }

    /**
     * Use case: a cut encrypted file is detected.
     */
    @ParameterizedTest
    @ValueSource(ints = [1, 16, 500])
    fun `a cut encrypted file is detected`(missing: Int) {
        assertRefused<TamperedProjectFileException>(encrypted.copyOf(encrypted.size - missing), "secret")
    }

    /**
     * Use case: a plain file cut inside its end record, its central directory or an entry is damaged, and
     * content already stored is removed again.
     */
    @ParameterizedTest
    @ValueSource(ints = [1, 22, 300, 1200])
    fun `a cut plain file is detected`(missing: Int) {
        assertRefused<DamagedProjectFileException>(plain.copyOf(plain.size - missing))
    }

    /**
     * Use case: a file that ends right behind the header lost its content.
     */
    @Test
    fun `a file without content is refused`() {
        assertRefused<DamagedProjectFileException>(plain.copyOf(75))
    }

    /**
     * Use case: damage no ZIP check sees, here in the central directory, is found by the hash.
     */
    @Test
    fun `damage in the central directory is detected`() {
        assertRefused<DamagedProjectFileException>(flipped(plain, plain.size - 30))
    }

    /**
     * Use case: bytes behind the ZIP are detected.
     */
    @Test
    fun `appended bytes are detected`() {
        assertRefused<DamagedProjectFileException>(plain + ByteArray(5))
    }

    /**
     * Use case: a changed byte in stored media content breaks its CRC.
     */
    @Test
    fun `changed media content is detected`() {
        assertRefused<DamagedProjectFileException>(patched(plain, "content of Sunset", "content of Sunsex"))
    }

    /**
     * Use case: an entry name that is no valid text is damage.
     */
    @Test
    fun `a broken entry name is detected`() {
        val zip = patched(TestProjects.zip(yaml, folder, file), ".png", ".\u00ff\u00fe\u00fd")

        assertRefused<DamagedProjectFileException>(TestProjects.plainFileOf(zip))
    }

    /**
     * Use case: the minimal well formed file the following tests damage is read.
     */
    @Test
    fun `a handmade file is read`() {
        assertEquals(smallProject, read(TestProjects.plainFile(yaml, folder, file)))
    }

    /**
     * Use case: `manifest.yaml` must be present, come first, be well formed and describe a valid project.
     */
    @Test
    fun `a wrong project yaml is refused`() {
        val invalid = String(yaml.second).replace("Sunset", "a/b").toByteArray()

        assertRefused<InvalidProjectFileException>(TestProjects.plainFile())
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile(folder, yaml, file))
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile("manifest.yaml" to "info: [".toByteArray()))
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile("manifest.yaml" to invalid, folder, file))
    }

    /**
     * Use case: a history entry without content and a directory without its entry are refused.
     */
    @Test
    fun `missing entries are refused`() {
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile(yaml, folder))
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile(yaml, file))
    }

    /**
     * Use case: an entry the YAML does not know, also a second `manifest.yaml`, is refused.
     */
    @Test
    fun `unknown entries are refused`() {
        assertRefused<InvalidProjectFileException>(
            TestProjects.plainFile(yaml, folder, file, "extra.txt" to ByteArray(1)),
        )
        val twice = patched(
            TestProjects.zip(yaml, folder, file, "project.yamX" to yaml.second),
            "project.yamX",
            "manifest.yaml",
        )
        assertRefused<InvalidProjectFileException>(TestProjects.plainFileOf(twice))
    }

    /**
     * Use case: the same entry twice is refused.
     */
    @Test
    fun `duplicate entries are refused`() {
        val other = file.first.dropLast(1) + "X"
        val zip = TestProjects.zip(yaml, folder, file, other to file.second)

        assertRefused<InvalidProjectFileException>(TestProjects.plainFileOf(patched(zip, other, file.first)))
    }

    /**
     * Use case: a directory entry carries no content.
     */
    @Test
    fun `a directory with content is refused`() {
        assertRefused<InvalidProjectFileException>(
            TestProjects.plainFile(yaml, folder.first to ByteArray(1), file),
        )
    }

    /**
     * Use case: entry names that try to leave the ZIP root are refused.
     */
    @ParameterizedTest
    @ValueSource(strings = ["../evil", "/evil", "a/../../evil", "a\\evil", "c:evil"])
    fun `zip slip names are refused`(name: String) {
        val error = assertThrows(InvalidProjectFileException::class.java) {
            read(TestProjects.plainFile(yaml, name to ByteArray(1)))
        }

        assertTrue(error.message!!.startsWith("Unsafe"))
    }

    /**
     * Use case: a file that exceeds a limit of the reader is refused.
     */
    @Test
    fun `limits apply when reading`() {
        assertRefused<InvalidProjectFileException>(plain, limits = StorageLimits(maxEntries = 7))
        assertRefused<InvalidProjectFileException>(plain, limits = StorageLimits(maxManifestSize = 100))
        assertRefused<InvalidProjectFileException>(plain, limits = StorageLimits(maxMediaSize = 20))
    }

    /**
     * Use case: a project is saved with its thumbnails, plain or encrypted, and opened again. Every thumbnail is back at
     * its version and none is reported as missing.
     */
    @ParameterizedTest
    @ValueSource(strings = ["", "secret"])
    fun `thumbnails are read back`(password: String) {
        val secret = password.ifEmpty { null }
        val store = MemoryMediaStore()

        val project = read(TestProjects.fileBytes(secret, TestProjects.storeWithThumbnails()), secret, store)

        assertEquals(TestProjects.project(), project)
        assertContents(store)
        TestProjects.thumbnails.forEach { (id, bytes) -> assertArrayEquals(bytes, store.readThumbnail(id)!!.content) }
        assertEquals(MissingThumbnails(emptyList()), project.missingThumbnails(store))
    }

    /**
     * Use case: a file with thumbnails for some versions only is read, and exactly the others are reported.
     */
    @Test
    fun `versions without a thumbnail are reported`() {
        val source = TestProjects.store()
        val bytes = TestProjects.thumbnails.getValue(TestProjects.ANNA_SECOND)
        source.writeThumbnail(TestProjects.ANNA_SECOND, Thumbnail(ThumbnailType.IMAGE, bytes))
        val store = MemoryMediaStore()

        val project = read(TestProjects.fileBytes(store = source), store = store)

        assertEquals(setOf(TestProjects.ANNA_SECOND), store.thumbnailIds)
        assertEquals(
            listOf(TestProjects.ANNA_FIRST, TestProjects.SUNSET_FIRST),
            project.missingThumbnails(store).entries.map { it.id },
        )
    }

    /**
     * Use case: an empty thumbnail does not keep the project from opening; its version counts as one without a thumbnail.
     */
    @Test
    fun `an empty thumbnail is ignored`() {
        val store = MemoryMediaStore()

        val project = read(TestProjects.plainFile(yaml, folder, file, thumbnailName to ByteArray(0)), store = store)

        assertEquals(smallProject, project)
        assertFalse(store.hasThumbnail(TestProjects.SUNSET_FIRST))
        assertEquals(listOf(TestProjects.SUNSET_FIRST), project.missingThumbnails(store).entries.map { it.id })
    }

    /**
     * Use case: the file holds a thumbnail of a kind nobody knows, for instance of a newer version of the application.
     * The project opens, the thumbnail is left aside without even being asked about, and the version counts as one
     * without a thumbnail.
     */
    @Test
    fun `a thumbnail of an unknown kind is ignored`() {
        val store = MemoryMediaStore()
        val asked = ArrayList<Thumbnail>()
        val reader = ProjectFileReader(acceptThumbnail = { asked += it; true })
        val name = "${thumbnailName.removeSuffix("image")}wave"
        val bytes = TestProjects.plainFile(yaml, folder, file, name to "waveform".toByteArray())

        val project = reader.read(bytes.inputStream(), store)

        assertTrue(asked.isEmpty())
        assertFalse(store.hasThumbnail(TestProjects.SUNSET_FIRST))
        assertEquals(listOf(TestProjects.SUNSET_FIRST), project.missingThumbnails(store).entries.map { it.id })
    }

    /**
     * Use case: a version has one thumbnail. A second one of another kind, and a name without a kind, are refused.
     */
    @Test
    fun `a second thumbnail and one without a kind are refused`() {
        val content = TestProjects.thumbnail("Sunset")
        val stem = thumbnailName.removeSuffix("image")

        assertRefused<InvalidProjectFileException>(
            TestProjects.plainFile(yaml, folder, file, thumbnailName to content, "${stem}wave" to content),
        )
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile(yaml, folder, file, stem to content))
    }

    /**
     * Use case: whoever opens the file knows more about thumbnails than the storage and refuses one. The project opens, and the version counts as one without a thumbnail.
     */
    @Test
    fun `a refused thumbnail is ignored`() {
        val store = MemoryMediaStore()
        val thumbnail = TestProjects.thumbnail("Sunset")
        val asked = ArrayList<Thumbnail>()
        val reader = ProjectFileReader(acceptThumbnail = { asked += it; false })

        val bytes = TestProjects.plainFile(yaml, folder, file, thumbnailName to thumbnail)
        val project = reader.read(bytes.inputStream(), store)

        assertEquals(smallProject, project)
        assertEquals(ThumbnailType.IMAGE, asked.single().type)
        assertArrayEquals(thumbnail, asked.single().content)
        assertFalse(store.hasThumbnail(TestProjects.SUNSET_FIRST))
        assertEquals(listOf(TestProjects.SUNSET_FIRST), project.missingThumbnails(store).entries.map { it.id })
    }

    /**
     * Use case: the checksum of the thumbnail inside the ZIP is wrong while the file itself is intact. The thumbnail is
     * ignored, and what stands behind it is still read.
     */
    @Test
    fun `a thumbnail with a wrong checksum is ignored`() {
        val store = MemoryMediaStore()
        val zip = patched(
            TestProjects.zip(yaml, folder, file, thumbnailName to TestProjects.thumbnail("Sunset A")),
            "Sunset A",
            "Sunset B",
        )

        assertEquals(smallProject, read(TestProjects.plainFileOf(zip), store = store))

        assertEquals(setOf(TestProjects.SUNSET_FIRST), store.ids)
        assertTrue(store.thumbnailIds.isEmpty())
    }

    /**
     * Use case: a byte of a thumbnail changed after the file was written. That is damage of the file, found by its hash
     * like any other.
     */
    @Test
    fun `damage inside a thumbnail is found by the hash`() {
        val bytes = TestProjects.fileBytes(store = TestProjects.storeWithThumbnails())

        assertRefused<DamagedProjectFileException>(patched(bytes, "thumbnail of Sunset", "thumbnail of Sunsex"))
    }

    /**
     * Use case: a thumbnail in front of its version, which the application never writes, counts as missing.
     */
    @Test
    fun `a thumbnail in front of its version is ignored`() {
        val store = MemoryMediaStore()
        val thumbnail = thumbnailName to TestProjects.thumbnail("Sunset")

        assertEquals(smallProject, read(TestProjects.plainFile(yaml, folder, thumbnail, file), store = store))

        assertTrue(store.thumbnailIds.isEmpty())
    }

    /**
     * Use case: a thumbnail that belongs to no version, one outside of the directory of its medium and the same one twice
     * are refused like every other unknown or duplicate entry.
     */
    @Test
    fun `orphan and duplicate thumbnails are refused`() {
        val content = TestProjects.thumbnail("Sunset")
        val orphan = "${TestProjects.SUNSET}/${TestProjects.ANNA_FIRST}.thumb.image"
        val misplaced = "${TestProjects.SUNSET_FIRST}.thumb.image"
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile(yaml, folder, file, orphan to content))
        assertRefused<InvalidProjectFileException>(TestProjects.plainFile(yaml, folder, file, misplaced to content))

        val other = thumbnailName.dropLast(1) + "X"
        val twice = TestProjects.zip(yaml, folder, file, thumbnailName to content, other to content)
        assertRefused<InvalidProjectFileException>(TestProjects.plainFileOf(patched(twice, other, thumbnailName)))
    }

    /**
     * Use case: a thumbnail beyond the limit is no thumbnail any more but an attempt to exhaust the memory; the file is
     * refused. The number of thumbnails does not count against the limit of ZIP entries.
     */
    @Test
    fun `limits apply to thumbnails`() {
        val bytes = TestProjects.fileBytes(store = TestProjects.storeWithThumbnails())

        assertRefused<InvalidProjectFileException>(bytes, limits = StorageLimits(maxThumbnailSize = 20))
        assertEquals(TestProjects.project(), read(bytes, limits = StorageLimits(maxEntries = 8)))
    }
}
