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
import org.junit.jupiter.api.Assertions.assertTrue
import javafx.event.Event
import javafx.scene.control.ButtonType
import javafx.scene.control.ContextMenu
import javafx.scene.control.DialogPane
import javafx.scene.control.MenuItem
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.FlowPane
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.fx.model.ExportItem
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.video.VideoTools
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Integration test of cut, copy and paste in the main window: the buttons of the ribbon, the menus of the tiles and of
 * the folders, the shortcuts, the questions of a name conflict, when each entry is disabled, and the clipboard of the
 * system in both directions.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowClipboardIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first window is built. */
        @JvmStatic
        @BeforeAll
        fun useEnglish() {
            previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
        }

        /** Restores the default locale of the machine. */
        @JvmStatic
        @AfterAll
        fun restoreLocale() {
            Locale.setDefault(previousLocale)
        }
    }

    private lateinit var window: MainWindow
    private lateinit var directory: Path

    /**
     * Shows the main window with a saved project of the folders "Images", holding the media "one" and "two", and "Videos".
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset(listOf(FolderStructure("Images"), FolderStructure("Videos")))
        directory = Files.createTempDirectory("hocal-clipboard-it")
        ProjectManagerSupport.import(folder("Images"), listOf(picture("one"), picture("two")))
        ProjectManagerSupport.save(directory.resolve("project.hai"))
        Clipboard.getSystemClipboard().clear()
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
            Files.createDirectory(directory.resolve("copies")),
        )
        window.show()
    }

    /** Waits for the operations and leaves an empty project behind, which empties the clipboard as well. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx {
            ProjectManager.videoTools = null
            ProjectManager.reset()
            Clipboard.getSystemClipboard().clear()
        }
    }

    private fun picture(name: String): Path {
        val file = Files.createTempDirectory(directory, "picture").resolve("$name.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun folder(name: String): ProjectFolderModel =
        ProjectManager.projectProperty.folderModels.first { it.name == name }

    private fun media(container: ProjectContainerModel): List<String?> = container.mediaModels.map { it.name }

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun item(name: String): TreeItem<ProjectTreeNode> =
        tree().root.children.first { it.value.label.get() == name }

    // Shows the folder in the gallery.
    private fun open(name: String) {
        fx { tree().selectionModel.select(item(name)) }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun press(id: String) {
        val button = RibbonSupport.button(window.scene, id)
        fx { button.fire() }
    }

    // Which of Cut, Copy and Paste of the ribbon are disabled.
    private fun disabled(): List<Boolean> =
        listOf("btnCut", "btnCopy", "btnPaste").map { RibbonSupport.button(window.scene, it).isDisable }

    private fun key(code: KeyCode) = fx {
        Event.fireEvent(window.scene.root, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, false))
    }

    private fun settle() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun contextMenu(id: String, target: () -> javafx.scene.Node): ContextMenu {
        fx {
            window.scene.root.applyCss()
            window.scene.root.layout()
            Event.fireEvent(
                target(),
                ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
            )
        }
        return Window.getWindows().filterIsInstance<ContextMenu>().first { it.id == id && it.isShowing }
    }

    private fun tileMenu(): ContextMenu =
        contextMenu("mnuTile") { (window.scene.lookup("#flwMedia") as FlowPane).children[0] }

    private fun folderMenu(name: String): ContextMenu = contextMenu("mnuFolder") {
        tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.treeItem === item(name) }
    }

    private fun ContextMenu.entry(id: String): MenuItem = items.first { it.id == id }

    private fun choose(menu: ContextMenu, id: String) = fx {
        menu.entry(id).fire()
        menu.hide()
    }

    private fun answer(pane: DialogPane, text: String) {
        AlertSupport.press(pane, pane.buttonTypes.first { it.text == text })
    }

    // Selects every medium of "Images" and copies it.
    private fun copyImages() {
        open("Images")
        press("btnSelectAll")
        press("btnCopy")
    }

    /**
     * Use case: "Cut" and "Copy" follow the selection, "Paste" follows the clipboard.
     */
    @Test
    fun buttonsFollowSelectionAndClipboard() {
        open("Images")
        assertEquals(listOf(true, true, true), disabled())

        press("btnSelectAll")
        assertEquals(listOf(false, false, true), disabled())

        press("btnCopy")
        assertEquals(listOf(false, false, false), disabled())

        press("btnSelectNone")
        assertEquals(listOf(true, true, false), disabled())
    }

    /**
     * Use case: cut media cannot be pasted where they are; pasted elsewhere they move, and nothing is left to paste.
     */
    @Test
    fun cutMediaMoveWhenPasted() {
        open("Images")
        press("btnSelectAll")
        press("btnCut")
        assertEquals(true, disabled()[2])

        open("Videos")
        assertEquals(false, disabled()[2])
        press("btnPaste")
        settle()

        assertEquals(listOf("one", "two"), media(folder("Videos")))
        assertEquals(emptyList<String>(), media(folder("Images")))
        assertEquals(true, disabled()[2])
        assertNull(ProjectManager.clipboardProperty.get())
    }

    /**
     * Use case: copied media are pasted as often as wanted; in their own folder they are numbered without a question.
     */
    @Test
    fun copiedMediaStayInTheClipboard() {
        copyImages()

        press("btnPaste")
        settle()
        assertEquals(listOf("one", "two", "one (2)", "two (2)"), media(folder("Images")))

        open("Videos")
        press("btnPaste")
        settle()
        assertEquals(listOf("one", "two"), media(folder("Videos")))
        assertEquals(false, disabled()[2])
    }

    /**
     * Use case: Ctrl+C, Ctrl+X and Ctrl+V do what the buttons do, and nothing while their button is disabled.
     */
    @Test
    fun shortcutsCutCopyAndPaste() {
        open("Images")
        key(KeyCode.V)
        key(KeyCode.C)
        assertNull(ProjectManager.clipboardProperty.get())

        press("btnSelectAll")
        key(KeyCode.C)
        open("Videos")
        key(KeyCode.V)
        settle()
        assertEquals(listOf("one", "two"), media(folder("Videos")))

        press("btnSelectAll")
        key(KeyCode.X)
        assertNotNull(ProjectManager.clipboardProperty.get())
        key(KeyCode.V)
        settle()
        assertEquals(listOf("one", "two"), media(folder("Videos")))
    }

    /**
     * Use case: the menu of the tiles cuts, copies and pastes, with the same rules as the ribbon.
     */
    @Test
    fun tileMenuCopiesAndPastes() {
        open("Images")
        val first = tileMenu()
        assertEquals(listOf(false, false, true), listOf("mniCut", "mniCopy", "mniPaste").map { first.entry(it).isDisable })
        choose(first, "mniCopy")

        val second = tileMenu()
        assertEquals(false, second.entry("mniPaste").isDisable)
        choose(second, "mniPaste")
        settle()

        assertEquals(listOf("one", "two", "one (2)"), media(folder("Images")))
    }

    /**
     * Use case: "Paste" of the folder menu puts the copied media into the chosen folder.
     */
    @Test
    fun folderMenuPastesMedia() {
        copyImages()

        val menu = folderMenu("Videos")
        assertEquals(false, menu.entry("mniPaste").isDisable)
        choose(menu, "mniPaste")
        settle()

        assertEquals(listOf("one", "two"), media(folder("Videos")))
        assertEquals(listOf("one", "two"), media(folder("Images")))
    }

    /**
     * Use case: a folder in the clipboard can be pasted by the folder menu only; ribbon and tile menu paste media.
     */
    @Test
    fun aFolderInTheClipboardDisablesPastingMedia() {
        fx { ProjectManager.copyFolder(folder("Videos")) }
        open("Images")

        assertEquals(true, disabled()[2])
        val tiles = tileMenu()
        assertEquals(true, tiles.entry("mniPaste").isDisable)
        fx { tiles.hide() }
        val folders = folderMenu("Images")
        assertEquals(false, folders.entry("mniPaste").isDisable)
        fx { folders.hide() }
    }

    /**
     * Use case: a used name asks once, like dragging: Cancel pastes nothing, "Rename" numbers the copies, "Replace" asks a
     * second time.
     */
    @Test
    fun aUsedNameAsksBeforePasting() {
        ProjectManagerSupport.import(folder("Videos"), listOf(picture("one")))
        copyImages()
        open("Videos")
        val button = RibbonSupport.button(window.scene, "btnPaste")

        AlertSupport.start { button.fire() }
        AlertSupport.press(AlertSupport.shown(), ButtonType.CANCEL)
        settle()
        assertEquals(listOf("one"), media(folder("Videos")))

        AlertSupport.start { button.fire() }
        answer(AlertSupport.shown(), "Rename")
        settle()
        assertEquals(listOf("one", "one (2)", "two"), media(folder("Videos")))
    }

    /**
     * Use case: media that were deleted leave the clipboard, so there is nothing to paste any more.
     */
    @Test
    fun deletedMediaCannotBePasted() {
        copyImages()

        fx { ProjectManager.delete(folder("Images").mediaModels.toList()) }

        assertEquals(true, disabled()[2])
        assertNull(ProjectManager.clipboardProperty.get())
    }

    // Copies the media of "Images", keeps them selected, starts [operation] and reads the buttons in the same step, before
    // the result of the operation can arrive.
    private fun disabledWhile(operation: () -> Unit): List<Boolean> {
        copyImages()
        val buttons = listOf("btnCut", "btnCopy", "btnPaste").map { RibbonSupport.button(window.scene, it) }
        var result = emptyList<Boolean>()
        fx {
            operation()
            result = buttons.map { it.isDisable }
        }
        return result
    }

    /**
     * Use case: while a save runs, nothing can be pasted; cutting and copying stay possible.
     */
    @Test
    fun savingDisablesPaste() {
        assertEquals(listOf(false, false, true), disabledWhile { ProjectManager.save(directory.resolve("other.hai")) })
    }

    /**
     * Use case: while an import runs, nothing can be pasted.
     */
    @Test
    fun importingDisablesPaste() {
        val file = picture("three")

        val disabled = disabledWhile { ProjectManager.import(ProjectManager.projectProperty, listOf(file)) }

        assertEquals(listOf(false, false, true), disabled)
    }

    /**
     * Use case: while a project is loaded, nothing can be pasted.
     */
    @Test
    fun loadingDisablesPaste() {
        assertEquals(true, disabledWhile { ProjectManager.load(directory.resolve("project.hai")) }[2])
    }

    /**
     * Use case: only one operation runs at a time, so while media are exported nothing can be pasted; cutting and copying
     * stay possible.
     */
    @Test
    fun exportingDisablesPaste() {
        val items = listOf(ExportItem(folder("Images").mediaModels[0], directory.resolve("exported.png")))

        assertEquals(listOf(false, false, true), disabledWhile { ProjectManager.export(items) })
    }

    // Puts content onto the clipboard of the system the way another application does, and lets the window notice it the
    // way the next action of the user does.
    private fun copiedElsewhere(fill: ClipboardContent.() -> Unit) {
        fx { Clipboard.getSystemClipboard().setContent(ClipboardContent().apply(fill)) }
        key(KeyCode.SHIFT)
    }

    private fun filesOnClipboard(): List<Path> {
        var files = emptyList<Path>()
        fx { files = Clipboard.getSystemClipboard().files.orEmpty().map { it.toPath() } }
        return files
    }

    /**
     * Use case: files copied in another application are pasted into the shown folder; the ones that are no image are named
     * in one error.
     */
    @Test
    fun filesCopiedElsewhereAreImported() {
        val text = Files.writeString(directory.resolve("notes.txt"), "text")
        open("Videos")
        assertEquals(true, disabled()[2])
        copiedElsewhere { putFiles(listOf(picture("three").toFile(), text.toFile())) }
        assertEquals(false, disabled()[2])

        press("btnPaste")
        val error = AlertSupport.shown()
        assertTrue(error.contentText.contains("notes.txt"), error.contentText)
        AlertSupport.press(error, ButtonType.OK)
        settle()

        assertEquals(listOf("three"), media(folder("Videos")))
    }

    /**
     * Use case: a video file copied in another application is pasted into the shown folder; copying it in the
     * application hands out a file with exactly the same bytes.
     */
    @Test
    fun aCopiedVideoIsImportedAndCopiedUnchanged() {
        val programs = VideoSupport.programs()
        fx { ProjectManager.videoTools = VideoTools(programs) }
        val video = VideoSupport.video(programs, directory, "clip.mp4")
        open("Videos")
        copiedElsewhere { putFiles(listOf(video.toFile())) }

        press("btnPaste")
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { media(folder("Videos")).isNotEmpty() }
        settle()
        assertEquals(listOf("clip"), media(folder("Videos")))

        press("btnSelectAll")
        press("btnCopy")
        assertArrayEquals(Files.readAllBytes(video), Files.readAllBytes(filesOnClipboard().single()))
    }

    /**
     * Use case: a picture copied without a file, a screenshot, becomes a new medium; the next one gets a number.
     */
    @Test
    fun aCopiedPictureBecomesAMedium() {
        open("Videos")
        copiedElsewhere { putImage(WritableImage(3, 2)) }

        press("btnPaste")
        settle()
        key(KeyCode.V)
        settle()

        assertEquals(listOf("Pasted image", "Pasted image (2)"), media(folder("Videos")))
        val entry = folder("Videos").mediaModels[0].historyModels.last()
        var width = 0
        fx { width = ProjectManager.resolveContent(entry).use { ImageIO.read(it).width } }
        assertEquals(3, width)
    }

    /**
     * Use case: "Paste" of the folder menu imports what was copied elsewhere into the chosen folder.
     */
    @Test
    fun theFolderMenuPastesFromOutside() {
        open("Images")
        copiedElsewhere { putFiles(listOf(picture("three").toFile())) }

        val menu = folderMenu("Videos")
        assertEquals(false, menu.entry("mniPaste").isDisable)
        choose(menu, "mniPaste")
        settle()

        assertEquals(listOf("three"), media(folder("Videos")))
    }

    /**
     * Use case: text copied elsewhere cannot be pasted; what the application copied before stays usable.
     */
    @Test
    fun textCopiedElsewhereIsIgnored() {
        open("Videos")
        copiedElsewhere { putString("text") }
        assertEquals(true, disabled()[2])

        copyImages()
        copiedElsewhere { putString("text") }
        open("Videos")
        press("btnPaste")
        settle()

        assertEquals(listOf("one", "two"), media(folder("Videos")))
    }

    /**
     * Use case: a paste from outside is an import, so it is locked while a save runs.
     */
    @Test
    fun savingDisablesPastingFromOutside() {
        open("Videos")
        copiedElsewhere { putImage(WritableImage(3, 2)) }
        val button = RibbonSupport.button(window.scene, "btnPaste")
        var disabled = false

        fx {
            ProjectManager.save(directory.resolve("other.hai"))
            disabled = button.isDisable
        }

        assertTrue(disabled)
    }

    /**
     * Use case: copied media are files of the clipboard of the system with their content; a cut takes them off again, and
     * closing the application removes them.
     */
    @Test
    fun copiedMediaAreFilesOfTheSystem() {
        copyImages()

        val files = filesOnClipboard()
        assertEquals(listOf("one.png", "two.png"), files.map { it.fileName.toString() })
        assertTrue(files.all { Files.size(it) > 0 })

        press("btnCut")
        assertEquals(emptyList<Path>(), filesOnClipboard())
        assertEquals(emptyList<Path>(), files.filter { Files.exists(it) })

        press("btnCopy")
        val again = filesOnClipboard()
        fx { window.hide() }
        assertEquals(emptyList<Path>(), filesOnClipboard())
        assertEquals(emptyList<Path>(), again.filter { Files.exists(it) })
    }

    /**
     * Use case: a copied folder is a directory with its media on the clipboard of the system; a cut folder is not.
     */
    @Test
    fun aCopiedFolderIsADirectoryOfTheSystem() {
        val menu = folderMenu("Images")
        choose(menu, "mniCopy")

        val copied = filesOnClipboard().single()
        assertEquals("Images", copied.fileName.toString())
        assertTrue(Files.size(copied.resolve("one.png")) > 0)
        assertTrue(Files.size(copied.resolve("two.png")) > 0)

        choose(folderMenu("Images"), "mniCut")
        assertEquals(emptyList<Path>(), filesOnClipboard())
    }

    /**
     * Use case: an encrypted project is copied like any other one, the files holding the content in the clear.
     */
    @Test
    fun anEncryptedProjectIsCopiedAtOnce() {
        ProjectManagerSupport.save(directory.resolve("secret.hai"), "secret".toCharArray())

        copyImages()

        val files = filesOnClipboard()
        assertEquals(listOf("one.png", "two.png"), files.map { it.fileName.toString() })
        assertTrue(files.all { ImageIO.read(it.toFile()) != null })
    }
}
