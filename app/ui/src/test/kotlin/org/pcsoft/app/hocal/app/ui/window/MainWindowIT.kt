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
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.layout.BorderPane
import javafx.scene.layout.FlowPane
import javafx.stage.Modality
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Path
import java.util.Locale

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
        window = MainWindow(java.nio.file.Files.createTempDirectory("hocal-window-it").resolve("status.properties"))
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
     * Use case: the title shows the name of the project only once the project has a file; a name written into the
     * project before that stays out of it, and the name written later follows into the title.
     */
    @Test
    fun titleShowsTheProjectNameOnlyWithAFile() {
        fx { project.info!!.name = "Sample Project" }
        assertEquals("Hocal AI", window.title)

        fx {
            window.viewModel.projectFile.unbind()
            window.viewModel.projectFile.set(Path.of("sample.hai"))
        }
        assertEquals("Sample Project - Hocal AI", window.title)

        fx { project.info!!.name = "Renamed Project" }
        assertEquals("Renamed Project - Hocal AI", window.title)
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
     * Use case: the user opens the menu bar and finds the menus "File" and "Content" with their entries in the
     * specified order: New, Open, separator, Save, Save As, separator, Exit, and Export, Import.
     */
    @Test
    fun menusListTheirEntriesInOrder() {
        val menus: List<Menu> = menuBar().menus
        assertEquals(listOf("File", "Content"), menus.map { it.text })
        assertEquals(listOf("New", "Open", "-", "Save", "Save As", "-", "Exit"), menus[0].items.map { label(it) })
        assertEquals(listOf("Export...", "Import..."), menus[1].items.map { label(it) })
    }

    /**
     * Use case: every menu entry shows its own icon, the picture of the file with that name.
     */
    @Test
    fun menuEntriesCarryTheirIcons() {
        mapOf(
            "mniNew" to "new", "mniOpen" to "open", "mniSave" to "save", "mniSaveAs" to "save-as",
            "mniExit" to "exit", "mniExport" to "export", "mniImport" to "import",
        ).forEach { (id, icon) -> assertIcon(icon, item(id).graphic) }
    }

    /**
     * Use case: the user presses a shortcut. Open, Save, Save As, Export and Import carry Ctrl+O, Ctrl+S,
     * Ctrl+Shift+S, Ctrl+E and Ctrl+I, Exit carries Alt+F4, New carries none.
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
    }

    /**
     * Use case: New, Open, Save, Save As and Exit can be chosen; Export and Import are shown but disabled, in the menu
     * as well as in the toolbar.
     */
    @Test
    fun onlyExportAndImportAreDisabled() {
        listOf("mniNew", "mniOpen", "mniSave", "mniSaveAs", "mniExit").forEach { assertFalse(item(it).isDisable, it) }
        listOf("mniExport", "mniImport").forEach { assertTrue(item(it).isDisable, it) }
        listOf("btnOpen", "btnSave", "btnSaveAs").forEach { assertFalse(button(it).isDisable, it) }
        listOf("btnExport", "btnImport").forEach { assertTrue(button(it).isDisable, it) }
    }

    /**
     * Use case: the user chooses Open, Save or Save As in the menu or in the toolbar. Every entry reaches the view of
     * the window: Open asks for the file to open, Save without a file and Save As ask for the file to save to.
     */
    @Test
    fun openSaveAndSaveAsEntriesReachTheView() {
        var opens = 0
        var saves = 0
        window.view.chooseOpenFile = {
            opens++
            null
        }
        window.view.chooseSaveFile = {
            saves++
            null
        }

        fx {
            item("mniOpen").fire()
            button("btnOpen").fire()
        }
        assertEquals(2, opens)

        fx {
            item("mniSave").fire()
            button("btnSave").fire()
            item("mniSaveAs").fire()
            button("btnSaveAs").fire()
        }
        assertEquals(4, saves)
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
        assertSame(alpha, window.viewModel.selectedFolder.get())
        assertEquals(alpha.mediaModels.map { it.name }, tiles().map { nameLabel(it).text })
        assertEquals(3, tiles().size)
        assertEquals("All media: 5", total())
        assertEquals("In folder: 3", inFolder())

        fx { tree().selectionModel.select(tree().root.children[1]) }
        assertTrue(tiles().isEmpty())
        assertEquals("In folder: 0", inFolder())

        fx { tree().selectionModel.select(tree().root) }
        assertSame(project, window.viewModel.selectedFolder.get())
        assertEquals(2, tiles().size)
        assertEquals("In folder: 2", inFolder())
    }

    /**
     * Use case: the selection is written from outside, through the view model. The tree selects the node, the
     * gallery and the status bar follow.
     */
    @Test
    fun selectionWrittenFromOutsideReachesTreeGalleryAndCount() {
        fillProject()
        val alpha = project.folderModels[0]
        fx { window.viewModel.selectedFolder.set(alpha) }
        assertSame(alpha, selectedInTree())
        assertEquals(3, tiles().size)
        assertEquals("In folder: 3", inFolder())
    }

    /**
     * Use case: the model of the project changes - folders and media are added and removed, in the root and in the
     * selected folder. The tree, the gallery and both counts follow every change.
     */
    @Test
    fun modelChangesReachTreeGalleryAndCounts() {
        fillProject()
        val alpha = project.folderModels[0]
        fx { window.viewModel.selectedFolder.set(alpha) }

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
        fx { window.viewModel.selectedFolder.set(project.folderModels[0]) }
        assertEquals("In folder: 3", inFolder())

        fx { item("mniNew").fire() }

        assertSame(before, project)
        assertTrue(project.folderModels.isEmpty())
        assertTrue(tree().root.children.isEmpty())
        assertSame(project, selectedInTree())
        assertSame(project, window.viewModel.selectedFolder.get())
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
     * Use case: the user triggers a disabled entry. Nothing happens: the window stays open and the project stays as
     * it is.
     */
    @Test
    fun disabledEntriesDoNothing() {
        fillProject()
        fx {
            listOf("mniExport", "mniImport").forEach { item(it).fire() }
            listOf("btnExport", "btnImport").forEach { button(it).fire() }
        }
        assertTrue(window.isShowing)
        assertEquals(2, project.folderModels.size)
        assertEquals(2, project.mediaModels.size)
    }
}
