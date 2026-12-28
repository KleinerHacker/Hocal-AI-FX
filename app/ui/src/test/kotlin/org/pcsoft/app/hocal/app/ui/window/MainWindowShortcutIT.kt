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

package org.pcsoft.app.hocal.app.ui.window

import javafx.scene.input.Clipboard
import javafx.event.Event
import javafx.scene.control.ButtonType
import javafx.scene.control.ContextMenu
import javafx.scene.control.DialogPane
import javafx.scene.control.TextField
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectClipboard
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.testfx.api.FxRobot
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
 * Integration test of the shortcuts of the main window: the folder tree takes F2, Ctrl+X, Ctrl+C, Ctrl+V and Delete
 * while it has the focus, otherwise they act on the media; and media are renamed with F2 and the menu of the tiles.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowShortcutIT {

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
        directory = Files.createTempDirectory("hocal-shortcut-it")
        ProjectManagerSupport.import(folder("Images"), listOf(picture("one"), picture("two")))
        ProjectManagerSupport.save(directory.resolve("project.hai"))
        Clipboard.getSystemClipboard().clear()
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.show()
    }

    /** Waits for the operations and leaves an empty project behind, which empties the clipboard as well. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.reset() }
    }

    private fun picture(name: String): Path {
        val file = Files.createTempDirectory(directory, "picture").resolve("$name.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun folder(name: String): ProjectFolderModel =
        ProjectManager.projectProperty.folderModels.first { it.name == name }

    private fun rootNames(): List<String?> = ProjectManager.projectProperty.folderModels.map { it.name }

    private fun media(container: ProjectContainerModel): List<String?> = container.mediaModels.map { it.name }

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun item(name: String): TreeItem<ProjectTreeNode> =
        tree().root.children.first { it.value.label.get() == name }

    private fun focusTree(name: String) {
        fx {
            tree().selectionModel.select(item(name))
            tree().requestFocus()
        }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun tiles(): FlowPane {
        fx {
            window.scene.root.applyCss()
            window.scene.root.layout()
        }
        return window.scene.lookup("#flwMedia") as FlowPane
    }

    private fun clickFirstTile() {
        FxRobot().clickOn(tiles().children[0])
        WaitForAsyncUtils.waitForFxEvents()
    }

    // A key goes to whatever has the focus, as with the keyboard.
    private fun key(code: KeyCode, ctrl: Boolean = false) = fx {
        Event.fireEvent(window.scene.focusOwner, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, ctrl, false, false))
    }

    // A key that opens a dialog, which blocks the FX thread until it is answered.
    private fun keyOpensDialog(code: KeyCode): DialogPane {
        val owner = window.scene.focusOwner
        AlertSupport.start {
            Event.fireEvent(owner, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false))
        }
        return AlertSupport.shown()
    }

    private fun type(pane: DialogPane, text: String) = fx { (pane.lookup("#txtName") as TextField).text = text }

    /**
     * Use case: with the focus on the tree, Ctrl+C and Ctrl+V copy the folder into the selected one.
     */
    @Test
    fun theTreeCopiesAndPastesFolders() {
        focusTree("Videos")
        key(KeyCode.C, ctrl = true)
        focusTree("Images")

        key(KeyCode.V, ctrl = true)

        assertEquals(listOf("Videos"), folder("Images").folderModels.map { it.name })
    }

    /**
     * Use case: with the focus on the tree, Ctrl+X cuts the folder, although media are selected in the gallery.
     */
    @Test
    fun theFocusedTreeWinsOverTheGallery() {
        focusTree("Images")
        clickFirstTile()
        focusTree("Images")

        key(KeyCode.X, ctrl = true)

        assertTrue(ProjectManager.clipboardProperty.get() is ProjectClipboard.Folder)
    }

    /**
     * Use case: a click on a tile takes the focus from the tree, so Ctrl+C copies the medium.
     */
    @Test
    fun aClickedTileTakesTheFocus() {
        focusTree("Images")
        clickFirstTile()

        key(KeyCode.C, ctrl = true)

        assertTrue(ProjectManager.clipboardProperty.get() is ProjectClipboard.Media)
    }

    /**
     * Use case: Delete on the tree asks for the folder, not for the selected media.
     */
    @Test
    fun deleteOnTheTreeRemovesTheFolder() {
        focusTree("Videos")

        AlertSupport.press(keyOpensDialog(KeyCode.DELETE), ButtonType.YES)

        assertEquals(listOf("Images"), rootNames())
        assertEquals(listOf("one", "two"), media(folder("Images")))
    }

    /**
     * Use case: F2 on the tree renames the folder.
     */
    @Test
    fun f2OnTheTreeRenamesTheFolder() {
        focusTree("Videos")

        val pane = keyOpensDialog(KeyCode.F2)
        type(pane, "Films")
        AlertSupport.press(pane, ButtonType.OK)

        assertEquals(listOf("Images", "Films"), rootNames())
    }

    /**
     * Use case: F2 in the gallery renames the selected medium; the name of another medium cannot be taken.
     */
    @Test
    fun f2RenamesTheSelectedMedium() {
        focusTree("Images")
        clickFirstTile()

        val pane = keyOpensDialog(KeyCode.F2)
        type(pane, "two")
        assertTrue(pane.lookupButton(ButtonType.OK).isDisable)
        type(pane, "Lake")
        AlertSupport.press(pane, ButtonType.OK)

        assertEquals(listOf("Lake", "two"), media(folder("Images")))
    }

    /**
     * Use case: with several media selected F2 does nothing.
     */
    @Test
    fun f2NeedsExactlyOneMedium() {
        focusTree("Images")
        clickFirstTile()
        val selectAll = RibbonSupport.button(window.scene, "btnSelectAll")
        fx { selectAll.fire() }

        key(KeyCode.F2)

        assertFalse(AlertSupport.isShown())
    }

    /**
     * Use case: "Rename" of the menu of the tiles renames the medium as F2 does.
     */
    @Test
    fun theTileMenuRenames() {
        focusTree("Images")
        val tile = tiles().children[0]
        fx {
            Event.fireEvent(
                tile,
                ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
            )
        }
        val menu = Window.getWindows().filterIsInstance<ContextMenu>().first { it.id == "mnuTile" && it.isShowing }

        AlertSupport.start { menu.items.first { it.id == "mniRename" }.fire() }
        val pane = AlertSupport.shown()
        type(pane, "Lake")
        AlertSupport.press(pane, ButtonType.OK)
        fx { menu.hide() }

        assertEquals(listOf("Lake", "two"), media(folder("Images")))
    }
}
