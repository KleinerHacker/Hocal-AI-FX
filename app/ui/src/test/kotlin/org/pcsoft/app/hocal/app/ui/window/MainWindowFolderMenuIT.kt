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
import javafx.scene.control.Label
import javafx.scene.control.MenuItem
import javafx.scene.control.TextField
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.input.ContextMenuEvent
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.fx.model.ExportItem
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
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
 * Integration test of the context menu of the folder tree in the main window: what every entry does to the project and
 * the selection, and which entry is disabled while an operation runs.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowFolderMenuIT {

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
    private lateinit var projectFile: Path

    /**
     * Shows the main window with a saved project of the folders "Images", holding one medium, and "Videos".
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset(listOf(FolderStructure("Images"), FolderStructure("Videos")))
        directory = Files.createTempDirectory("hocal-folder-menu-it")
        val picture = directory.resolve("one.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", picture.toFile()))
        ProjectManagerSupport.import(folder("Images"), listOf(picture))
        projectFile = directory.resolve("project.hai")
        ProjectManagerSupport.save(projectFile)
        Clipboard.getSystemClipboard().clear()
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.show()
    }

    /** Waits until no operation runs any more and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.reset() }
    }

    private fun folder(name: String): ProjectFolderModel =
        ProjectManager.projectProperty.folderModels.first { it.name == name }

    private fun rootNames(): List<String?> = ProjectManager.projectProperty.folderModels.map { it.name }

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun selected(): String = tree().selectionModel.selectedItem.value.label.get()

    private fun item(name: String, from: TreeItem<ProjectTreeNode> = tree().root): TreeItem<ProjectTreeNode>? =
        if (from !== tree().root && from.value.label.get() == name) {
            from
        } else {
            from.children.firstNotNullOfOrNull { item(name, it) }
        }

    // Right clicks the node of the folder, or the project root without a name, and returns the shown menu.
    private fun menu(name: String? = null): ContextMenu {
        fx {
            tree().scene.root.applyCss()
            tree().scene.root.layout()
            val target = if (name == null) tree().root else item(name)!!
            val cell = tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.treeItem === target }
            Event.fireEvent(
                cell,
                ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
            )
        }
        return Window.getWindows().filterIsInstance<ContextMenu>().first { it.id == "mnuFolder" && it.isShowing }
    }

    private fun ContextMenu.entry(id: String): MenuItem = items.first { it.id == id }

    private fun choose(folder: String?, id: String) {
        val menu = menu(folder)
        fx {
            menu.entry(id).fire()
            menu.hide()
        }
    }

    // Chooses an entry that opens a dialog, which blocks the FX thread until it is answered.
    private fun chooseAndAnswer(folder: String?, id: String, answer: ButtonType, name: String? = null) {
        val menu = menu(folder)
        AlertSupport.start { menu.entry(id).fire() }
        val pane = AlertSupport.shown()
        if (name != null) fx { (pane.lookup("#txtName") as TextField).text = name }
        AlertSupport.press(pane, answer)
    }

    /**
     * Use case: "New" asks for a name, creates the folder below the selected one and selects it.
     */
    @Test
    fun newCreatesAFolderBelowTheSelection() {
        chooseAndAnswer("Images", "mniNew", ButtonType.OK, "Holiday")

        assertEquals(listOf("Holiday"), folder("Images").folderModels.map { it.name })
        assertEquals("Holiday", selected())
    }

    /**
     * Use case: "New" on the project root creates a folder there; cancelling creates none.
     */
    @Test
    fun newOnTheRootAndCancel() {
        chooseAndAnswer(null, "mniNew", ButtonType.CANCEL, "Sounds")
        assertEquals(listOf("Images", "Videos"), rootNames())

        chooseAndAnswer(null, "mniNew", ButtonType.OK, "Sounds")
        assertEquals(listOf("Images", "Videos", "Sounds"), rootNames())
    }

    /**
     * Use case: "Rename" starts with the current name and renames the selected folder.
     */
    @Test
    fun renameChangesTheName() {
        chooseAndAnswer("Videos", "mniRename", ButtonType.OK, "Films")

        assertEquals(listOf("Images", "Films"), rootNames())
        assertEquals("Films", selected())
    }

    /**
     * Use case: "Copy" and "Paste" duplicate a folder with its media into the selected one and select the copy.
     */
    @Test
    fun copyAndPasteDuplicate() {
        choose("Images", "mniCopy")
        choose("Videos", "mniPaste")

        assertEquals(listOf("Images", "Videos"), rootNames())
        val copy = folder("Videos").folderModels.single()
        assertEquals("Images", copy.name)
        assertEquals(1, copy.mediaModels.size)
        assertEquals("Images", selected())
    }

    /**
     * Use case: "Cut" and "Paste" move a folder into the selected one; afterwards the clipboard is empty, so "Paste" is
     * disabled.
     */
    @Test
    fun cutAndPasteMove() {
        choose("Images", "mniCut")
        choose("Videos", "mniPaste")
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(listOf("Videos"), rootNames())
        assertEquals(listOf("Images"), folder("Videos").folderModels.map { it.name })
        val menu = menu("Videos")
        assertTrue(menu.entry("mniPaste").isDisable)
        fx { menu.hide() }
    }

    /**
     * Use case: "Paste" is disabled while the clipboard is empty and for a cut folder itself.
     */
    @Test
    fun pasteFollowsTheClipboard() {
        val empty = menu("Images")
        assertTrue(empty.entry("mniPaste").isDisable)
        fx { empty.hide() }

        choose("Images", "mniCut")

        val own = menu("Images")
        assertTrue(own.entry("mniPaste").isDisable)
        fx { own.hide() }
    }

    /**
     * Use case: "Delete" asks first; cancelling keeps the folder, confirming removes it and selects its parent.
     */
    @Test
    fun deleteAsksFirst() {
        chooseAndAnswer("Images", "mniDelete", ButtonType.CANCEL)
        assertEquals(listOf("Images", "Videos"), rootNames())

        chooseAndAnswer("Images", "mniDelete", ButtonType.YES)

        assertEquals(listOf("Videos"), rootNames())
        assertEquals(tree().root, tree().selectionModel.selectedItem)
    }

    /**
     * Use case: "Properties" opens the window of the folder with its counts.
     */
    @Test
    fun propertiesOpensTheWindow() {
        choose("Images", "mniProperties")

        val properties = Window.getWindows().filterIsInstance<FolderPropertiesWindow>().first { it.isShowing }
        assertEquals("Properties - Images", properties.title)
        assertEquals("1", (properties.scene.lookup("#lblMedia") as Label).text)
        fx { properties.hide() }
    }

    // Copies "Images", opens the menu of "Videos", starts [operation] and reads the disabled entries in the same step,
    // before the result of the operation can arrive.
    private fun disabledWhile(operation: () -> Unit): Set<String> {
        choose("Images", "mniCopy")
        val menu = menu("Videos")
        var result: Set<String> = emptySet()
        fx {
            operation()
            result = menu.items.filter { it.isDisable }.mapNotNull { it.id }.toSet()
        }
        fx { menu.hide() }
        return result
    }

    private val changingEntries = setOf("mniNew", "mniRename", "mniPaste", "mniDelete")

    /**
     * Use case: nothing runs, so every entry of a folder is enabled.
     */
    @Test
    fun nothingIsDisabledWhileIdle() {
        assertEquals(emptySet<String>(), disabledWhile {})
    }

    /**
     * Use case: while a save runs, the entries that change the project are disabled; cut, copy and properties stay.
     */
    @Test
    fun savingDisablesTheChangingEntries() {
        assertEquals(changingEntries, disabledWhile { ProjectManager.save(directory.resolve("other.hai")) })
    }

    /**
     * Use case: while an import runs, the same entries are disabled.
     */
    @Test
    fun importingDisablesTheChangingEntries() {
        val picture = directory.resolve("one.png")

        val disabled = disabledWhile { ProjectManager.import(ProjectManager.projectProperty, listOf(picture)) }

        assertEquals(changingEntries, disabled)
    }

    /**
     * Use case: while a project is loaded, the same entries are disabled.
     */
    @Test
    fun loadingDisablesTheChangingEntries() {
        assertEquals(changingEntries, disabledWhile { ProjectManager.load(projectFile) })
    }

    /**
     * Use case: while an export runs, which reads media, only "Delete" is disabled.
     */
    @Test
    fun exportingDisablesDeleteOnly() {
        val items = listOf(ExportItem(folder("Images").mediaModels.single(), directory.resolve("exported.png")))

        assertEquals(setOf("mniDelete"), disabledWhile { ProjectManager.export(items) })
    }
}
