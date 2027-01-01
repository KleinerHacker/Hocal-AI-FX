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
import org.junit.jupiter.params.provider.ValueSource
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Tests of [ProjectFileWriter].
 */
class ProjectFileWriterTest {

    @TempDir
    lateinit var directory: Path

    private val plainHeaderLength = 75

    private fun entries(file: ByteArray): List<ZipEntry> =
        ZipInputStream(file.inputStream(plainHeaderLength, file.size - plainHeaderLength)).use { zip ->
            generateSequence { zip.nextEntry }.toList()
        }

    private fun assertRefused(
        writer: ProjectFileWriter = ProjectFileWriter(),
        store: MediaStore = TestProjects.store(),
        project: Project = TestProjects.project(),
    ) {
        assertThrows(InvalidProjectFileException::class.java) {
            writer.write(project, store, directory.resolve("refused.hai"))
        }
        assertEquals(0L, Files.list(directory).use { it.count() })
    }

    /**
     * Use case: `manifest.yaml` comes first and is compressed; the directories and files follow the tree,
     * directories named by their UUID, files uncompressed with their extension.
     */
    @Test
    fun `entries follow the tree of the project`() {
        val entries = entries(TestProjects.fileBytes())
        val portraits = "${TestProjects.PORTRAITS}/"
        val anna = "$portraits${TestProjects.ANNA}/"
        val sunset = "${TestProjects.SUNSET}/"

        assertEquals(
            listOf(
                "manifest.yaml",
                portraits,
                "$portraits${TestProjects.DRAFTS}/",
                anna,
                "$anna${TestProjects.ANNA_FIRST}.png",
                "$anna${TestProjects.ANNA_SECOND}.png",
                sunset,
                "$sunset${TestProjects.SUNSET_FIRST}.png",
            ),
            entries.map { it.name },
        )
        assertEquals(ZipEntry.DEFLATED, entries.first().method)
        entries.drop(1).forEach { assertEquals(ZipEntry.STORED, it.method) }
    }

    /**
     * Use case: a thumbnail stands uncompressed right behind its version, named after it, and only where there is one.
     */
    @Test
    fun `thumbnails stand behind their versions`() {
        val store = TestProjects.store()
        store.writeThumbnail(TestProjects.ANNA_FIRST, Thumbnail(ThumbnailType.IMAGE, TestProjects.thumbnails.getValue(TestProjects.ANNA_FIRST)))
        store.writeThumbnail(TestProjects.SUNSET_FIRST, Thumbnail(ThumbnailType.IMAGE, TestProjects.thumbnails.getValue(TestProjects.SUNSET_FIRST)))

        val files = entries(TestProjects.fileBytes(store = store)).filterNot { it.isDirectory }.drop(1)

        assertEquals(
            listOf(
                "${TestProjects.ANNA_FIRST}.png",
                "${TestProjects.ANNA_FIRST}.thumb.image",
                "${TestProjects.ANNA_SECOND}.png",
                "${TestProjects.SUNSET_FIRST}.png",
                "${TestProjects.SUNSET_FIRST}.thumb.image",
            ),
            files.map { it.name.substringAfterLast('/') },
        )
        files.forEach { assertEquals(ZipEntry.STORED, it.method) }
    }

    /**
     * Use case: a thumbnail that is too large or that the store cannot read any more is left out; the project itself is
     * saved with all of its content.
     */
    @Test
    fun `an unusable thumbnail does not fail the save`() {
        val path = directory.resolve("project.hai")
        val broken = object : MediaStore by TestProjects.storeWithThumbnails() {
            override fun readThumbnail(id: UUID): Thumbnail? = throw DamagedProjectFileException("gone")
        }

        ProjectFileWriter().write(TestProjects.project(), broken, path)
        assertArrayEquals(TestProjects.fileBytes(), Files.readAllBytes(path))

        ProjectFileWriter(StorageLimits(maxThumbnailSize = 10))
            .write(TestProjects.project(), TestProjects.storeWithThumbnails(), path)
        assertArrayEquals(TestProjects.fileBytes(), Files.readAllBytes(path))
    }

    /**
     * Use case: a project with a large version, a video for instance, is saved and opened again, plain and with a
     * password; every byte of the content is as it was and no file of a store holds it in the clear.
     */
    @ParameterizedTest
    @ValueSource(strings = ["", "secret"])
    fun `a large version survives saving and opening`(password: String) {
        val secret = password.ifEmpty { null }
        val path = directory.resolve("large.hai")
        val large = ByteArray(5 * 1024 * 1024 + 17) { (it % 251).toByte() }
        val project = TestProjects.project()
        val id = TestProjects.contents.keys.first()

        EncryptedTempMediaStore(directory).use { source ->
            TestProjects.contents.forEach { (key, text) -> source.write(key, text.toByteArray()) }
            source.write(id, large.inputStream())
            ProjectFileWriter().write(project, source, path, secret?.toCharArray())
        }

        EncryptedTempMediaStore(directory).use { target ->
            ProjectFileReader().read(path, target, secret?.toCharArray())

            assertArrayEquals(large, target.read(id))
            assertEquals(large.size.toLong(), target.size(id))
        }
    }

    /**
     * Use case: a project at the limit of ZIP entries can still be saved when its thumbnails are added.
     */
    @Test
    fun `thumbnails do not count as entries`() {
        val path = directory.resolve("project.hai")

        ProjectFileWriter(StorageLimits(maxEntries = 8))
            .write(TestProjects.project(), TestProjects.storeWithThumbnails(), path)

        assertEquals(11, entries(Files.readAllBytes(path)).size)
    }

    /**
     * Use case: writing the same project twice gives the same plain file.
     */
    @Test
    fun `plain output is deterministic`() {
        assertArrayEquals(TestProjects.fileBytes(), TestProjects.fileBytes())
    }

    /**
     * Use case: the header holds the SHA-512 of the content behind it.
     */
    @Test
    fun `header holds the hash of the content`() {
        val file = TestProjects.fileBytes()

        assertArrayEquals(
            MessageDigest.getInstance("SHA-512").digest(file.copyOfRange(plainHeaderLength, file.size)),
            file.copyOfRange(11, plainHeaderLength),
        )
    }

    /**
     * Use case: with a password neither a name nor media content nor a thumbnail is readable in the file, the header
     * says encrypted, and the password array is overwritten.
     */
    @Suppress("KotlinMisorderedAssertEqualsArguments")
    @Test
    fun `encrypted output hides everything behind the header`() {
        val path = directory.resolve("encrypted.hai")
        val password = "secret".toCharArray()

        ProjectFileWriter().write(TestProjects.project(), TestProjects.storeWithThumbnails(), path, password)

        val bytes = Files.readAllBytes(path)
        val text = String(bytes, Charsets.ISO_8859_1)
        assertEquals("HOCALPRJ", text.take(8))
        assertEquals(1, bytes[10].toInt())
        assertFalse(text.contains("manifest.yaml"))
        assertFalse(text.contains("content of"))
        assertFalse(text.contains("thumb"))
        assertArrayEquals(CharArray(6), password)
    }

    /**
     * Use case: the channel of the caller is not closed and ends up behind the file, neither for a plain nor
     * for an encrypted one.
     */
    @Test
    fun `the given channel stays open`() {
        val path = directory.resolve("channel.hai")
        for (password in listOf(null, "secret")) {
            FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
                ProjectFileWriter()
                    .write(TestProjects.project(), TestProjects.store(), channel, password?.toCharArray())

                assertTrue(channel.isOpen)
                assertEquals(channel.size(), channel.position())
            }
        }
    }

    /**
     * Use case: an invalid project is never written, and no file is created for it.
     */
    @Test
    fun `an invalid project is not written`() {
        assertRefused(project = TestProjects.project().apply { folders[0].name = "a/b" })
    }

    /**
     * Use case: a tree nested deeper than `manifest.yaml` can express is refused before anything is written.
     */
    @Test
    fun `a too deeply nested project is refused`() {
        val project = TestProjects.project()
        var folder = project.folders[0].folders[0]
        repeat(600) { index ->
            val child = ProjectFolder(name = "Level $index")
            folder.folders.add(child)
            folder = child
        }

        assertRefused(project = project)
    }

    /**
     * Use case: a history entry without content in the store is noticed before anything is written.
     */
    @Test
    fun `missing media content is refused`() {
        assertRefused(store = TestProjects.store().apply { remove(TestProjects.ANNA_SECOND) })
    }

    /**
     * Use case: nothing is written that exceeds a limit and could therefore not be read again.
     */
    @Test
    fun `limits apply when writing`() {
        assertRefused(ProjectFileWriter(StorageLimits(maxEntries = 7)))
        assertRefused(ProjectFileWriter(StorageLimits(maxManifestSize = 100)))
        assertRefused(ProjectFileWriter(StorageLimits(maxMediaSize = 5)))
    }

    /**
     * Use case: saving over an existing file replaces it and leaves no temporary file, and the password array
     * is overwritten.
     */
    @Suppress("KotlinMisorderedAssertEqualsArguments")
    @Test
    fun `saving replaces the file`() {
        val path = Files.writeString(directory.resolve("project.hai"), "previous")
        val password = "secret".toCharArray()

        ProjectFileWriter().write(TestProjects.project(), TestProjects.store(), path, password)

        assertEquals("HOCALPRJ", String(Files.readAllBytes(path), 0, 8))
        assertEquals(listOf(path), Files.list(directory).use { it.toList() })
        assertArrayEquals(CharArray(6), password)
    }

    /**
     * Use case: a save that fails in the middle leaves the previous file as it was and no temporary file.
     */
    @Test
    fun `a failed save keeps the previous file`() {
        val path = Files.writeString(directory.resolve("project.hai"), "previous")
        val failing = object : MediaStore by TestProjects.store() {
            override fun open(id: UUID): SeekableByteChannel = throw IOException("disk failure")
        }

        assertThrows(IOException::class.java) { ProjectFileWriter().write(TestProjects.project(), failing, path) }

        assertEquals("previous", Files.readString(path))
        assertEquals(listOf(path), Files.list(directory).use { it.toList() })
    }

    /**
     * Use case: the writing alone does not touch the target. After `prepare` the previous file is as it was and a temporary
     * file lies beside it; the password array is overwritten.
     */
    @Suppress("KotlinMisorderedAssertEqualsArguments")
    @Test
    fun `prepare leaves the target untouched`() {
        val path = Files.writeString(directory.resolve("project.hai"), "previous")
        val password = "secret".toCharArray()

        ProjectFileWriter().prepare(TestProjects.project(), TestProjects.store(), path, password)

        assertEquals("previous", Files.readString(path))
        assertEquals(2, Files.list(directory).use { it.count() })
        assertArrayEquals(CharArray(6), password)
    }

    /**
     * Use case: the replacing is the second step. After `commit` the target holds the new project and no temporary file
     * is left.
     */
    @Test
    fun `commit replaces the target and removes the temporary file`() {
        val path = Files.writeString(directory.resolve("project.hai"), "previous")
        val prepared = ProjectFileWriter().prepare(TestProjects.project(), TestProjects.store(), path)

        prepared.commit()

        assertEquals("HOCALPRJ", String(Files.readAllBytes(path), 0, 8))
        assertEquals(listOf(path), Files.list(directory).use { it.toList() })
    }

    /**
     * Use case: a prepared file that is not wanted any more is dropped; the target keeps its previous content and
     * no temporary file is left, also if it is dropped twice.
     */
    @Test
    fun `discard keeps the target and removes the temporary file`() {
        val path = Files.writeString(directory.resolve("project.hai"), "previous")
        val prepared = ProjectFileWriter().prepare(TestProjects.project(), TestProjects.store(), path)

        prepared.discard()
        prepared.discard()

        assertEquals("previous", Files.readString(path))
        assertEquals(listOf(path), Files.list(directory).use { it.toList() })
    }

    /**
     * Use case: a thread that is interrupted while the project is written ends the writing with an error and leaves no
     * temporary file and the previous target; this is how an abort stops a save before the replacing begins.
     */
    @Test
    fun `an interrupted writing leaves no temporary file`() {
        val path = Files.writeString(directory.resolve("project.hai"), "previous")
        val base = TestProjects.store()
        val interrupting = object : MediaStore by base {
            override fun open(id: UUID): SeekableByteChannel {
                Thread.currentThread().interrupt()
                return base.open(id)
            }
        }
        var failure: Throwable? = null
        val thread = Thread {
            try {
                ProjectFileWriter().prepare(TestProjects.project(), interrupting, path)
            } catch (e: Throwable) {
                failure = e
            }
        }

        thread.start()
        thread.join()

        assertTrue(failure is IOException, "Expected an IOException but was $failure")
        assertEquals("previous", Files.readString(path))
        assertEquals(listOf(path), Files.list(directory).use { it.toList() })
    }
}
