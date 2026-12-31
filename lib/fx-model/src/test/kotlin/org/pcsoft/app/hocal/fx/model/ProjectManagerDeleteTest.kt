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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.ProjectFolder
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * Tests of [ProjectManager.delete]. The manager is a singleton, so every test starts and ends on a fresh empty project
 * and with a thread check that accepts the test thread, which is no FX thread. The media come from [ProjectManager.import],
 * so they have real content in the media store.
 */
class ProjectManagerDeleteTest {

    private val originalCheck = ProjectManager.threadCheck

    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the image files and the temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    private val root: ProjectContainerModel
        get() = ProjectManager.projectProperty

    /** Lets the test thread pass as FX thread, redirects the temporary files and starts on an empty project. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        System.setProperty("java.io.tmpdir", directory.resolve("tmp").also(Files::createDirectories).toString())
    }

    /** Leaves an empty project behind and restores the original check of the FX thread and the temporary directory. */
    @AfterEach
    fun restore() {
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        ProjectManager.threadCheck = originalCheck
    }

    // Imports pictures of the given names into [target] and leaves the project without unsaved changes, as after a save.
    private fun addMedia(target: ProjectContainerModel, vararg names: String): List<ProjectMediaModel> {
        val files = names.map { name ->
            directory.resolve("$name.png").also { check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", it.toFile())) }
        }
        val imported = ProjectManager.importAndWait(target, files).imported
        assertEquals(names.size, imported.size)
        return imported
    }

    private fun markSaved() {
        val file = directory.resolve("saved.hai")
        ProjectManager.saveAndWait(file)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    private fun contentExists(medium: ProjectMediaModel): Boolean =
        try {
            ProjectManager.resolveContent(medium.historyModels[0]).use { true }
        } catch (_: NoSuchElementException) {
            false
        }

    /**
     * Use case: deleting one medium of the project root removes exactly that medium, leaves the others and their content
     * alone, removes its own content from the media store, and marks the project as having unsaved changes.
     */
    @Test
    fun `delete removes the medium and its content and marks the project as modified`() {
        val media = addMedia(root, "one", "two", "three")
        markSaved()

        val removed = ProjectManager.delete(listOf(media[1]))

        assertEquals(1, removed)
        assertEquals(listOf("one", "three"), root.mediaModels.map { it.name })
        assertEquals(listOf("one", "three"), root.media.map { it.name })
        assertFalse(contentExists(media[1]))
        assertTrue(contentExists(media[0]))
        assertTrue(contentExists(media[2]))
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: deleting several media removes all of them, also when they lie in different folders, each from its own
     * container, with all content, and the folders stay.
     */
    @Test
    fun `delete removes several media from different containers`() {
        root.folders = listOf(ProjectFolder(name = "Folder", folders = mutableListOf(ProjectFolder(name = "Nested"))))
        val inRoot = addMedia(root, "root one", "root two")
        val inFolder = addMedia(root.folderModels[0], "folder one", "folder two")
        val inNested = addMedia(root.folderModels[0].folderModels[0], "nested one")
        markSaved()

        val removed = ProjectManager.delete(listOf(inRoot[0], inFolder[1], inNested[0]))

        assertEquals(3, removed)
        assertEquals(listOf("root two"), root.mediaModels.map { it.name })
        assertEquals(listOf("folder one"), root.folderModels[0].mediaModels.map { it.name })
        assertTrue(root.folderModels[0].folderModels[0].mediaModels.isEmpty())
        assertEquals(1, root.folderModels.size)
        assertEquals(1, root.folderModels[0].folderModels.size)
        listOf(inRoot[0], inFolder[1], inNested[0]).forEach { assertFalse(contentExists(it)) }
        assertTrue(contentExists(inRoot[1]))
        assertTrue(contentExists(inFolder[0]))
    }

    /**
     * Use case: a medium the open project does not hold - for instance one of a project that was replaced - is ignored: it
     * is not counted and the project stays unmodified; an empty list does nothing either.
     */
    @Test
    fun `delete ignores media that are not in the project and an empty list`() {
        val old = addMedia(root, "old")[0]
        ProjectManager.reset()
        val current = addMedia(root, "current")
        markSaved()

        assertEquals(0, ProjectManager.delete(listOf(old)))
        assertEquals(0, ProjectManager.delete(emptyList()))

        assertEquals(listOf("current"), root.mediaModels.map { it.name })
        assertTrue(contentExists(current[0]))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the same medium named twice is removed once and counted once.
     */
    @Test
    fun `delete counts a medium named twice once`() {
        val media = addMedia(root, "one", "two")

        assertEquals(1, ProjectManager.delete(listOf(media[0], media[0])))
        assertEquals(listOf("two"), root.mediaModels.map { it.name })
    }

    /**
     * Use case: the manager belongs to the FX thread; a call from another thread is refused and changes nothing.
     */
    @Test
    fun `delete is refused outside of the FX thread`() {
        val media = addMedia(root, "one")
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.delete(media) }

        ProjectManager.threadCheck = { true }
        assertEquals(listOf("one"), root.mediaModels.map { it.name })
    }
}
