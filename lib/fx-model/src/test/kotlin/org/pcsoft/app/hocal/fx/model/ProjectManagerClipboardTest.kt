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
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Tests of cutting, copying and pasting media with the clipboard of the [ProjectManager]. The manager is a singleton, so
 * every test starts and ends on a fresh empty project and with a thread check that accepts the test thread.
 */
class ProjectManagerClipboardTest {

    private val originalCheck = ProjectManager.threadCheck

    private val originalDispatcher = ProjectManager.fxDispatcher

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

    /** Leaves an empty project behind and restores the manager and the temporary directory. */
    @AfterEach
    fun restore() {
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.fxDispatcher = originalDispatcher
        ProjectManager.threadCheck = { true }
        ProjectManager.abort()
        ProjectManager.reset()
        ProjectManager.threadCheck = originalCheck
    }

    private fun create(name: String, parent: ProjectContainerModel = root): ProjectFolderModel =
        ProjectManager.createFolder(parent, name)

    private fun addMedia(target: ProjectContainerModel, name: String): ProjectMediaModel {
        val file = Files.createTempDirectory(directory, "image").resolve("$name.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return ProjectManager.importAndWait(target, listOf(file)).imported.single()
    }

    private fun content(medium: ProjectMediaModel): ByteArray =
        ProjectManager.resolveContent(medium.historyModels[0]).use { it.readAllBytes() }

    private fun markSaved() {
        ProjectManager.saveAndWait(directory.resolve("saved.hai"))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    private fun media(container: ProjectContainerModel): List<String?> = container.mediaModels.map { it.name }

    /**
     * Use case: copied media are pasted with new ids and their own content and stay in the clipboard.
     */
    @Test
    fun `copied media are pasted as copies`() {
        val source = create("Source")
        val original = addMedia(source, "picture")
        val bytes = content(original)
        val target = create("Target")
        markSaved()

        ProjectManager.copyMedia(listOf(original))
        assertFalse(ProjectManager.hasUnsavedChanges)
        val pasted = ProjectManager.pasteMediaAndWait(target).single()

        assertEquals(listOf("picture"), media(source))
        assertEquals("picture", pasted.name)
        assertNotEquals(original.historyModels[0].id, pasted.historyModels[0].id)
        assertArrayEquals(bytes, content(pasted))
        assertEquals(1, ProjectManager.mediaInClipboard().size)
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertFalse(ProjectManager.moving)
    }

    /**
     * Use case: pasting copies into the folder they come from numbers them without a question.
     */
    @Test
    fun `a copy in the own folder is numbered`() {
        val source = create("Source")
        ProjectManager.copyMedia(listOf(addMedia(source, "picture")))

        assertTrue(ProjectManager.pasteDuplicates(source).isEmpty())
        ProjectManager.pasteMediaAndWait(source)

        assertEquals(listOf("picture", "picture (2)"), media(source))
    }

    /**
     * Use case: a used name at another place needs a decision; "rename" numbers the copy.
     */
    @Test
    fun `a used name needs a decision for copies`() {
        val source = create("Source")
        val target = create("Target")
        addMedia(target, "picture")
        ProjectManager.copyMedia(listOf(addMedia(source, "picture")))

        assertEquals(1, ProjectManager.pasteDuplicates(target).size)
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.pasteMedia(target) }
        ProjectManager.pasteMediaAndWait(target, MediaConflict.RENAME)

        assertEquals(listOf("picture", "picture (2)"), media(target))
    }

    /**
     * Use case: "replace" removes the media of the target and pastes the copy under the name.
     */
    @Test
    fun `copies can replace media`() {
        val source = create("Source")
        val target = create("Target")
        val old = addMedia(target, "picture")
        val original = addMedia(source, "picture")
        ProjectManager.copyMedia(listOf(original))

        val pasted = ProjectManager.pasteMediaAndWait(target, MediaConflict.REPLACE).single()

        assertEquals(listOf("picture"), media(target))
        assertTrue(target.mediaModels.none { it === old })
        assertArrayEquals(content(original), content(pasted))
    }

    /**
     * Use case: cut media are moved with the move of the manager, which empties the clipboard.
     */
    @Test
    fun `cut media move and leave the clipboard`() {
        val source = create("Source")
        val medium = addMedia(source, "picture")
        val target = create("Target")

        ProjectManager.cutMedia(listOf(medium))
        assertTrue(ProjectManager.canPaste(target))
        assertFalse(ProjectManager.canPaste(source))
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.pasteMedia(target) }
        ProjectManager.moveMediaAndWait(ProjectManager.mediaInClipboard(), target)

        assertEquals(listOf("picture"), media(target))
        assertNull(ProjectManager.clipboardProperty.get())
    }

    /**
     * Use case: a deleted medium leaves the clipboard, the others stay; a new project empties it.
     */
    @Test
    fun `removed media leave the clipboard`() {
        val source = create("Source")
        val first = addMedia(source, "first")
        val second = addMedia(source, "second")
        ProjectManager.copyMedia(listOf(first, second))

        ProjectManager.delete(listOf(first))
        assertEquals(listOf("second"), ProjectManager.mediaInClipboard().map { it.name })

        ProjectManager.reset()
        assertNull(ProjectManager.clipboardProperty.get())
    }

    /**
     * Use case: there is one clipboard: media replace a folder in it and a folder replaces media.
     */
    @Test
    fun `folders and media share the clipboard`() {
        val folder = create("Folder")
        val medium = addMedia(folder, "picture")

        ProjectManager.copyFolder(folder)
        ProjectManager.copyMedia(listOf(medium))
        assertTrue(ProjectManager.clipboardProperty.get() is ProjectClipboard.Media)
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.pasteFolder(root) }

        ProjectManager.cutFolder(folder)
        assertTrue(ProjectManager.mediaInClipboard().isEmpty())
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.pasteMedia(root) }
    }

    /**
     * Use case: moving a folder keeps the copied media that lie in it.
     */
    @Test
    fun `a moved folder keeps its media in the clipboard`() {
        val folder = create("Folder")
        val target = create("Target")
        ProjectManager.copyMedia(listOf(addMedia(folder, "picture")))

        ProjectManager.moveFolderAndWait(folder, target)

        assertEquals(listOf("picture"), ProjectManager.mediaInClipboard().map { it.name })
    }

    /**
     * Use case: nothing can be cut or copied that is no part of the project.
     */
    @Test
    fun `only media of the project can be held`() {
        val medium = addMedia(root, "picture")
        ProjectManager.delete(listOf(medium))

        assertThrows(IllegalArgumentException::class.java) { ProjectManager.copyMedia(listOf(medium)) }
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.cutMedia(emptyList()) }
    }

    /**
     * Use case: while a paste runs, no other change can start; aborting it leaves the project unchanged.
     */
    @Test
    fun `a running paste blocks changes and can be aborted`() {
        val source = create("Source")
        val target = create("Target")
        ProjectManager.copyMedia(listOf(addMedia(source, "picture")))
        val results = LinkedBlockingQueue<() -> Unit>()
        ProjectManager.fxDispatcher = { results.put(it) }

        ProjectManager.pasteMedia(target)

        assertTrue(ProjectManager.moving)
        assertThrows(OperationInProgressException::class.java) { ProjectManager.pasteMedia(target) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.createFolder(root, "Other") }
        val result = requireNotNull(results.poll(30, TimeUnit.SECONDS))
        ProjectManager.abort()
        result()
        assertTrue(media(target).isEmpty())
        assertFalse(ProjectManager.moving)
    }
}
