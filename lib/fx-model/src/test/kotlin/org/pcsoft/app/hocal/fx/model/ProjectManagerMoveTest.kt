/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Tests of moving folders and media with the [ProjectManager]. The manager is a singleton, so every test starts and ends
 * on a fresh empty project and with a thread check that accepts the test thread, which is no FX thread.
 */
class ProjectManagerMoveTest {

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

    private fun folders(container: ProjectContainerModel): List<String?> = container.folderModels.map { it.name }

    private fun media(container: ProjectContainerModel): List<String?> = container.mediaModels.map { it.name }

    /**
     * Use case: a folder moves into another one with its sub folders, media and content; the project counts as modified.
     */
    @Test
    fun `move takes a folder with its content to another one`() {
        val source = create("Source")
        create("Nested", source)
        val bytes = content(addMedia(source, "picture"))
        val target = create("Target")
        markSaved()

        val moved = ProjectManager.moveFolderAndWait(source, target)

        assertEquals(listOf("Target"), folders(root))
        assertSame(moved, target.folderModels.single())
        assertEquals(listOf("Nested"), folders(moved))
        assertArrayEquals(bytes, content(moved.mediaModels.single()))
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertFalse(ProjectManager.moving)
    }

    /**
     * Use case: a folder can move to the project root, but not into itself, below itself or where it lies already.
     */
    @Test
    fun `only another place can be the target`() {
        val outer = create("Outer")
        val inner = create("Inner", outer)

        assertTrue(ProjectManager.canMove(inner, root))
        assertFalse(ProjectManager.canMove(outer, root))
        assertFalse(ProjectManager.canMove(outer, outer))
        assertFalse(ProjectManager.canMove(outer, inner))
        assertFalse(ProjectManager.canMove(inner, outer))
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.moveFolder(outer, inner) }
        assertEquals(listOf("Outer"), folders(root))
    }

    /**
     * Use case: a folder of the same name, in any case, needs a decision; without it nothing happens.
     */
    @Test
    fun `a used name needs a decision`() {
        val target = create("Target")
        val same = create("Same", target)
        val source = create("same")

        assertSame(same, ProjectManager.namesakeOf(source, target))
        assertNull(ProjectManager.namesakeOf(source, root))
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.moveFolder(source, target) }
        assertEquals(listOf("Target", "same"), folders(root))
    }

    /**
     * Use case: the moved folder gets a new name; a name the target uses already is refused.
     */
    @Test
    fun `renaming moves under another name`() {
        val target = create("Target")
        create("Same", target)
        val source = create("Same")

        assertThrows(IllegalArgumentException::class.java) {
            ProjectManager.moveFolder(source, target, FolderConflict.Rename("SAME"))
        }
        val moved = ProjectManager.moveFolderAndWait(source, target, FolderConflict.Rename("Other"))

        assertEquals("Other", moved.name)
        assertEquals(listOf("Same", "Other"), folders(target))
        assertEquals(listOf("Target"), folders(root))
    }

    /**
     * Use case: replacing removes the folder of the target with everything in it, its content included.
     */
    @Test
    fun `replacing removes the folder of the target`() {
        val target = create("Target")
        val old = create("Same", target)
        create("Gone", old)
        val oldMedium = addMedia(old, "old")
        val oldEntry = oldMedium.historyModels[0]
        val source = create("Same")
        addMedia(source, "new")

        assertEquals(ReplacedContent(1, 1), ProjectManager.replacedContent(source, target))
        val moved = ProjectManager.moveFolderAndWait(source, target, FolderConflict.Replace)

        assertSame(moved, target.folderModels.single())
        assertEquals(listOf("new"), media(moved))
        assertEquals(emptyList<String>(), folders(moved))
        assertThrows(Exception::class.java) { ProjectManager.resolveContent(oldEntry).use { it.readAllBytes() } }
    }

    /**
     * Use case: a folder can replace the folder that holds it: the moved content stays, the rest goes.
     */
    @Test
    fun `replacing the holding folder keeps the moved one`() {
        val outer = create("Same")
        addMedia(outer, "outer")
        val inner = create("Same", outer)
        val bytes = content(addMedia(inner, "inner"))

        assertEquals(ReplacedContent(0, 1), ProjectManager.replacedContent(inner, root))
        val moved = ProjectManager.moveFolderAndWait(inner, root, FolderConflict.Replace)

        assertSame(moved, root.folderModels.single())
        assertEquals(listOf("inner"), media(moved))
        assertArrayEquals(bytes, content(moved.mediaModels.single()))
    }

    /**
     * Use case: merging puts everything into the folder of the target; sub folders of the same name are merged as well,
     * and media of the same name are numbered.
     */
    @Test
    fun `merging joins two folders`() {
        val target = create("Target")
        val kept = create("Same", target)
        addMedia(kept, "picture")
        val keptSub = create("Sub", kept)
        addMedia(keptSub, "deep")
        val source = create("same")
        addMedia(source, "Picture")
        addMedia(source, "extra")
        val sourceSub = create("sub", source)
        addMedia(sourceSub, "deep")
        create("Own", source)

        assertEquals(listOf("picture", "deep"), ProjectManager.mergeDuplicates(source, kept).map { it.name })
        val merged = ProjectManager.moveFolderAndWait(source, target, FolderConflict.Merge())

        assertSame(kept, merged)
        assertEquals(listOf("Target"), folders(root))
        assertEquals(listOf("Same"), folders(target))
        assertEquals(listOf("Sub", "Own"), folders(kept))
        assertEquals(listOf("picture", "Picture (2)", "extra"), media(kept))
        assertEquals(listOf("deep", "deep (2)"), media(keptSub))
    }

    /**
     * Use case: merging can replace the media of the same name instead of numbering the moved ones.
     */
    @Test
    fun `merging can replace media`() {
        val target = create("Target")
        val kept = create("Same", target)
        val oldEntry = addMedia(kept, "picture").historyModels[0]
        val source = create("Same")
        val bytes = content(addMedia(source, "picture"))

        ProjectManager.moveFolderAndWait(source, target, FolderConflict.Merge(MediaConflict.REPLACE))

        assertEquals(listOf("picture"), media(kept))
        assertArrayEquals(bytes, content(kept.mediaModels.single()))
        assertThrows(Exception::class.java) { ProjectManager.resolveContent(oldEntry).use { it.readAllBytes() } }
    }

    /**
     * Use case: a folder merges into the folder that holds it, so its content moves one level up.
     */
    @Test
    fun `merging into the holding folder moves the content up`() {
        val outer = create("Same")
        val inner = create("Same", outer)
        addMedia(inner, "picture")

        val merged = ProjectManager.moveFolderAndWait(inner, root, FolderConflict.Merge())

        assertSame(outer, merged)
        assertEquals(emptyList<String>(), folders(outer))
        assertEquals(listOf("picture"), media(outer))
    }

    /**
     * Use case: a moved cut folder leaves the clipboard; a folder held there that moves along inside another one stays.
     */
    @Test
    fun `the moved folder leaves the clipboard`() {
        val target = create("Target")
        val source = create("Source")
        val nested = create("Nested", source)

        ProjectManager.copyFolder(nested)
        ProjectManager.moveFolderAndWait(source, target)
        assertTrue(ProjectManager.folderClipboardProperty.get() != null)

        val moved = target.folderModels.single()
        ProjectManager.cutFolder(moved)
        ProjectManager.moveFolderAndWait(moved, root)
        assertNull(ProjectManager.folderClipboardProperty.get())
    }

    /**
     * Use case: media move into another folder with their content and keep their names.
     */
    @Test
    fun `media move to another folder`() {
        val source = create("Source")
        val one = addMedia(source, "one")
        val two = addMedia(source, "two")
        addMedia(source, "stays")
        val target = create("Target")
        val bytes = content(one)
        markSaved()

        val moved = ProjectManager.moveMediaAndWait(listOf(one, two), target)

        assertEquals(listOf("one", "two"), moved.map { it.name })
        assertEquals(listOf("one", "two"), media(target))
        assertEquals(listOf("stays"), media(source))
        assertArrayEquals(bytes, content(moved.first()))
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: media cannot be moved where they lie already, and no media cannot be moved at all.
     */
    @Test
    fun `media need another place`() {
        val source = create("Source")
        val medium = addMedia(source, "one")

        assertTrue(ProjectManager.canMoveMedia(listOf(medium), root))
        assertFalse(ProjectManager.canMoveMedia(listOf(medium), source))
        assertFalse(ProjectManager.canMoveMedia(emptyList(), root))
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.moveMedia(listOf(medium), source) }
    }

    /**
     * Use case: media of a used name need one decision for all of them: numbering them.
     */
    @Test
    fun `media of a used name are numbered`() {
        val source = create("Source")
        val one = addMedia(source, "one")
        val two = addMedia(source, "two")
        val target = create("Target")
        addMedia(target, "ONE")

        assertEquals(listOf("ONE"), ProjectManager.mediaDuplicates(listOf(one, two), target).map { it.name })
        assertThrows(IllegalArgumentException::class.java) { ProjectManager.moveMedia(listOf(one, two), target) }
        ProjectManager.moveMediaAndWait(listOf(one, two), target, MediaConflict.RENAME)

        assertEquals(listOf("ONE", "one (2)", "two"), media(target))
    }

    /**
     * Use case: media of a used name replace the media of the target, whose content is removed.
     */
    @Test
    fun `media of a used name replace the old ones`() {
        val source = create("Source")
        val one = addMedia(source, "one")
        val target = create("Target")
        val oldEntry = addMedia(target, "one").historyModels[0]
        val bytes = content(one)

        ProjectManager.moveMediaAndWait(listOf(one), target, MediaConflict.REPLACE)

        assertEquals(listOf("one"), media(target))
        assertArrayEquals(bytes, content(target.mediaModels.single()))
        assertThrows(Exception::class.java) { ProjectManager.resolveContent(oldEntry).use { it.readAllBytes() } }
    }

    // Holds back the results of background operations until the test applies them.
    private fun holdResults(): LinkedBlockingQueue<() -> Unit> {
        val results = LinkedBlockingQueue<() -> Unit>()
        ProjectManager.fxDispatcher = { results.put(it) }
        return results
    }

    private fun applyNext(results: LinkedBlockingQueue<() -> Unit>) =
        checkNotNull(results.poll(30, TimeUnit.SECONDS)) { "No result arrived" }.invoke()

    /**
     * Use case: a move returns at once, the project is unchanged until its result is applied, and while it runs every
     * other operation is refused.
     */
    @Test
    fun `a running move blocks the other operations`() {
        val source = create("Source")
        val medium = addMedia(source, "one")
        val target = create("Target")
        val other = create("Other")
        val results = holdResults()
        var result: Result<ProjectFolderModel>? = null

        ProjectManager.moveFolder(source, target) { result = it }

        assertTrue(ProjectManager.moving)
        assertTrue(ProjectManager.isBusy)
        assertEquals(listOf("Source", "Target", "Other"), folders(root))
        assertThrows(OperationInProgressException::class.java) { ProjectManager.moveFolder(other, target) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.moveMedia(listOf(medium), target) }
        assertThrows(OperationInProgressException::class.java) { create("New") }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.import(root, emptyList()) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.save(directory.resolve("x.hai")) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.export(emptyList()) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.reset() }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.delete(listOf(medium)) }

        applyNext(results)
        applyNext(results)

        assertFalse(ProjectManager.moving)
        assertEquals("Source", result!!.getOrThrow().name)
    }

    /**
     * Use case: while an export runs a folder may be moved, but nothing may be replaced.
     */
    @Test
    fun `a running export allows a move that removes nothing`() {
        val target = create("Target")
        create("Same", target)
        val kept = addMedia(target, "one")
        val same = create("Same")
        val source = create("Source")
        val medium = addMedia(source, "one")
        val results = holdResults()
        ProjectManager.export(emptyList())

        assertThrows(OperationInProgressException::class.java) {
            ProjectManager.moveFolder(same, target, FolderConflict.Replace)
        }
        assertThrows(OperationInProgressException::class.java) {
            ProjectManager.moveMedia(listOf(medium), target, MediaConflict.REPLACE)
        }
        ProjectManager.moveFolder(source, target)
        assertTrue(ProjectManager.moving)

        assertEquals(listOf(kept), target.mediaModels)
    }

    /**
     * Use case: aborting drops a move that has not been applied yet.
     */
    @Test
    fun `an aborted move changes nothing`() {
        val source = create("Source")
        val target = create("Target")
        val results = holdResults()
        ProjectManager.moveFolder(source, target)

        ProjectManager.abort()
        results.poll(5, TimeUnit.SECONDS)?.invoke()

        assertFalse(ProjectManager.moving)
        assertEquals(listOf("Source", "Target"), folders(root))
    }

    /**
     * Use case: the manager belongs to the FX thread; a call from another thread is refused.
     */
    @Test
    fun `moves are refused outside of the FX thread`() {
        val source = create("Source")
        val target = create("Target")
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.canMove(source, target) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.moveFolder(source, target) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.moveMedia(emptyList(), target) }
    }
}
