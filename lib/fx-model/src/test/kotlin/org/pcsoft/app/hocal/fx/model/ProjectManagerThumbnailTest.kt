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

package org.pcsoft.app.hocal.fx.model

import javafx.collections.ListChangeListener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * Tests of the thumbnails of the [ProjectManager]: reading and storing one and the list of the versions that have none.
 * The manager is a singleton, so every test starts and ends on a fresh empty project and with a thread check that accepts
 * the test thread, which is no FX thread.
 */
class ProjectManagerThumbnailTest {

    private val originalCheck = ProjectManager.threadCheck
    private val originalDispatcher = ProjectManager.fxDispatcher
    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the image files, project files and temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    private val root: ProjectContainerModel
        get() = ProjectManager.projectProperty

    private val missing: List<HistoryEntryModel>
        get() = ProjectManager.entriesWithoutThumbnail

    private val thumbnail: ByteArray = png(3)

    /** Lets the test thread pass as FX thread, redirects the temporary files and starts on an empty project. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        System.setProperty("java.io.tmpdir", directory.resolve("tmp").also(Files::createDirectories).toString())
    }

    /** Ends everything that still runs, leaves an empty project behind and restores the manager. */
    @AfterEach
    fun restore() {
        ProjectManager.threadCheck = { true }
        ProjectManager.abort()
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.reset()
        ProjectManager.fxDispatcher = originalDispatcher
        ProjectManager.threadCheck = originalCheck
    }

    private fun png(size: Int): ByteArray = ByteArrayOutputStream().also {
        check(ImageIO.write(BufferedImage(size, size, BufferedImage.TYPE_INT_RGB), "png", it))
    }.toByteArray()

    private fun addMedium(name: String, target: ProjectContainerModel = root): ProjectMediaModel {
        val file = Files.createTempDirectory(directory, "image").resolve("$name.png")
        Files.write(file, png(2))
        return ProjectManager.importAndWait(target, listOf(file)).imported.single()
    }

    private fun addVersion(medium: ProjectMediaModel): HistoryEntryModel =
        ProjectManager.addHistoryEntry(medium, "Negative", png(2), FilterEntryData(NegativeFilterSettings))

    private fun read(entry: HistoryEntryModel): ByteArray? = ProjectManager.thumbnail(entry)?.content

    private fun image(bytes: ByteArray): Thumbnail = Thumbnail(ThumbnailType.IMAGE, bytes)

    private fun save(name: String): Path = directory.resolve(name).also { ProjectManager.saveAndWait(it) }

    /**
     * Use case: an imported image and a version an edit adds have no thumbnail yet. Both are listed, and asking for their
     * thumbnail gives nothing instead of an error.
     */
    @Test
    fun `new versions are listed`() {
        assertTrue(missing.isEmpty())

        val medium = addMedium("Sunset")
        assertEquals(medium.historyModels.toList(), missing)

        addVersion(medium)
        assertEquals(medium.historyModels.toList(), missing)
        assertEquals(2, missing.size)
        medium.historyModels.forEach { assertNull(ProjectManager.thumbnail(it)) }
    }

    /**
     * Use case: a created thumbnail is stored. It can be read, its version leaves the list while the others stay, and the
     * user is not asked to save, because nothing of the project has changed.
     */
    @Test
    fun `a stored thumbnail is read and leaves the list`() {
        val medium = addMedium("Sunset")
        val edited = addVersion(medium)
        save("project.hai")

        ProjectManager.thumbnails.store(medium.historyModels[0], image(thumbnail))

        assertArrayEquals(thumbnail, read(medium.historyModels[0]))
        assertNull(read(edited))
        assertEquals(listOf(edited), missing)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: storing a thumbnail while the project has unsaved changes does not hide these.
     */
    @Test
    fun `storing a thumbnail keeps unsaved changes`() {
        val medium = addMedium("Sunset")

        ProjectManager.thumbnails.store(medium.historyModels[0], image(thumbnail))

        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a project is saved with its thumbnails and opened again. They are there at once and nothing is listed, so
     * none has to be created a second time.
     */
    @Test
    fun `thumbnails survive saving and loading`() {
        ProjectManager.thumbnails.store(addMedium("Sunset").historyModels[0], image(thumbnail))
        val file = save("project.hai")
        ProjectManager.reset()

        ProjectManager.loadAndWait(file)

        assertArrayEquals(thumbnail, read(ProjectManager.projectProperty.mediaModels[0].historyModels[0]))
        assertTrue(missing.isEmpty())
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a file without thumbnails is opened. Every version is listed, also those of media inside of folders, and
     * the project counts as unchanged.
     */
    @Test
    fun `a loaded file without thumbnails lists all versions`() {
        val folder = ProjectManager.createFolder(ProjectManager.createFolder(root, "Outer"), "Inner")
        addVersion(addMedium("Sunset"))
        addMedium("Beach", folder)
        val file = save("project.hai")
        ProjectManager.reset()

        ProjectManager.loadAndWait(file)

        val project = ProjectManager.projectProperty
        val inner = project.folderModels[0].folderModels[0]
        assertEquals(
            (project.mediaModels[0].historyModels + inner.mediaModels[0].historyModels).toSet(),
            missing.toSet(),
        )
        assertEquals(3, missing.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: "New" discards the project. Nothing of it stays listed and its thumbnails are gone.
     */
    @Test
    fun `a replaced project takes list and thumbnails along`() {
        val first = addMedium("Sunset").historyModels[0]
        addMedium("Beach")
        ProjectManager.thumbnails.store(first, image(thumbnail))

        ProjectManager.reset()

        assertTrue(missing.isEmpty())
        assertNull(ProjectManager.thumbnail(first))
        assertThrows(NoSuchElementException::class.java) { ProjectManager.thumbnails.store(first, image(thumbnail)) }
    }

    /**
     * Use case: media and folders are deleted. Their versions are not listed any more, and a thumbnail that is finished
     * too late finds no content to belong to.
     */
    @Test
    fun `deleted media leave the list`() {
        val folder = ProjectManager.createFolder(root, "Folder")
        val inFolder = addMedium("Beach", folder).historyModels[0]
        val medium = addMedium("Sunset")
        val kept = addMedium("Forest")

        ProjectManager.delete(listOf(medium))
        ProjectManager.deleteFolder(folder)

        assertEquals(kept.historyModels.toList(), missing)
        assertThrows(NoSuchElementException::class.java) { ProjectManager.thumbnails.store(inFolder, image(thumbnail)) }
        assertEquals(kept.historyModels.toList(), missing)
    }

    /**
     * Use case: a medium is moved while its thumbnail is being created. It is listed with its new model, and the thumbnail
     * stored for the old one still reaches it.
     */
    @Test
    fun `a moved medium keeps its place in the list`() {
        val folder = ProjectManager.createFolder(root, "Folder")
        val medium = addMedium("Sunset")
        val before = medium.historyModels[0]

        val moved = ProjectManager.moveMediaAndWait(listOf(medium), folder).single()
        assertEquals(moved.historyModels.toList(), missing)

        ProjectManager.thumbnails.store(before, image(thumbnail))
        assertTrue(missing.isEmpty())
        assertArrayEquals(thumbnail, read(moved.historyModels[0]))
    }

    /**
     * Use case: copies show the same picture as their originals, so pasted media and folders take over the thumbnails;
     * only a copy of a version without one is listed.
     */
    @Test
    fun `copies take over the thumbnail`() {
        val folder = ProjectManager.createFolder(root, "Folder")
        val medium = addMedium("Sunset", folder)
        ProjectManager.thumbnails.store(medium.historyModels[0], image(thumbnail))
        val edited = addVersion(medium)

        ProjectManager.copyMedia(listOf(medium))
        val pasted = ProjectManager.pasteMediaAndWait(root).single()
        ProjectManager.copyFolder(folder)
        val pastedInFolder = ProjectManager.pasteFolder(root).mediaModels.single()

        for (copy in listOf(pasted, pastedInFolder)) {
            assertNotEquals(medium.historyModels[0].id, copy.historyModels[0].id)
            assertArrayEquals(thumbnail, read(copy.historyModels[0]))
        }
        assertEquals(setOf(edited, pasted.historyModels[1], pastedInFolder.historyModels[1]), missing.toSet())
    }

    /**
     * Use case: whoever creates the missing thumbnails watches the list. It reports a new version and a stored thumbnail,
     * stays quiet while something else changes, and cannot be changed from outside.
     */
    @Test
    fun `the list reports its changes only`() {
        var reports = 0
        val listener = ListChangeListener<HistoryEntryModel> { reports++ }
        ProjectManager.entriesWithoutThumbnail.addListener(listener)
        try {
            val medium = addMedium("Sunset")
            assertEquals(1, reports)

            ProjectManager.renameMedia(medium, "Sunrise")
            ProjectManager.createFolder(root, "Folder")
            assertEquals(1, reports)

            assertThrows(UnsupportedOperationException::class.java) { ProjectManager.entriesWithoutThumbnail.clear() }

            ProjectManager.thumbnails.store(medium.historyModels[0], image(thumbnail))
            assertEquals(2, reports)
        } finally {
            ProjectManager.entriesWithoutThumbnail.removeListener(listener)
        }
    }

    /**
     * Use case: like every operation of the manager, reading belongs to the FX thread; a call from another one is refused.
     */
    @Test
    fun `reading a thumbnail off the FX thread is refused`() {
        val entry = addMedium("Sunset").historyModels[0]
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.thumbnail(entry) }

        assertEquals(listOf(entry), missing)
        ProjectManager.threadCheck = { true }
        assertNull(ProjectManager.thumbnail(entry))
        assertNotNull(ProjectManager.resolveContent(entry))
    }
}
