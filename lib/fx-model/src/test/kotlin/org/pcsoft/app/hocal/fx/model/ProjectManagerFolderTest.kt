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

import javafx.beans.InvalidationListener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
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
import javax.imageio.ImageIO

/**
 * Tests of the folder operations of [ProjectManager]. The manager is a singleton, so every test starts and ends on a
 * fresh empty project and with a thread check that accepts the test thread, which is no FX thread. The media come from
 * [ProjectManager.import], so they have real content in the media store.
 */
class ProjectManagerFolderTest {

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

    private fun addMedia(target: ProjectContainerModel, name: String, format: String = "png"): ProjectMediaModel {
        val file = directory.resolve("$name.$format")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), format, file.toFile()))
        return ProjectManager.importAndWait(target, listOf(file)).imported.single()
    }

    private fun content(medium: ProjectMediaModel): ByteArray =
        ProjectManager.resolveContent(medium.historyModels[0]).use { it.readAllBytes() }

    private fun markSaved() {
        ProjectManager.saveAndWait(directory.resolve("saved.hai"))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    private fun names(container: ProjectContainerModel): List<String?> = container.folderModels.map { it.name }

    private fun create(name: String, parent: ProjectContainerModel = root): ProjectFolderModel =
        ProjectManager.createFolder(parent, name)

    /**
     * Use case: a medium gets a new name and the project counts as modified; its own name changes nothing.
     */
    @Test
    fun `a medium can be renamed`() {
        val medium = addMedia(root, "picture")
        markSaved()

        ProjectManager.renameMedia(medium, "picture")
        assertFalse(ProjectManager.hasUnsavedChanges)
        ProjectManager.renameMedia(medium, "Lake")

        assertEquals("Lake", medium.name)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a name another medium beside it has, an unusable name and a deleted medium are refused.
     */
    @Test
    fun `a medium needs a free and usable name`() {
        val first = addMedia(root, "first")
        val second = addMedia(root, "second")

        assertThrows(IllegalArgumentException::class.java) { ProjectManager.renameMedia(first, "SECOND") }
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.renameMedia(first, "a/b") }
        assertEquals("first", first.name)

        ProjectManager.delete(listOf(second))
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.renameMedia(second, "third") }
    }

    /**
     * Use case: a new folder is added to the project root and to a folder, and the project counts as modified.
     */
    @Test
    fun `create adds a folder`() {
        val outer = create("Outer")
        val inner = create("Inner", outer)

        assertEquals(listOf("Outer"), names(root))
        assertSame(outer, root.folderModels.single())
        assertSame(inner, outer.folderModels.single())
        assertSame(root, ProjectManager.parentOf(outer))
        assertSame(outer, ProjectManager.parentOf(inner))
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a name that is empty, invalid or used by a sibling is refused and nothing changes.
     */
    @Test
    fun `create refuses an unusable name`() {
        create("Images")
        markSaved()

        listOf("", " ", "a/b", "images").forEach { name ->
            assertThrows(IllegalArgumentException::class.java) { create(name) }
        }

        assertEquals(listOf("Images"), names(root))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a folder of a discarded project is no target any more.
     */
    @Test
    fun `create refuses a foreign parent`() {
        val old = create("Old")
        ProjectManager.reset()

        assertThrows(IllegalArgumentException::class.java) { create("New", old) }
        assertNull(ProjectManager.parentOf(old))
    }

    /**
     * Use case: a folder is renamed, also to another case of its own name; the own name changes nothing.
     */
    @Test
    fun `rename changes the name`() {
        val folder = create("images")
        markSaved()

        ProjectManager.renameFolder(folder, "images")
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.renameFolder(folder, "Images")

        assertEquals("Images", folder.name)
        assertEquals(listOf("Images"), root.folders.map { it.name })
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a name of a sibling and an invalid name are refused.
     */
    @Test
    fun `rename refuses an unusable name`() {
        create("One")
        val two = create("Two")

        assertThrows(IllegalArgumentException::class.java) { ProjectManager.renameFolder(two, "ONE") }
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.renameFolder(two, "") }

        assertEquals("Two", two.name)
    }

    /**
     * Use case: deleting a folder removes everything below it including the content of the media, and leaves the rest.
     */
    @Test
    fun `delete removes the folder with its content`() {
        val folder = create("Folder")
        val nested = create("Nested", folder)
        val inNested = addMedia(nested, "nested")
        val kept = addMedia(root, "kept")
        markSaved()

        assertTrue(ProjectManager.deleteFolder(folder))

        assertTrue(names(root).isEmpty())
        assertThrows(NoSuchElementException::class.java) { content(inNested) }
        assertNotNull(content(kept))
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertFalse(ProjectManager.deleteFolder(folder))
    }

    /**
     * Use case: a deleted folder, and a folder above the one in the clipboard, take it out of the clipboard; so does a
     * new project.
     */
    @Test
    fun `clipboard is emptied when its folder leaves the project`() {
        val outer = create("Outer")
        val inner = create("Inner", outer)
        ProjectManager.copyFolder(inner)

        ProjectManager.renameFolder(outer, "Renamed")
        assertNotNull(ProjectManager.clipboardProperty.get())

        ProjectManager.deleteFolder(outer)
        assertNull(ProjectManager.clipboardProperty.get())
        assertFalse(ProjectManager.canPaste(root))

        ProjectManager.cutFolder(create("Other"))
        ProjectManager.reset()
        assertNull(ProjectManager.clipboardProperty.get())
    }

    /**
     * Use case: a cut folder is not pasted: the target is offered, the user interface moves the folder there.
     */
    @Test
    fun `a cut folder is offered for moving and not pasted`() {
        val source = create("Source")
        val target = create("Target")
        markSaved()

        ProjectManager.cutFolder(source)

        assertFalse(ProjectManager.hasUnsavedChanges)
        assertTrue(ProjectManager.canPaste(target))
        assertSame(source, ProjectManager.cutFolderInClipboard())
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.pasteFolder(target) }
        assertEquals(listOf("Source", "Target"), names(root))
    }

    /**
     * Use case: a cut folder cannot go into itself, below itself or where it lies already.
     */
    @Test
    fun `cut folder cannot be pasted into itself or where it lies`() {
        val folder = create("Folder")
        val nested = create("Nested", folder)
        ProjectManager.cutFolder(folder)

        assertFalse(ProjectManager.canPaste(folder))
        assertFalse(ProjectManager.canPaste(nested))
        assertFalse(ProjectManager.canPaste(root))
    }

    /**
     * Use case: a copy in the clipboard is no folder that waits to be moved.
     */
    @Test
    fun `a copied folder does not wait to be moved`() {
        assertNull(ProjectManager.cutFolderInClipboard())
        ProjectManager.copyFolder(create("Folder"))
        assertNull(ProjectManager.cutFolderInClipboard())
    }

    /**
     * Use case: a copied folder is pasted several times, each copy with new ids and its own content; deleting the
     * original leaves the content of the copies.
     */
    @Test
    fun `copy and paste duplicates a folder with its content`() {
        val source = create("Source")
        val nested = create("Nested", source)
        val original = addMedia(nested, "picture")
        ProjectManager.copyFolder(source)

        val first = ProjectManager.pasteFolder(root)
        val second = ProjectManager.pasteFolder(root)

        assertEquals(listOf("Source", "Source (2)", "Source (3)"), names(root))
        assertNotEquals(source.id, first.id)
        assertNotEquals(first.id, second.id)
        val copy = first.folderModels.single().mediaModels.single()
        assertNotEquals(original.id, copy.id)
        val bytes = content(original)

        ProjectManager.deleteFolder(source)

        assertArrayEquals(bytes, content(copy))
        assertNull(ProjectManager.clipboardProperty.get())
    }

    /**
     * Use case: a folder is copied into itself as it was at the time of pasting.
     */
    @Test
    fun `copy can be pasted into itself`() {
        val source = create("Source")
        ProjectManager.copyFolder(source)

        val copy = ProjectManager.pasteFolder(source)

        assertEquals(listOf("Source"), names(source))
        assertTrue(copy.folderModels.isEmpty())
    }

    /**
     * Use case: with an empty clipboard nothing can be pasted.
     */
    @Test
    fun `nothing is pasted from an empty clipboard`() {
        assertFalse(ProjectManager.canPaste(root))
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.pasteFolder(root) }
    }

    /**
     * Use case: the statistics count everything below a folder, by category, the current versions and all versions.
     */
    @Test
    fun `statistics count everything below a folder`() {
        val folder = create("Folder")
        val nested = create("Nested", folder)
        val png = addMedia(folder, "one")
        val jpg = addMedia(nested, "two", "jpg")
        addMedia(root, "outside")

        val statistics = ProjectManager.folderStatistics(folder)

        val pngSize = content(png).size.toLong()
        val jpgSize = content(jpg).size.toLong()
        assertEquals(1, statistics.folderCount)
        assertEquals(2, statistics.mediaCount)
        assertEquals(2, statistics.versionCount)
        assertEquals(listOf(TypeStatistics(MediaCategory.IMAGE, 2, pngSize + jpgSize)), statistics.currentTypes)
        assertEquals(statistics.currentTypes, statistics.versionTypes)
        assertEquals(pngSize + jpgSize, statistics.currentSize)
        assertEquals(pngSize + jpgSize, statistics.totalSize)
        assertEquals(3, ProjectManager.folderStatistics(root).mediaCount)
        assertEquals(2, ProjectManager.folderStatistics(root).folderCount)
    }

    /**
     * Use case: while an import runs no folder is created, renamed, pasted or deleted; cut, copy and the statistics
     * still work.
     */
    @Test
    fun `changing operations are refused while an import runs`() {
        val folder = create("Folder")
        ProjectManager.copyFolder(folder)
        val applied = mutableListOf<() -> Unit>()
        ProjectManager.fxDispatcher = { synchronized(applied) { applied.add(it) } }
        ProjectManager.import(root, emptyList())

        assertThrows(OperationInProgressException::class.java) { create("Other") }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.renameFolder(folder, "Other") }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.pasteFolder(root) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.deleteFolder(folder) }
        ProjectManager.cutFolder(folder)
        ProjectManager.copyFolder(folder)
        assertEquals(0, ProjectManager.folderStatistics(folder).mediaCount)
        assertEquals(listOf("Folder"), names(root))
    }

    /**
     * Use case: the clipboard reports its changes, so a user interface can follow it.
     */
    @Test
    fun `clipboard is observable`() {
        val folder = create("Folder")
        var reports = 0
        val listener = InvalidationListener {
            reports++
            ProjectManager.clipboardProperty.get()
        }
        ProjectManager.clipboardProperty.addListener(listener)
        try {
            ProjectManager.copyFolder(folder)
            ProjectManager.deleteFolder(folder)
        } finally {
            ProjectManager.clipboardProperty.removeListener(listener)
        }

        assertEquals(2, reports)
    }

    /**
     * Use case: the manager belongs to the FX thread; a call from another thread is refused and changes nothing.
     */
    @Test
    fun `folder operations are refused outside of the FX thread`() {
        val folder = create("Folder")
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { create("Other") }
        assertThrows(IllegalStateException::class.java) { ProjectManager.renameFolder(folder, "Other") }
        assertThrows(IllegalStateException::class.java) { ProjectManager.deleteFolder(folder) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.copyFolder(folder) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.canPaste(root) }

        ProjectManager.threadCheck = { true }
        assertEquals(listOf("Folder"), names(root))
    }
}
