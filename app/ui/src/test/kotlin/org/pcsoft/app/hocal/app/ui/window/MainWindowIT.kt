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

import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.Separator
import javafx.scene.control.SeparatorMenuItem
import javafx.scene.control.SplitPane
import javafx.scene.control.ToolBar
import javafx.scene.control.TreeView
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.event.Event
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.FlowPane
import javafx.stage.Modality
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.GalleryItem
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.nameLabel
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.media
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.util.Locale
import java.util.ResourceBundle

/**
 * Integration test of the main window: the window is built and shown exactly like the application does it, on the
 * headless toolkit, and its properties, its menu, its toolbar and its components are read from the real stage.
 *
 * The window loads its bundle in the default language, so the default locale is fixed to English for the whole
 * class and restored afterwards; the result must not depend on the language of the machine.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowIT {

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
    private lateinit var directory: java.nio.file.Path

    /**
     * Shows the main window, as the application does at its start.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        // The project manager is a singleton; every test starts on the empty project.
        ProjectManager.reset()
        // A status file of its own, so the test never touches the status file in the home directory of the user.
        directory = Files.createTempDirectory("hocal-window-it")
        window = MainWindow(directory.resolve("status.properties"))
        window.show()
    }

    private val project
        get() = ProjectManager.projectProperty

    private fun menuBar(): MenuBar = window.scene.lookup("#mnuMain") as MenuBar

    private fun toolBar(): ToolBar = window.scene.lookup("#tlbMain") as ToolBar

    private fun split(): SplitPane = window.scene.lookup("#splMain") as SplitPane

    private fun item(id: String): MenuItem = menuBar().menus.flatMap { it.items }.first { it.id == id }

    private fun button(id: String): Button = window.scene.lookup("#$id") as Button

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun tiles(): List<GalleryItem> =
        (window.scene.lookup("#flwMedia") as FlowPane).children.filterIsInstance<GalleryItem>()

    private fun total(): String = (window.scene.lookup("#lblTotal") as Label).text

    private fun inFolder(): String = (window.scene.lookup("#lblFolder") as Label).text

    // The frame of a tile is visible while the tile is selected.
    private fun selectedNames(): List<String?> = tiles().filter { it.lookup("#rgnSelection").isVisible }.map { nameLabel(it).text }

    private fun names(vararg models: ProjectMediaModel): List<String?> = models.map { it.name }

    private fun press(tile: GalleryItem, ctrl: Boolean = false) = fx {
        Event.fireEvent(
            tile,
            MouseEvent(
                MouseEvent.MOUSE_PRESSED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1, false, ctrl, false, false,
                true, false, false, true, false, true, null,
            ),
        )
    }

    private fun selectInTree(index: Int?) = fx {
        tree().selectionModel.select(if (index == null) tree().root else tree().root.children[index])
    }

    private fun selectedInTree(): ProjectContainerModel? = tree().selectionModel.selectedItem?.value?.model

    private fun label(item: MenuItem): String = if (item is SeparatorMenuItem) "-" else item.text

    private fun sameImage(expected: Image, actual: Image?): Boolean {
        if (actual == null || expected.width != actual.width || expected.height != actual.height) return false
        val a = expected.pixelReader
        val b = actual.pixelReader
        return (0 until expected.height.toInt()).all { y -> (0 until expected.width.toInt()).all { x -> a.getArgb(x, y) == b.getArgb(x, y) } }
    }

    private fun assertIcon(name: String, graphic: Node?) {
        assertTrue(graphic is ImageView, "No icon for $name")
        val view = graphic as ImageView
        assertTrue(sameImage(HocalIcons.image(name, 32), view.image), "Wrong icon for $name")
        assertEquals(16.0, view.fitWidth)
    }

    /** Puts two folders and two media into the project: Alpha with 3 media, Beta without, 2 media in the root. */
    private fun fillProject() = fx {
        project.folders = listOf(folder(1, "Alpha", media(10, 3)), folder(2, "Beta"))
        project.media = media(20, 2)
    }

    /**
     * Use case: the user starts the application. The window is open and carries the title `Hocal AI`, taken from
     * the message bundle.
     */
    @Test
    fun windowIsShownWithTitle() {
        assertTrue(window.isShowing)
        assertEquals("Hocal AI", window.title)
    }

    /**
     * Use case: the name of the project is the name of its file. Without a file the title is the product name and the
     * root of the tree shows the default text; with a file both show its name without the extension, and another
     * file changes them.
     */
    @Test
    fun projectNameIsTheNameOfTheFile() {
        assertEquals("Hocal AI", window.title)
        val defaultText = ResourceBundle.getBundle("messages/bundle").getString("component.projectTree.root")
        assertEquals(defaultText, tree().root.value.label.get())

        ProjectManagerSupport.save(directory.resolve("sample.hai"))
        assertEquals("sample - Hocal AI", window.title)
        assertEquals("sample", tree().root.value.label.get())

        ProjectManagerSupport.save(directory.resolve("renamed.hai"))
        assertEquals("renamed - Hocal AI", window.title)
        assertEquals("renamed", tree().root.value.label.get())

        fx { item("mniNew").fire() }
        assertEquals("Hocal AI", window.title)
        assertEquals(defaultText, tree().root.value.label.get())
    }

    /**
     * Use case: the project has unsaved changes. An asterisk follows the name of the project in the title and in the root of
     * the tree, and "Save" is enabled in the menu and the toolbar; after saving the asterisk is gone and "Save" is disabled
     * again. A project without a file shows the asterisk behind the product name and the default text.
     */
    @Test
    fun unsavedChangesAreShownAndEnableSave() {
        val defaultText = ResourceBundle.getBundle("messages/bundle").getString("component.projectTree.root")
        fx { ProjectManager.markModified() }
        assertEquals("Hocal AI*", window.title)
        assertEquals("$defaultText*", tree().root.value.label.get())
        assertFalse(item("mniSave").isDisable)
        assertFalse(button("btnSave").isDisable)

        ProjectManagerSupport.save(directory.resolve("sample.hai"))
        assertEquals("sample - Hocal AI", window.title)
        assertEquals("sample", tree().root.value.label.get())
        assertTrue(item("mniSave").isDisable)
        assertTrue(button("btnSave").isDisable)

        fx { ProjectManager.markModified() }
        assertEquals("sample* - Hocal AI", window.title)
        assertEquals("sample*", tree().root.value.label.get())
    }

    /**
     * Use case: the window opens in the size fixed for it, 1280 x 800, and cannot be dragged smaller than
     * 900 x 600.
     */
    @Test
    fun windowHasSizeAndMinimumSize() {
        assertEquals(1280.0, window.width)
        assertEquals(800.0, window.height)
        assertEquals(900.0, window.minWidth)
        assertEquals(600.0, window.minHeight)
    }

    /**
     * Use case: the window can be resized and does not block any other window, so it is not modal.
     */
    @Test
    fun windowIsResizableAndNotModal() {
        assertTrue(window.isResizable)
        assertEquals(Modality.NONE, window.modality)
    }

    /**
     * Use case: the window shows the application icon; every size that exists as a file is handed to the window
     * system, so it can choose the one it needs.
     */
    @Test
    fun windowCarriesApplicationIcons() {
        assertEquals(HocalIcons.appSizes.size, window.icons.size)
        assertEquals(HocalIcons.appSizes.map { it.toDouble() }, window.icons.map { it.width })
    }

    /**
     * Use case: the content of the window is the border pane of the FXML, reachable through its identifier.
     */
    @Test
    fun windowContentIsTheBorderPaneOfTheFxml() {
        val root = window.scene.root
        assertTrue(root is BorderPane)
        assertEquals("pnlRoot", root.id)
        assertFalse(root.isDisabled)
    }

    /**
     * Use case: the user opens the menu bar and finds the menus "File", "Content" and "Selection" with their entries in
     * the specified order: New, Open, separator, Save, Save As, separator, Exit; Export, Import, separator, Delete;
     * Select All, Select None, Invert Selection.
     */
    @Test
    fun menusListTheirEntriesInOrder() {
        val menus: List<Menu> = menuBar().menus
        assertEquals(listOf("File", "Content", "Selection"), menus.map { it.text })
        assertEquals(listOf("New", "Open", "-", "Save", "Save As", "-", "Exit"), menus[0].items.map { label(it) })
        assertEquals(listOf("Export...", "Import...", "-", "Delete"), menus[1].items.map { label(it) })
        assertEquals(listOf("Select All", "Select None", "Invert Selection"), menus[2].items.map { label(it) })
    }

    /**
     * Use case: every menu entry shows its own icon, the picture of the file with that name.
     */
    @Test
    fun menuEntriesCarryTheirIcons() {
        mapOf(
            "mniNew" to "new", "mniOpen" to "open", "mniSave" to "save", "mniSaveAs" to "save-as",
            "mniExit" to "exit", "mniExport" to "export", "mniImport" to "import", "mniDelete" to "delete",
        ).forEach { (id, icon) -> assertIcon(icon, item(id).graphic) }
    }

    /**
     * Use case: the user presses a shortcut. Open, Save, Save As, Export and Import carry Ctrl+O, Ctrl+S,
     * Ctrl+Shift+S, Ctrl+E and Ctrl+I, Delete carries the Delete key, Exit carries Alt+F4, Select All carries Ctrl+A, New and the other entries of the
     * selection menu carry none.
     */
    @Test
    fun menuEntriesCarryTheirShortcuts() {
        assertEquals(null, item("mniNew").accelerator)
        assertEquals(KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN), item("mniOpen").accelerator)
        assertEquals(KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN), item("mniSave").accelerator)
        assertEquals(
            KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN),
            item("mniSaveAs").accelerator,
        )
        assertEquals(KeyCodeCombination(KeyCode.F4, KeyCombination.ALT_DOWN), item("mniExit").accelerator)
        assertEquals(KeyCodeCombination(KeyCode.E, KeyCombination.CONTROL_DOWN), item("mniExport").accelerator)
        assertEquals(KeyCodeCombination(KeyCode.I, KeyCombination.CONTROL_DOWN), item("mniImport").accelerator)
        assertEquals(KeyCodeCombination(KeyCode.DELETE), item("mniDelete").accelerator)
        assertEquals(KeyCodeCombination(KeyCode.A, KeyCombination.CONTROL_DOWN), item("mniSelectAll").accelerator)
        assertEquals(null, item("mniSelectNone").accelerator)
        assertEquals(null, item("mniSelectInvert").accelerator)
    }

    /**
     * Use case: New, Open, Save As, Import, Exit and the entries of the selection menu can be chosen; Export and Delete
     * are shown but disabled as long as no medium is selected, and Save as long as the project has no unsaved changes, in
     * the menu as well as Export and Save in the toolbar.
     */
    @Test
    fun exportAndDeleteAreDisabledWithoutSelection() {
        listOf("mniNew", "mniOpen", "mniSaveAs", "mniImport", "mniExit", "mniSelectAll", "mniSelectNone", "mniSelectInvert")
            .forEach { assertFalse(item(it).isDisable, it) }
        assertTrue(item("mniExport").isDisable)
        assertTrue(item("mniDelete").isDisable)
        assertTrue(item("mniSave").isDisable)
        listOf("btnOpen", "btnSaveAs", "btnImport").forEach { assertFalse(button(it).isDisable, it) }
        assertTrue(button("btnExport").isDisable)
        assertTrue(button("btnSave").isDisable)
    }

    /**
     * Use case: the user selects media (here through the selection menu); Export and Delete are enabled in the menu and
     * Export in the toolbar, and they are disabled again when the selection is cleared.
     */
    @Test
    fun exportIsEnabledWhileAMediumIsSelected() {
        fillProject()
        fx { item("mniSelectAll").fire() }
        assertEquals(2, selectedNames().size)
        assertFalse(item("mniExport").isDisable)
        assertFalse(item("mniDelete").isDisable)
        assertFalse(button("btnExport").isDisable)

        fx { item("mniSelectNone").fire() }
        assertTrue(item("mniExport").isDisable)
        assertTrue(item("mniDelete").isDisable)
        assertTrue(button("btnExport").isDisable)
    }

    /**
     * Use case: the user chooses the entries of the selection menu: "Select All" selects every tile of the shown folder
     * and frames it, "Invert Selection" swaps selected and unselected tiles, "Select None" clears the selection; inside a
     * folder it selects the tiles of that folder only.
     */
    @Test
    fun selectionMenuSelectsTheTiles() {
        fillProject()
        val models = project.mediaModels.toList()

        fx { item("mniSelectAll").fire() }
        assertEquals(names(models[0], models[1]), selectedNames())

        press(tiles()[1], ctrl = true)
        assertEquals(names(models[0]), selectedNames())
        fx { item("mniSelectInvert").fire() }
        assertEquals(names(models[1]), selectedNames())
        fx { item("mniSelectInvert").fire() }
        assertEquals(names(models[0]), selectedNames())

        fx { item("mniSelectNone").fire() }
        assertTrue(selectedNames().isEmpty())

        fx { item("mniSelectInvert").fire() }
        assertEquals(names(models[0], models[1]), selectedNames())

        selectInTree(0)
        fx { item("mniSelectAll").fire() }
        assertEquals(project.folderModels[0].mediaModels.map { it.name }, selectedNames())
    }

    // The context menu is a window of its own while it shows; TestFX reaches it by the id of the FXML.
    private fun tileMenu(): javafx.scene.control.ContextMenu =
        javafx.stage.Window.getWindows().filterIsInstance<javafx.scene.control.ContextMenu>().first { it.id == "mnuTile" }

    private fun rightClick(tile: GalleryItem) = fx {
        Event.fireEvent(
            tile,
            javafx.scene.input.ContextMenuEvent(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null),
        )
    }

    /**
     * Use case: the context menu of the tiles lists Edit, Export, a separator and Delete, each with its icon; Edit has no
     * function yet and is disabled, Export and Delete are enabled.
     */
    @Test
    fun tileContextMenuListsItsEntries() {
        fillProject()
        rightClick(tiles()[0])
        val items = tileMenu().items

        assertEquals(listOf("Edit", "Export...", "-", "Delete"), items.map { label(it) })
        assertIcon("edit", items[0].graphic)
        assertIcon("export", items[1].graphic)
        assertIcon("delete", items[3].graphic)
        assertTrue(items[0].isDisable)
        assertFalse(items[1].isDisable)
        assertFalse(items[3].isDisable)
        assertEquals(KeyCodeCombination(KeyCode.DELETE), items[3].accelerator)
        fx { tileMenu().hide() }
    }

    /**
     * Use case: the user clicks a tile with the right mouse button. The menu opens; a tile outside the selection becomes the
     * only selected one first, a tile inside the selection leaves the selection of several tiles as it is.
     */
    @Test
    fun rightClickOpensTheMenuOnTheSelection() {
        fillProject()
        val models = project.mediaModels.toList()
        rightClick(tiles()[0])
        val menu = tileMenu()

        assertTrue(menu.isShowing)
        assertEquals(names(models[0]), selectedNames())
        assertFalse(item("mniExport").isDisable)

        fx { item("mniSelectAll").fire() }
        rightClick(tiles()[1])
        assertEquals(names(models[0], models[1]), selectedNames())
        fx { menu.hide() }

        press(tiles()[0])
        rightClick(tiles()[1])
        assertEquals(names(models[1]), selectedNames())
        fx { menu.hide() }
    }

    private fun confirmDelete(start: () -> Unit, answer: ButtonType): String {
        AlertSupport.start(start)
        val pane = AlertSupport.shown()
        val text = pane.contentText
        AlertSupport.press(pane, answer)
        return text
    }

    /**
     * Use case: the selected media are deleted through the menu and confirmed. They leave the project and the gallery, the
     * selection is empty, the project has unsaved changes and Export and Delete are disabled again; the media of the
     * folders stay.
     */
    @Test
    fun deletingTheSelectionRemovesTheMedia() {
        fillProject()
        assertEquals(2, tiles().size)
        fx { item("mniSelectAll").fire() }

        confirmDelete({ item("mniDelete").fire() }, ButtonType.YES)

        assertTrue(project.mediaModels.isEmpty())
        assertEquals(3, project.folderModels[0].mediaModels.size)
        assertTrue(tiles().isEmpty())
        assertTrue(selectedNames().isEmpty())
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertTrue(item("mniDelete").isDisable)
        assertTrue(item("mniExport").isDisable)
    }

    /**
     * Use case: the question names the count of the selected media; one medium and several media are told differently.
     */
    @Test
    fun deleteQuestionNamesTheCount() {
        fillProject()
        press(tiles()[0])
        val one = confirmDelete({ item("mniDelete").fire() }, ButtonType.CANCEL)
        fx { item("mniSelectAll").fire() }
        val two = confirmDelete({ item("mniDelete").fire() }, ButtonType.CANCEL)

        assertFalse(one.contains("2"))
        assertTrue(two.contains("2"))
    }

    /**
     * Use case: the user cancels the question. Nothing is deleted, the selection stays and the project is not changed.
     */
    @Test
    fun cancelledDeleteKeepsTheMedia() {
        fillProject()
        fx { item("mniSelectAll").fire() }

        confirmDelete({ item("mniDelete").fire() }, ButtonType.CANCEL)

        assertEquals(2, project.mediaModels.size)
        assertEquals(2, tiles().size)
        assertEquals(2, selectedNames().size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user chooses "Delete" in the context menu of the tiles. It deletes the selection, after the same
     * question, like the entry of the menu bar.
     */
    @Test
    fun contextMenuDeletesTheSelection() {
        fillProject()
        rightClick(tiles()[1])
        val delete = tileMenu().items.first { it.text == "Delete" }

        confirmDelete({ delete.fire() }, ButtonType.YES)

        assertEquals(1, project.mediaModels.size)
        assertEquals(1, tiles().size)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: Delete without a selected medium asks nothing and removes nothing.
     */
    @Test
    fun deleteWithoutSelectionDoesNothing() {
        fillProject()
        fx { item("mniDelete").fire() }

        assertFalse(AlertSupport.isShown())
        assertEquals(2, project.mediaModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user selects the media of a folder and then another folder in the tree; the selection is gone and
     * "Export" is disabled.
     */
    @Test
    fun selectingAnotherFolderClearsTheSelection() {
        fillProject()
        fx { item("mniSelectAll").fire() }
        assertFalse(item("mniExport").isDisable)

        selectInTree(1)
        assertTrue(selectedNames().isEmpty())
        assertTrue(item("mniExport").isDisable)
    }

    /**
     * Use case: every entry of the menu and every button of the toolbar has an action that reaches the view of the
     * window. The actions open dialogs of the system that a test cannot operate, so only the wiring is checked.
     */
    @Test
    fun entriesHaveAnAction() {
        listOf(
            "mniNew", "mniOpen", "mniSave", "mniSaveAs", "mniImport", "mniExport", "mniDelete", "mniExit",
            "mniSelectAll", "mniSelectNone", "mniSelectInvert",
        ).forEach { assertNotNull(item(it).onAction, it) }
        listOf("btnOpen", "btnSave", "btnSaveAs", "btnImport", "btnExport").forEach { assertNotNull(button(it).onAction, it) }
    }

    /**
     * Use case: the toolbar below the menu bar offers Open, Save, Save As, a separator, Export and Import, each with
     * the icon of its action and its text as tooltip.
     */
    @Test
    fun toolbarListsItsEntriesInOrder() {
        val items = toolBar().items
        assertEquals(6, items.size)
        assertTrue(items[3] is Separator)
        assertEquals(
            listOf(items[0], items[1], items[2], items[4], items[5]).map { (it as Button).id },
            listOf("btnOpen", "btnSave", "btnSaveAs", "btnExport", "btnImport"),
        )
        assertEquals(
            listOf("Open", "Save", "Save As", "Export...", "Import..."),
            listOf("btnOpen", "btnSave", "btnSaveAs", "btnExport", "btnImport").map { button(it).tooltip.text },
        )
        assertIcon("open", button("btnOpen").graphic)
        assertIcon("save", button("btnSave").graphic)
        assertIcon("save-as", button("btnSaveAs").graphic)
        assertIcon("export", button("btnExport").graphic)
        assertIcon("import", button("btnImport").graphic)
    }

    /**
     * Use case: the window is laid out as specified: the project tree left and the gallery right in a split pane,
     * the status bar at the bottom.
     */
    @Test
    fun windowHoldsTheComponents() {
        assertEquals(2, split().items.size)
        assertTrue(split().items[0] is ProjectTree)
        assertTrue(split().items[1] is Gallery)
        assertTrue((window.scene.root as BorderPane).bottom is ProjectStatusBar)
    }

    /**
     * Use case: a new window shows the empty project: only the root node in the tree, selected, no tile in the
     * gallery and both counts 0.
     */
    @Test
    fun emptyProjectIsShown() {
        assertTrue(tree().root.children.isEmpty())
        assertSame(project, selectedInTree())
        assertTrue(tiles().isEmpty())
        assertEquals("All media: 0", total())
        assertEquals("In folder: 0", inFolder())
    }

    /**
     * Use case: the user chooses a folder in the tree. The gallery shows the media of that folder and the status bar
     * counts them, while the total stays; choosing the root again shows the media of the root.
     */
    @Test
    fun selectionInTheTreeChangesGalleryAndFolderCount() {
        fillProject()
        assertEquals("All media: 5", total())
        assertEquals("In folder: 2", inFolder())
        assertEquals(2, tiles().size)

        val alpha = project.folderModels[0]
        fx { tree().selectionModel.select(tree().root.children[0]) }
        assertSame(alpha, selectedInTree())
        assertEquals(alpha.mediaModels.map { it.name }, tiles().map { nameLabel(it).text })
        assertEquals(3, tiles().size)
        assertEquals("All media: 5", total())
        assertEquals("In folder: 3", inFolder())

        fx { tree().selectionModel.select(tree().root.children[1]) }
        assertTrue(tiles().isEmpty())
        assertEquals("In folder: 0", inFolder())

        fx { tree().selectionModel.select(tree().root) }
        assertSame(project, selectedInTree())
        assertEquals(2, tiles().size)
        assertEquals("In folder: 2", inFolder())
    }

    /**
     * Use case: the model of the project changes - folders and media are added and removed, in the root and in the
     * selected folder. The tree, the gallery and both counts follow every change.
     */
    @Test
    fun modelChangesReachTreeGalleryAndCounts() {
        fillProject()
        val alpha = project.folderModels[0]
        selectInTree(0)

        fx { alpha.media = alpha.media + media(30, 2) }
        assertEquals(5, tiles().size)
        assertEquals("All media: 7", total())
        assertEquals("In folder: 5", inFolder())

        fx { project.folders = project.folders + folder(3, "Gamma", media(40, 1)) }
        assertEquals(listOf("Alpha", "Beta", "Gamma"), tree().root.children.map { (it.value.model as ProjectFolderModel).name })
        assertEquals("All media: 8", total())
        assertEquals("In folder: 5", inFolder())

        fx { alpha.media = alpha.media.drop(4) }
        assertEquals(1, tiles().size)
        assertEquals("All media: 4", total())
        assertEquals("In folder: 1", inFolder())
    }

    /**
     * Use case: the user chooses "New" in the menu while a folder is selected. The model is the same object but
     * empty, the tree shows only its root, the project root is selected, the gallery is empty and both counts are 0.
     */
    @Test
    fun newEmptiesEverythingAndSelectsTheRoot() {
        fillProject()
        val before = project
        selectInTree(0)
        assertEquals("In folder: 3", inFolder())

        fx { item("mniNew").fire() }

        assertSame(before, project)
        assertTrue(project.folderModels.isEmpty())
        assertTrue(tree().root.children.isEmpty())
        assertSame(project, selectedInTree())
        assertTrue(tiles().isEmpty())
        assertEquals("All media: 0", total())
        assertEquals("In folder: 0", inFolder())
    }

    /**
     * Use case: the user chooses "Exit" in the menu. The window closes without a question.
     */
    @Test
    fun exitClosesTheWindow() {
        assertTrue(window.isShowing)
        fx { item("mniExit").fire() }
        assertFalse(window.isShowing)
    }

    /**
     * Use case: the user triggers Export without a selected medium. Nothing happens, no chooser opens: the window stays
     * open and the project stays as it is.
     */
    @Test
    fun disabledEntriesDoNothing() {
        fillProject()
        fx {
            item("mniExport").fire()
            button("btnExport").fire()
        }
        assertTrue(window.isShowing)
        assertEquals(2, project.folderModels.size)
        assertEquals(2, project.mediaModels.size)
    }
}
