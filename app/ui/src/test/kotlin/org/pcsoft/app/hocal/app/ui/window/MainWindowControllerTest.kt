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

package org.pcsoft.app.hocal.app.ui.window

import javafx.scene.image.WritableImage
import javafx.scene.input.Clipboard
import javafx.scene.input.ClipboardContent
import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.fx.model.FolderConflict
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.MediaConflict
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Callable
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Tests of [MainWindowController]: what the main window does, without the window. What the controller asks is answered
 * by [RecordedPrompts], and every background action is waited for through what it reports.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowControllerTest {

    @TempDir
    private lateinit var directory: Path

    private val controller by lazy { MainWindowController() }
    private val prompts = RecordedPrompts()

    /**
     * Starts with an empty project.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
    }

    /** Gives the controller files in the directory of the test and empties the clipboard of the system. */
    @BeforeEach
    fun useTemporaryFiles() {
        onFx {
            controller.useFiles(
                directory.resolve("status.yaml"),
                directory.resolve("settings.yaml"),
                directory.resolve("templates"),
                directory,
            )
            controller.applySettings(Settings())
            Clipboard.getSystemClipboard().clear()
        }
    }

    /** Removes what the controller left behind and leaves an empty project. */
    @AfterEach
    fun cleanUp() {
        onFx {
            controller.close(MainWindowStatus.DEFAULT)
            Clipboard.getSystemClipboard().clear()
            ProjectManager.reset()
        }
    }

    /**
     * Use case: the files of the application are read when the window starts, the folder of the templates of the user is
     * created, and the state of the window is written when it closes.
     */
    @Test
    fun filesOfTheApplicationAreReadAndWritten() {
        val templates = onFx { controller.loadTemplates() }

        assertTrue(templates.isNotEmpty())
        assertEquals(templates, onFx { controller.readTemplates() })
        assertTrue(Files.isDirectory(directory.resolve("templates")))
        assertEquals(Settings(), onFx { controller.loadSettings() })
        assertFalse(Files.exists(directory.resolve("status.yaml")))

        onFx { controller.close(MainWindowStatus.DEFAULT) }

        assertTrue(Files.exists(directory.resolve("status.yaml")))
    }

    /**
     * Use case: a new project starts with the folders of the chosen template, named in the language of the user
     * interface.
     */
    @Test
    fun newProjectHasTheFoldersOfTheTemplate() {
        val template = onFx { controller.loadTemplates().first { it.folders.isNotEmpty() } }

        onFx { controller.newProject(template, "en") }

        assertEquals(listOf("Images", "Videos"), folderNames(root()))
    }

    /**
     * Use case: the project is saved into a chosen file, saved there again and loaded from it; the file is remembered
     * among the recent ones.
     */
    @Test
    fun aSavedAndLoadedFileIsRemembered() {
        val file = directory.resolve("project.hai")
        val results = LinkedBlockingQueue<Result<Unit>>()

        onFx { controller.saveAs(file, null) { results.add(it) } }
        await(results).getOrThrow()

        assertTrue(Files.exists(file))
        assertTrue(recent().contains(normalized(file)))

        newFolder("Kept")
        onFx { controller.save { results.add(it) } }
        await(results).getOrThrow()
        onFx { ProjectManager.reset() }

        assertFalse(onFx { controller.requiresPassword(file) })
        onFx { controller.load(file, null) { results.add(it) } }
        await(results).getOrThrow()

        assertEquals(listOf("Kept"), folderNames(root()))
    }

    /**
     * Use case: a recent file that does not exist any more cannot be opened and is not offered again.
     */
    @Test
    fun aMissingRecentFileIsForgotten() {
        val file = directory.resolve("gone.hai")
        val results = LinkedBlockingQueue<Result<Unit>>()
        onFx { controller.saveAs(file, null) { results.add(it) } }
        await(results).getOrThrow()
        Files.delete(file)

        val error = onFx { runCatching { controller.requiresPassword(file) }.exceptionOrNull() }

        assertTrue(error is IOException)
        assertFalse(recent().contains(normalized(file)))
    }

    /**
     * Use case: files dropped from outside are imported, and what is no supported image is named as not taken.
     */
    @Test
    fun droppedImagesAreImportedAndOtherFilesRejected() {
        val notes = Files.writeString(directory.resolve("notes.txt"), "text")

        onFx { controller.importDropped(root(), listOf(picture("Sun"), notes), prompts) }
        val failed = await(prompts.imports)

        assertEquals(listOf("notes.txt"), failed.map { it.file.fileName.toString() })
        assertEquals(listOf("Sun"), mediaNames(root()))
    }

    /**
     * Use case: media are moved where their name is taken; the user is asked, cancelling moves nothing and "keep both"
     * moves them.
     */
    @Test
    fun movingToATakenNameAsksFirst() {
        val target = newFolder("Target")
        val moved = imported(root(), "Sun")
        imported(target, "Sun")

        onFx { controller.moveMedia(moved, target, prompts) }

        assertEquals(1, prompts.asked.size)
        assertEquals(listOf("Sun"), mediaNames(root()))

        prompts.mediaAnswer = MediaConflict.RENAME
        onFx { controller.moveMedia(moved, target, prompts) }
        await(prompts.moves).getOrThrow()

        assertEquals(emptyList<String>(), mediaNames(root()))
        assertEquals(2, mediaNames(target).size)
    }

    /**
     * Use case: a folder is moved where its name is taken; it arrives under the new name the user gives it.
     */
    @Test
    fun aMovedFolderWithATakenNameIsRenamed() {
        newFolder("Old")
        val box = newFolder("Box")
        val inner = newFolder("Old", box)
        prompts.folderAnswer = FolderConflict.Rename("Newer")
        var arrived: ProjectFolderModel? = null

        onFx { controller.moveFolder(inner, root(), prompts) { arrived = it } }
        await(prompts.moves).getOrThrow()

        assertEquals("Newer", onFx { arrived?.name })
        assertEquals(setOf("Old", "Box", "Newer"), folderNames(root()).toSet())
    }

    /**
     * Use case: cut media are moved when they are pasted, copied ones are copied; a copy also offers files on the
     * clipboard of the system.
     */
    @Test
    fun pastedMediaAreMovedOrCopied() {
        val target = newFolder("Target")
        val sun = imported(root(), "Sun")

        onFx { controller.cutMedia(sun) }
        onFx { controller.paste(target, "Pasted picture", prompts) }
        await(prompts.moves).getOrThrow()

        assertEquals(emptyList<String>(), mediaNames(root()))
        assertEquals(listOf("Sun"), mediaNames(target))

        val held = onFx { target.mediaModels.toList() }
        onFx { controller.copyMedia(held, prompts) }
        assertEquals(1, onFx { Clipboard.getSystemClipboard().files.size })
        onFx { controller.paste(root(), "Pasted picture", prompts) }
        await(prompts.pastes).getOrThrow()

        assertEquals(listOf("Sun"), mediaNames(root()))
        assertEquals(listOf("Sun"), mediaNames(target))
    }

    /**
     * Use case: "Paste" of the folder tree copies a copied folder beside the original and hands the copy back.
     */
    @Test
    fun aCopiedFolderIsPastedAsACopy() {
        val folder = newFolder("Album")
        var pasted: ProjectFolderModel? = null

        onFx {
            controller.copyFolder(folder, prompts)
            controller.pasteIntoFolder(root(), "Pasted picture", prompts) { pasted = it }
        }

        assertEquals(2, folderNames(root()).size)
        assertTrue(onFx { pasted != null && pasted !== folder })
    }

    /**
     * Use case: a picture another application copied is pasted as a new medium; a taken name is numbered.
     */
    @Test
    fun aPictureFromOutsideIsImportedUnderAFreeName() {
        onFx { Clipboard.getSystemClipboard().setContent(ClipboardContent().apply { putImage(WritableImage(3, 2)) }) }
        assertTrue(onFx { controller.hasExternalContent() })

        onFx { controller.paste(root(), "Pasted picture", prompts) }
        await(prompts.imports)
        onFx { controller.paste(root(), "Pasted picture", prompts) }
        await(prompts.imports)

        assertEquals(listOf("Pasted picture", "Pasted picture (2)"), mediaNames(root()))
    }

    /**
     * Use case: deleting media removes them; deleting a folder hands back the container it lay in.
     */
    @Test
    fun deletedMediaAndFoldersAreGone() {
        val box = newFolder("Box")
        val inner = newFolder("Inner", box)
        val sun = imported(root(), "Sun")

        assertEquals(1, onFx { controller.delete(sun) })
        assertEquals("Box", onFx { (controller.deleteFolder(inner) as ProjectFolderModel).name })

        assertEquals(emptyList<String>(), mediaNames(root()))
        assertEquals(emptyList<String>(), folderNames(box))
    }

    /**
     * Use case: a medium is renamed and exported into the file the user chose.
     */
    @Test
    fun aRenamedMediumIsExported() {
        val sun = imported(root(), "Sun").single()
        val target = directory.resolve("export.png")
        val failures = LinkedBlockingQueue<Int>()

        onFx { controller.renameMedia(sun, "Moon") }
        onFx { controller.export(controller.exportIntoFile(sun, target)) { failures.add(it.size) } }

        assertEquals(0, await(failures))
        assertEquals(listOf("Moon"), mediaNames(root()))
        assertTrue(Files.size(target) > 0)
    }

    /**
     * Use case: media dragged out of the window get their content when the drag leaves it; a drag that ends inside
     * leaves no file behind.
     */
    @Test
    fun draggedFilesAreFilledOnlyOutsideOfTheWindow() {
        val sun = imported(root(), "Sun")

        val outside = onFx { controller.dragOut(null, sun) }.single()
        assertEquals(0L, Files.size(outside))
        onFx {
            controller.dragLeft()
            controller.dragDone()
        }
        assertTrue(Files.size(outside) > 0)

        val inside = onFx { controller.dragOut(null, sun) }.single()
        onFx {
            controller.droppedInside()
            controller.dragLeft()
            controller.dragDone()
        }
        assertFalse(Files.exists(inside))
    }

    // The project and its models belong to the FX thread.
    private fun <T> onFx(action: () -> T): T {
        val result = WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        return result
    }

    private fun <T : Any> await(queue: LinkedBlockingQueue<T>): T {
        val value = checkNotNull(queue.poll(30, TimeUnit.SECONDS)) { "Nothing was reported in time" }
        WaitForAsyncUtils.waitForFxEvents()
        return value
    }

    private fun root(): ProjectContainerModel = ProjectManager.projectProperty

    private fun newFolder(name: String, parent: ProjectContainerModel = root()): ProjectFolderModel =
        onFx { controller.createFolder(parent, name) }

    private fun picture(name: String): Path {
        val folder = Files.createDirectories(directory.resolve("source"))
        val file = folder.resolve("$name.png")
        ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB), "png", file.toFile())
        return file
    }

    // Imports a picture of the name and returns the media of the target.
    private fun imported(target: ProjectContainerModel, name: String): List<ProjectMediaModel> {
        val file = picture(name)
        onFx { controller.importFiles(target, listOf(file), prompts) }
        assertEquals(emptyList<ImportFailure>(), await(prompts.imports))
        return onFx { target.mediaModels.toList() }
    }

    private fun mediaNames(container: ProjectContainerModel): List<String> =
        onFx { container.mediaModels.map { it.name.orEmpty() } }

    private fun folderNames(container: ProjectContainerModel): List<String> =
        onFx { container.folderModels.map { it.name.orEmpty() } }

    private fun recent(): List<Path> = onFx { AppSettings.openRecent.toList() }

    private fun normalized(file: Path): Path = file.toAbsolutePath().normalize()

    /** Records what the controller asks and reports, and answers with what the test set. */
    private class RecordedPrompts : MainWindowPrompts {
        var folderAnswer: FolderConflict? = null
        var mediaAnswer: MediaConflict? = null
        val asked = ArrayList<String>()
        val imports = LinkedBlockingQueue<List<ImportFailure>>()
        val moves = LinkedBlockingQueue<Result<*>>()
        val pastes = LinkedBlockingQueue<Result<*>>()

        override fun folderConflict(
            folder: ProjectFolderModel,
            target: ProjectContainerModel,
            namesake: ProjectFolderModel,
        ): FolderConflict? {
            asked.add(folder.name.orEmpty())
            return folderAnswer
        }

        override fun mediaConflict(duplicates: List<ProjectMediaModel>, target: ProjectContainerModel): MediaConflict? {
            asked.addAll(duplicates.map { it.name.orEmpty() })
            return mediaAnswer
        }

        override fun importEnded(failed: List<ImportFailure>) {
            imports.add(failed)
        }

        override fun moveEnded(result: Result<*>) {
            moves.add(result)
        }

        override fun pasteEnded(result: Result<*>) {
            pastes.add(result)
        }

        override fun copyOutFailed(error: IOException) {
            throw AssertionError("The files of a copy could not be written", error)
        }
    }
}
