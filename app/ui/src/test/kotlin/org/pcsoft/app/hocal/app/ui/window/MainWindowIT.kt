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

import javafx.scene.input.Clipboard
import javafx.scene.Node
import javafx.scene.control.ContentDisplay
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.MenuItem
import javafx.scene.control.SeparatorMenuItem
import javafx.scene.control.SplitPane
import javafx.scene.control.TreeView
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.event.Event
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.FlowPane
import javafx.scene.layout.Pane
import javafx.stage.Modality
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.GalleryItem
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.nameLabel
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBarTestData.media
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.framework.panelium.chrome.MenuChromePane
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.util.Locale
import java.util.ResourceBundle

/**
 * Integration test of the main window: the window is built and shown exactly like the application does it, on the
 * headless toolkit, and its properties, its ribbon, its caption bar and its components are read from the real stage.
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
        Clipboard.getSystemClipboard().clear()
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.show()
    }

    private val project
        get() = ProjectManager.projectProperty

    private fun split(): SplitPane = window.scene.lookup("#splMain") as SplitPane

    private fun button(id: String): Button = RibbonSupport.button(window.scene, id)

    // Presses the key on the root of the scene, as the keyboard does; the accelerators of the scene see it there.
    private fun key(code: KeyCode, ctrl: Boolean = false, shift: Boolean = false) = fx {
        Event.fireEvent(window.scene.root, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, ctrl, false, false))
    }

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

    // A whole click without a drag, which makes a tile of a multiple selection the only selected one.
    private fun click(tile: GalleryItem) {
        press(tile)
        fx {
            Event.fireEvent(
                tile,
                MouseEvent(
                    MouseEvent.MOUSE_CLICKED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1, false, false, false, false,
                    false, false, false, true, false, true, null,
                ),
            )
        }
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

        fx { button("btnTemplate0").fire() }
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
        assertFalse(button("btnFileSave").isDisable)
        assertFalse(button("btnSave").isDisable)

        ProjectManagerSupport.save(directory.resolve("sample.hai"))
        assertEquals("sample - Hocal AI", window.title)
        assertEquals("sample", tree().root.value.label.get())
        assertTrue(button("btnFileSave").isDisable)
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
     * Use case: the content of the window is the chrome pane of the FXML, which carries the caption bar and the ribbon,
     * reachable through its identifier; the window is transparent so the chrome pane draws its own frame.
     */
    @Test
    fun windowContentIsTheChromePaneOfTheFxml() {
        val root = window.scene.root
        assertTrue(root is MenuChromePane)
        assertEquals("pnlRoot", root.id)
        assertFalse(root.isDisabled)
    }

    /**
     * Use case: the window opens with the tab "Start" of the ribbon selected, so its groups are shown at once, and the
     * ribbon cannot be collapsed by the user.
     */
    @Test
    fun ribbonStartsOnTheStartTabAndCannotCollapse() {
        val ribbon = RibbonSupport.ribbon(window.scene)

        assertEquals("start", ribbon.activeTab?.id)
        assertFalse(ribbon.isCollapsible)
        assertFalse(ribbon.isCollapsed)
        assertNotNull(window.scene.lookup("#btnImport"))
    }

    /**
     * Use case: the user opens the "File" tab and finds the entries of the backstage in the specified order, New, Open
     * and Save, and the two icon only actions at the bottom.
     */
    @Test
    fun backstageListsItsEntriesInOrder() {
        button("btnTemplate0")
        val backstage = RibbonSupport.backstage(window.scene)

        assertEquals(listOf("New", "Open", "Save"), backstage.items.map { it.text })
        assertEquals(2, backstage.quickActions.size)
    }

    /**
     * Use case: the user looks at the ribbon and finds the buttons of the tab "Start": Import and Export in the group
     * "Media" and Cut, Copy and Paste in the group "Clipboard" as small square buttons side by side with their icon only,
     * Select All and Select None as large buttons with the icon above the text in the group "Selection", which offers
     * nothing else.
     */
    @Test
    fun ribbonListsItsEntries() {
        val media = listOf("btnImport", "btnExport").map { button(it) }
        media.forEach {
            assertEquals(ContentDisplay.GRAPHIC_ONLY, it.contentDisplay)
            assertEquals(24.0, it.width, 1.0)
            assertEquals(24.0, it.height, 1.0)
        }
        assertEquals(media[0].parent, media[1].parent)
        assertEquals(media[0].layoutY, media[1].layoutY)
        assertTrue(media[0].layoutX < media[1].layoutX)
        val clipboard = listOf("btnCut", "btnCopy", "btnPaste").map { button(it) }
        clipboard.forEach {
            assertEquals(ContentDisplay.GRAPHIC_ONLY, it.contentDisplay)
            assertEquals(24.0, it.width, 1.0)
            assertEquals(24.0, it.height, 1.0)
            assertEquals(clipboard[0].parent, it.parent)
            assertEquals(clipboard[0].layoutY, it.layoutY)
        }
        assertEquals(clipboard.sortedBy { it.layoutX }, clipboard)
        val selection = listOf("btnSelectAll", "btnSelectNone").map { button(it) }
        assertEquals(listOf("Select All", "Select None"), selection.map { it.text })
        selection.forEach {
            assertEquals(ContentDisplay.TOP, it.contentDisplay)
            assertTrue(it.height > 2 * media[0].height, "${it.id} is no large button")
        }
        assertNull(window.scene.lookup("#btnSelectInvert"))
    }

    /**
     * Use case: every button shows its own icon, the picture of the file with that name; the buttons of one action in the
     * caption bar, in the backstage and in the ribbon carry the same icon.
     */
    @Test
    fun buttonsCarryTheirIcons() {
        mapOf(
            "btnOpen" to "open", "btnSave" to "save",
            "btnExport" to "export", "btnImport" to "import",
            "btnCut" to "cut", "btnCopy" to "copy", "btnPaste" to "paste",
        ).forEach { (id, icon) -> assertIcon(icon, button(id).graphic) }
        mapOf("btnSelectAll" to "select-all", "btnSelectNone" to "select-none").forEach { (id, icon) ->
            val view = button(id).graphic as ImageView
            assertTrue(sameImage(HocalIcons.image(icon, 32), view.image), "Wrong icon for $id")
            assertEquals(32.0, view.fitWidth)
        }
        mapOf("btnFileOpen" to "browse", "btnFileSave" to "save", "btnFileSaveAs" to "browse").forEach { (id, icon) ->
            val view = button(id).graphic as ImageView
            assertTrue(sameImage(HocalIcons.image(icon, 64), view.image), "Wrong icon for $id")
            assertEquals(64.0, view.fitWidth)
        }
    }

    /**
     * Use case: the ribbon knows no shortcuts, so the window registers them on its scene: Ctrl+O, Ctrl+S, Ctrl+Shift+S,
     * Ctrl+E, Ctrl+I, the Delete key, F2, Ctrl+A, Ctrl+X, Ctrl+C and Ctrl+V.
     */
    @Test
    fun shortcutsAreRegisteredOnTheScene() {
        assertEquals(
            setOf<KeyCombination>(
                KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN),
                KeyCodeCombination(KeyCode.E, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.I, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.DELETE),
                KeyCodeCombination(KeyCode.F2),
                KeyCodeCombination(KeyCode.A, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.X, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.C, KeyCombination.CONTROL_DOWN),
                KeyCodeCombination(KeyCode.V, KeyCombination.CONTROL_DOWN),
            ),
            window.scene.accelerators.keys,
        )
    }

    /**
     * Use case: the user presses Ctrl+A. Every tile of the shown folder is selected, as with the button "Select All".
     */
    @Test
    fun controlAShortcutSelectsAllTiles() {
        fillProject()
        val models = project.mediaModels.toList()

        key(KeyCode.A, ctrl = true)

        assertEquals(names(models[0], models[1]), selectedNames())
    }

    /**
     * Use case: the user selects a medium and presses the Delete key. The question about deleting appears, as with the
     * context menu of the tiles; cancelling it keeps the media.
     */
    @Test
    fun deleteShortcutAsksBeforeDeleting() {
        fillProject()
        press(tiles()[0])

        confirmDelete({ key(KeyCode.DELETE) }, ButtonType.CANCEL)

        assertEquals(2, project.mediaModels.size)
    }

    /**
     * Use case: the user presses Ctrl+E and the Delete key without a selected medium. Both actions are disabled, so the
     * shortcuts do nothing: no question, no chooser, the project stays as it is.
     */
    @Test
    fun shortcutsOfDisabledActionsDoNothing() {
        fillProject()

        key(KeyCode.E, ctrl = true)
        key(KeyCode.DELETE)

        assertFalse(AlertSupport.isShown())
        assertTrue(window.isShowing)
        assertEquals(2, project.mediaModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the templates, Browse of the pages "Open" and "Save", Import and the buttons of the selection can be chosen; Export
     * is shown but disabled as long as no medium is selected, and Save as long as the project has no unsaved changes, in
     * the backstage as well as Export and Save in the ribbon and the caption bar.
     */
    @Test
    fun exportAndDeleteAreDisabledWithoutSelection() {
        listOf("btnTemplate0", "btnTemplate1", "btnFileOpen", "btnFileSaveAs", "btnImport", "btnSelectAll", "btnSelectNone")
            .forEach { assertFalse(button(it).isDisable, it) }
        listOf("btnExport", "btnCut", "btnCopy", "btnPaste").forEach { assertTrue(button(it).isDisable, it) }
        assertTrue(button("btnFileSave").isDisable)
        listOf("btnOpen", "btnImport").forEach { assertFalse(button(it).isDisable, it) }
        assertTrue(button("btnExport").isDisable)
        assertTrue(button("btnSave").isDisable)
    }

    /**
     * Use case: the user selects media (here through the button "Select All"); Export is enabled in the
     * ribbon, and it is disabled again when the selection is cleared.
     */
    @Test
    fun exportIsEnabledWhileAMediumIsSelected() {
        fillProject()
        fx { button("btnSelectAll").fire() }
        assertEquals(2, selectedNames().size)
        assertFalse(button("btnExport").isDisable)
        assertFalse(button("btnExport").isDisable)

        fx { button("btnSelectNone").fire() }
        assertTrue(button("btnExport").isDisable)
        assertTrue(button("btnExport").isDisable)
    }

    /**
     * Use case: the user chooses the buttons of the selection group: "Select All" selects every tile of the shown folder
     * and frames it, "Select None" clears the selection; inside a folder "Select All" selects the tiles of that folder
     * only.
     */
    @Test
    fun selectionMenuSelectsTheTiles() {
        fillProject()
        val models = project.mediaModels.toList()

        fx { button("btnSelectAll").fire() }
        assertEquals(names(models[0], models[1]), selectedNames())

        press(tiles()[1], ctrl = true)
        assertEquals(names(models[0]), selectedNames())

        fx { button("btnSelectNone").fire() }
        assertTrue(selectedNames().isEmpty())

        selectInTree(0)
        fx { button("btnSelectAll").fire() }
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
     * Use case: the context menu of the tiles lists Edit, Rename, Export, Cut, Copy, Paste and Delete, each with its
     * icon; Edit has no function yet and is disabled, Paste is disabled as long as nothing was cut or copied, the rest is enabled.
     */
    @Test
    fun tileContextMenuListsItsEntries() {
        fillProject()
        rightClick(tiles()[0])
        val items = tileMenu().items

        val labels = listOf("Edit", "Rename...", "Export...", "-", "Cut", "Copy", "Paste", "-", "Delete")
        assertEquals(labels, items.map { label(it) })
        assertIcon("edit", items[0].graphic)
        assertIcon("rename", items[1].graphic)
        assertIcon("export", items[2].graphic)
        assertIcon("cut", items[4].graphic)
        assertIcon("copy", items[5].graphic)
        assertIcon("paste", items[6].graphic)
        assertIcon("delete", items[8].graphic)
        val disabled = listOf(0, 1, 2, 4, 5, 6, 8).map { items[it].isDisable }
        assertEquals(listOf(true, false, false, false, false, true, false), disabled)
        assertEquals(KeyCodeCombination(KeyCode.DELETE), items[8].accelerator)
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
        assertFalse(button("btnExport").isDisable)

        fx { button("btnSelectAll").fire() }
        rightClick(tiles()[1])
        assertEquals(names(models[0], models[1]), selectedNames())
        fx { menu.hide() }

        click(tiles()[0])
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
     * Use case: the selected media are deleted through the Delete key and confirmed. They leave the project and the gallery, the
     * selection is empty, the project has unsaved changes and Export is disabled again; the media of the
     * folders stay.
     */
    @Test
    fun deletingTheSelectionRemovesTheMedia() {
        fillProject()
        assertEquals(2, tiles().size)
        fx { button("btnSelectAll").fire() }

        confirmDelete({ key(KeyCode.DELETE) }, ButtonType.YES)

        assertTrue(project.mediaModels.isEmpty())
        assertEquals(3, project.folderModels[0].mediaModels.size)
        assertTrue(tiles().isEmpty())
        assertTrue(selectedNames().isEmpty())
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertTrue(button("btnExport").isDisable)
    }

    /**
     * Use case: the question names the count of the selected media; one medium and several media are told differently.
     */
    @Test
    fun deleteQuestionNamesTheCount() {
        fillProject()
        press(tiles()[0])
        val one = confirmDelete({ key(KeyCode.DELETE) }, ButtonType.CANCEL)
        fx { button("btnSelectAll").fire() }
        val two = confirmDelete({ key(KeyCode.DELETE) }, ButtonType.CANCEL)

        assertFalse(one.contains("2"))
        assertTrue(two.contains("2"))
    }

    /**
     * Use case: the user cancels the question. Nothing is deleted, the selection stays and the project is not changed.
     */
    @Test
    fun cancelledDeleteKeepsTheMedia() {
        fillProject()
        fx { button("btnSelectAll").fire() }

        confirmDelete({ key(KeyCode.DELETE) }, ButtonType.CANCEL)

        assertEquals(2, project.mediaModels.size)
        assertEquals(2, tiles().size)
        assertEquals(2, selectedNames().size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user chooses "Delete" in the context menu of the tiles. It deletes the selection, after the same
     * question, like the button of the ribbon.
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
        key(KeyCode.DELETE)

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
        fx { button("btnSelectAll").fire() }
        assertFalse(button("btnExport").isDisable)

        selectInTree(1)
        assertTrue(selectedNames().isEmpty())
        assertTrue(button("btnExport").isDisable)
    }

    /**
     * Use case: every button of the backstage, the ribbon and the caption bar has an action that reaches the view of the
     * window. The actions open dialogs of the system that a test cannot operate, so only the wiring is checked.
     */
    @Test
    fun entriesHaveAnAction() {
        listOf(
            "btnTemplate0", "btnTemplate1", "btnFileOpen", "btnFileSave", "btnFileSaveAs", "btnImport",
            "btnExport", "btnSelectAll", "btnSelectNone", "btnCut", "btnCopy", "btnPaste",
        ).forEach { assertNotNull(button(it).onAction, it) }
        listOf("btnOpen", "btnSave", "btnImport", "btnExport").forEach { assertNotNull(button(it).onAction, it) }
    }

    /** Use case: every button of the ribbon says in its tooltip what it does. */
    @Test
    fun everyButtonOfTheRibbonExplainsItself() {
        val tooltips = listOf("btnImport", "btnExport", "btnCut", "btnCopy", "btnPaste", "btnSelectAll", "btnSelectNone")
            .map { button(it).tooltip.text }

        assertEquals(
            listOf(
                "Import: Adds image and video files from your computer to the selected folder.",
                "Export: Saves copies of the selected media as files on your computer.",
                "Cut: Marks the selected media to be moved by pasting them (Ctrl+X).",
                "Copy: Marks the selected media to be copied by pasting them (Ctrl+C).",
                "Paste: Puts the cut or copied media into the selected folder (Ctrl+V).",
                "Selects all media shown in the gallery.",
                "Clears the selection.",
            ),
            tooltips,
        )
    }

    /**
     * Use case: the caption bar offers Open and Save on its left, in this order, each with the icon of its
     * action and its text as tooltip.
     */
    @Test
    fun captionBarListsItsQuickActionsInOrder() {
        val ids = listOf("btnOpen", "btnSave")
        val parent = button("btnOpen").parent as Pane
        assertEquals(ids, parent.children.filterIsInstance<Button>().map { it.id })
        assertEquals(listOf("Open", "Save"), ids.map { button(it).tooltip.text })
        assertIcon("open", button("btnOpen").graphic)
        assertIcon("save", button("btnSave").graphic)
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
        assertTrue((window.scene.lookup("#pnlBody") as BorderPane).bottom is ProjectStatusBar)
    }

    /**
     * Use case: without FFmpeg the window warns in its status bar that videos cannot be used; with it there is no
     * warning.
     */
    @Test
    fun statusBarWarnsWithoutFfmpeg() {
        val statusBar = (window.scene.lookup("#pnlBody") as BorderPane).bottom
        assertFalse(statusBar.lookup("#lblVideoWarning").isVisible)

        fx { window.videoAvailable = false }
        assertTrue(statusBar.lookup("#lblVideoWarning").isVisible)
        assertFalse(window.videoAvailable)

        fx { window.videoAvailable = true }
        assertFalse(statusBar.lookup("#lblVideoWarning").isVisible)
    }

    /**
     * Use case: the status bar warns of the missing GPU acceleration exactly when no OpenCL device was found.
     */
    @Test
    fun statusBarFollowsTheGpuAcceleration() {
        val statusBar = (window.scene.lookup("#pnlBody") as BorderPane).bottom

        assertEquals(!FilterRuntime.shared.gpuAvailable, statusBar.lookup("#lblGpuWarning").isVisible)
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
     * Use case: the user chooses "New" in the backstage while a folder is selected. The model is the same object but
     * empty, the tree shows only its root, the project root is selected, the gallery is empty and both counts are 0.
     */
    @Test
    fun newEmptiesEverythingAndSelectsTheRoot() {
        fillProject()
        val before = project
        selectInTree(0)
        assertEquals("In folder: 3", inFolder())

        fx { button("btnTemplate0").fire() }

        assertSame(before, project)
        assertTrue(project.folderModels.isEmpty())
        assertTrue(tree().root.children.isEmpty())
        assertSame(project, selectedInTree())
        assertTrue(tiles().isEmpty())
        assertEquals("All media: 0", total())
        assertEquals("In folder: 0", inFolder())
    }

    /**
     * Use case: the user chooses "Exit" in the backstage. The window closes without a question.
     */
    @Test
    fun exitClosesTheWindow() {
        assertTrue(window.isShowing)
        val exit = RibbonSupport.quickAction(window.scene, "icnExit")
        fx { exit.fire() }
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
            button("btnExport").fire()
            button("btnExport").fire()
        }
        assertTrue(window.isShowing)
        assertEquals(2, project.folderModels.size)
        assertEquals(2, project.mediaModels.size)
    }
}
