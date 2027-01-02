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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import java.io.IOException
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * Tests of [ProjectManager.addHistoryEntry]. The manager is a singleton, so every test starts and ends on a fresh empty
 * project and with a thread check that accepts the test thread, which is no FX thread.
 */
class ProjectManagerHistoryTest {

    private val originalCheck = ProjectManager.threadCheck
    private val originalDispatcher = ProjectManager.fxDispatcher
    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the image files, project files and temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    private val edited = "edited picture".toByteArray()

    private val medium: ProjectMediaModel
        get() = ProjectManager.projectProperty.mediaModels.single()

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

    private fun imageFile(): Path {
        val file = directory.resolve("Sunset.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    // One imported medium in a saved project, so the project has no unsaved changes.
    private fun savedMedium(): ProjectMediaModel {
        ProjectManager.importAndWait(ProjectManager.projectProperty, listOf(imageFile()))
        ProjectManager.saveAndWait(directory.resolve("project.hai"))
        return medium
    }

    private fun content(medium: ProjectMediaModel, index: Int): ByteArray =
        ProjectManager.resolveContent(medium.historyModels[index]).use { it.readAllBytes() }

    private fun add(data: HistoryEntryData = FilterEntryData(NegativeFilterSettings), content: ByteArray = edited) =
        ProjectManager.addHistoryEntry(medium, "Negative", content, data)

    /**
     * Use case: the result of an edit becomes the current version of the medium, with its name, its data, the extension
     * `png` and its content; the original stays as it was.
     */
    @Test
    fun `adding an entry appends a new current version`() {
        savedMedium()
        val original = content(medium, 0)

        val entry = add()

        assertEquals(2, medium.historyModels.size)
        assertSame(medium.historyModels.last(), entry)
        assertEquals("Negative", entry.name)
        assertEquals("png", entry.extension)
        assertEquals(FilterEntryData(NegativeFilterSettings), entry.data)
        assertArrayEquals(edited, content(medium, 1))
        assertArrayEquals(original, content(medium, 0))
    }

    /**
     * Use case: the user interface names the size of every version without reading its content; a version the open
     * project holds no content for, because the project was replaced, counts 0.
     */
    @Test
    fun `the size of a version is that of its content`() {
        savedMedium()
        val original = content(medium, 0)

        val entry = add()

        assertEquals(original.size.toLong(), ProjectManager.contentSize(medium.historyModels.first()))
        assertEquals(edited.size.toLong(), ProjectManager.contentSize(entry))

        ProjectManager.reset()

        assertEquals(0L, ProjectManager.contentSize(entry))
    }

    /**
     * Use case: the size of a version is asked for off the FX thread, which is refused.
     */
    @Test
    fun `asking for a size off the FX thread is refused`() {
        savedMedium()
        val entry = medium.historyModels.first()
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.contentSize(entry) }
    }

    /**
     * Use case: a new version is an unsaved change.
     */
    @Test
    fun `adding an entry marks the project as modified`() {
        savedMedium()
        assertFalse(ProjectManager.hasUnsavedChanges)

        add()

        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a project with a filtered and a cropped version is saved and opened again; every version keeps its name,
     * an empty one included, its data and its content.
     */
    @Test
    fun `added entries survive saving and loading`() {
        savedMedium()
        val filter = FilterEntryData(BlackWhiteFilterSettings(threshold = 0.25))
        val crop = CropEntryData(1, 0, 1, 2)
        ProjectManager.addHistoryEntry(medium, "Black and White", "filtered".toByteArray(), filter)
        ProjectManager.addHistoryEntry(medium, "", "cropped".toByteArray(), crop)
        val file = directory.resolve("edited.hai")

        ProjectManager.saveAndWait(file)
        ProjectManager.reset()
        ProjectManager.loadAndWait(file)

        val history = medium.historyModels
        assertEquals(listOf("", "Black and White", ""), history.map { it.name })
        assertEquals(listOf(OriginalEntryData, filter, crop), history.map { it.data })
        assertArrayEquals("filtered".toByteArray(), content(medium, 1))
        assertArrayEquals("cropped".toByteArray(), content(medium, 2))
    }

    /**
     * Use case: content that was staged becomes a version with its own kind of file, which is saved and loaded like any
     * other.
     */
    @Test
    fun `staged content becomes a version and survives saving and loading`() {
        savedMedium()
        val staged = ProjectManager.stageContent()
        staged.write("trimmed video".byteInputStream())
        val data = TrimEntryData(100, 900)

        ProjectManager.addHistoryEntry(medium, "Trim", staged, "mp4", data)
        staged.discard()
        assertTrue(ProjectManager.hasUnsavedChanges)
        val file = directory.resolve("trimmed.hai")
        ProjectManager.saveAndWait(file)
        ProjectManager.reset()
        ProjectManager.loadAndWait(file)

        assertEquals("mp4", medium.historyModels.last().extension)
        assertEquals(data, medium.historyModels.last().data)
        assertArrayEquals("trimmed video".toByteArray(), content(medium, 1))
    }

    /**
     * Use case: staged content that is discarded, too large, empty or not written at all makes no version.
     */
    @Test
    fun `staged content that is not complete makes no version`() {
        savedMedium()
        val data = TrimEntryData(0, 1)
        fun assertRefused(staged: StagedContent) {
            assertThrows(IllegalArgumentException::class.java) {
                ProjectManager.addHistoryEntry(medium, "Trim", staged, "mp4", data)
            }
        }

        assertRefused(ProjectManager.stageContent())
        val discarded = ProjectManager.stageContent().apply { write("content".byteInputStream()) }
        discarded.discard()
        assertRefused(discarded)
        val large = ProjectManager.stageContent(maxSize = 4)
        assertThrows(ContentTooLargeException::class.java) { large.write("content".byteInputStream()) }
        assertRefused(large)
        val empty = ProjectManager.stageContent()
        assertThrows(IOException::class.java) { empty.write(ByteArray(0).inputStream()) }
        assertRefused(empty)
        val foreign = ProjectManager.stageContent().apply { write("content".byteInputStream()) }
        ProjectManager.reset()
        ProjectManager.importAndWait(ProjectManager.projectProperty, listOf(imageFile()))
        assertRefused(foreign)

        assertEquals(1, medium.historyModels.size)
    }

    /**
     * Use case: removing a medium takes the content of its added versions along.
     */
    @Test
    fun `deleting the medium removes the content of an added version`() {
        savedMedium()
        val entry = add()

        ProjectManager.delete(listOf(medium))

        assertThrows(NoSuchElementException::class.java) { ProjectManager.resolveContent(entry) }
    }

    /**
     * Use case: a call from another thread than the FX thread is refused and changes nothing.
     */
    @Test
    fun `adding an entry off the FX thread is refused`() {
        savedMedium()
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { add() }

        assertEquals(1, medium.historyModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: while a save runs, the project must not change, so a new version is refused.
     */
    @Test
    fun `adding an entry while saving is refused`() {
        savedMedium()
        // The end of the save never reaches the FX thread, so it stays running until the abort of the clean up.
        ProjectManager.fxDispatcher = { }
        ProjectManager.save()

        assertThrows(OperationInProgressException::class.java) { add() }

        assertEquals(1, medium.historyModels.size)
    }

    /**
     * Use case: a medium that was removed from the project gets no version any more.
     */
    @Test
    fun `adding an entry to a removed medium is refused`() {
        val removed = savedMedium()
        ProjectManager.delete(listOf(removed))

        assertThrows(IllegalArgumentException::class.java) {
            ProjectManager.addHistoryEntry(removed, "Negative", edited, FilterEntryData(NegativeFilterSettings))
        }
        assertEquals(1, removed.historyModels.size)
    }

    /**
     * Use case: only the first version of a medium is the original, so no edit can be stored as one.
     */
    @Test
    fun `adding a further original is refused`() {
        savedMedium()

        assertThrows(IllegalArgumentException::class.java) { add(data = OriginalEntryData) }

        assertEquals(1, medium.historyModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a version without content is refused.
     */
    @Test
    fun `adding an entry without content is refused`() {
        savedMedium()

        assertThrows(IllegalArgumentException::class.java) { add(content = ByteArray(0)) }

        assertEquals(1, medium.historyModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a medium with as many versions as a project file can hold gets no further one, so the project stays one
     * that can be saved.
     */
    @Test
    fun `adding more versions than a file can hold is refused`() {
        savedMedium()
        repeat(ProjectFileFormat.HISTORY_MAX_SIZE - 1) { add() }

        assertThrows(IllegalArgumentException::class.java) { add() }

        assertEquals(ProjectFileFormat.HISTORY_MAX_SIZE, medium.historyModels.size)
    }
}
