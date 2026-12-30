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

import org.pcsoft.app.hocal.app.ui.DragSupport
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.app.ui.component.Gallery
import javafx.event.Event
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.ContextMenu
import javafx.scene.control.MenuItem
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.FlowPane
import javafx.stage.Stage
import javafx.stage.Window
import javafx.stage.WindowEvent
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.GeneralSettings
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.GalleryItem
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onImported
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.fx.model.ExportItem
import org.pcsoft.app.hocal.fx.model.ProjectManager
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
 * Integration test of the main window while a background operation runs: which button of the backstage, the ribbon, the caption bar and the context
 * menu of the tiles is disabled, and what closing the window does. The operation is started on the FX thread and the state is
 * read in the same step, so the result of the operation cannot have arrived yet; no test waits for a fixed time. The
 * choosers of the system and the pop-up of loading cannot be operated, so loading is covered by the states only.
 *
 * The window loads its bundle in the default language, so the default locale is fixed to English for the whole class.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowBusyIT {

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
     * Shows the main window with a project of one medium that has content and was saved once, then changes it, so "Save" is
     * enabled while nothing runs; the medium is selected.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-window-busy-it")
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(image("one.png")))
        projectFile = directory.resolve("project.hai")
        ProjectManagerSupport.save(projectFile)
        ProjectManager.markModified()
        // The project file is offered as a recent file, and its folder as a recent folder.
        val recent = listOf(projectFile.toString())
        SettingsStore(directory.resolve("settings.yaml")).save(Settings(GeneralSettings(recent, recent)))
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

    private fun image(name: String): Path {
        val file = directory.resolve(name)
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun button(id: String): Button = RibbonSupport.button(window.scene, id)

    private fun tile(): GalleryItem = (window.scene.lookup("#flwMedia") as FlowPane).children.filterIsInstance<GalleryItem>().first()

    private fun selectTile() = fx {
        Event.fireEvent(
            tile(),
            MouseEvent(
                MouseEvent.MOUSE_PRESSED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1, false, false, false, false,
                true, false, false, true, false, true, null,
            ),
        )
    }

    // The context menu is a window of its own while it shows; TestFX reaches it by the id of the FXML.
    private fun tileMenu(): ContextMenu = Window.getWindows().filterIsInstance<ContextMenu>().first { it.id == "mnuTile" }

    private fun showTileMenu() = fx {
        Event.fireEvent(tile(), ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null))
    }

    /** Which entries are disabled right now, by name; read on the FX thread. */
    private fun disabled(menu: List<MenuItem>): Set<String> {
        val states = mapOf(
            "new" to button("btnTemplate0").isDisable,
            "newMedia" to button("btnTemplate1").isDisable,
            "recentFile" to button("btnRecentFile0").isDisable,
            "recentFolder" to button("btnRecentFolder0").isDisable,
            "open" to button("btnFileOpen").isDisable,
            "openButton" to button("btnOpen").isDisable,
            "save" to button("btnFileSave").isDisable,
            "saveButton" to button("btnSave").isDisable,
            "saveAs" to button("btnFileSaveAs").isDisable,
            "import" to button("btnImport").isDisable,
            "importButton" to button("btnImport").isDisable,
            "export" to button("btnExport").isDisable,
            "exportButton" to button("btnExport").isDisable,
            "tileExport" to menu.first { it.id == "mniExport" }.isDisable,
            "tileDelete" to menu.first { it.id == "mniDelete" }.isDisable,
            "galleryDrop" to DragSupport.componentOf<Gallery>(window.scene, "lblEmpty").importDisabledProperty.get(),
            "treeDrop" to DragSupport.componentOf<ProjectTree>(window.scene, "treProject").importDisabledProperty.get(),
        )
        return states.filterValues { it }.keys
    }

    // Starts [operation] on the FX thread and reads the disabled entries in the same step, before its result can arrive.
    private fun disabledWhile(operation: () -> Unit): Set<String> {
        selectTile()
        showTileMenu()
        // Taken while the menu shows, before the operation starts; the entries are read from it afterwards.
        val menu = tileMenu()
        var result: Set<String> = emptySet()
        fx {
            operation()
            result = disabled(menu.items)
        }
        fx { menu.hide() }
        return result
    }

    private val replacing = setOf("new", "newMedia", "recentFile", "open", "openButton", "tileDelete")
    private val changing =
        setOf("save", "saveButton", "saveAs", "recentFolder", "import", "importButton", "galleryDrop", "treeDrop")

    /**
     * Use case: nothing runs and the project has unsaved changes and a selected medium. Every entry is enabled.
     */
    @Test
    fun nothingIsDisabledWhileIdle() {
        assertEquals(emptySet<String>(), disabledWhile {})
    }

    /**
     * Use case: a save runs. "New", "Open", "Save", "Save As", "Import" and "Delete" are disabled in the backstage, the ribbon, the caption bar
     * and the context menu of the tiles; "Export" stays enabled.
     */
    @Test
    fun savingDisablesTheChangingEntriesAndKeepsExport() {
        val disabled = disabledWhile { ProjectManager.save(directory.resolve("other.hai")) }

        assertEquals(replacing + changing, disabled)
    }

    /**
     * Use case: an import runs. The same entries are disabled as while saving and "Export" stays enabled.
     */
    @Test
    fun importingDisablesTheChangingEntriesAndKeepsExport() {
        val disabled = disabledWhile { ProjectManager.import(ProjectManager.projectProperty, listOf(image("two.png"))) }

        assertEquals(replacing + changing, disabled)
    }

    /**
     * Use case: a project file is loaded. The changing entries are disabled; "Export" is enabled by the entry itself, because
     * the pop-up of the loading blocks the whole window and needs no state per entry.
     */
    @Test
    fun loadingDisablesTheChangingEntries() {
        val disabled = disabledWhile { ProjectManager.load(projectFile) }

        assertEquals(replacing + changing, disabled)
    }

    /**
     * Use case: an export runs. "Export" itself, "New", "Open" and "Delete" are disabled, because they replace the project or
     * remove media the export reads; "Save", "Save As" and "Import" stay enabled.
     */
    @Test
    fun exportingDisablesExportAndTheEntriesThatTakeMediaAway() {
        val disabled = disabledWhile {
            val medium = ProjectManager.projectProperty.mediaModels[0]
            ProjectManager.export(listOf(ExportItem(medium, directory.resolve("exported.png"))))
        }

        assertEquals(replacing + setOf("export", "exportButton", "tileExport"), disabled)
    }

    /**
     * Use case: "Export" is disabled without a selected medium although nothing else runs, in the backstage, the ribbon and the caption bar; with
     * a selected medium it is enabled.
     */
    @Test
    fun exportIsDisabledWithoutASelection() {
        selectTile()
        assertFalse(button("btnExport").isDisable)
        assertFalse(button("btnExport").isDisable)

        fx { button("btnSelectNone").fire() }

        assertTrue(button("btnExport").isDisable)
        assertTrue(button("btnExport").isDisable)
    }

    /**
     * Use case: after the operation has ended every entry is enabled again.
     */
    @Test
    fun entriesAreEnabledAgainWhenTheOperationEnded() {
        disabledWhile { ProjectManager.save(directory.resolve("other.hai")) }
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.markModified() }

        assertEquals(emptySet<String>(), disabledWhile {})
    }

    // Starts a save with a password, which takes a while, and asks to close the window in the same step: the alert about the
    // running operation is shown, so the question is deterministic.
    private fun closeDuringSave() {
        AlertSupport.start {
            ProjectManager.save(directory.resolve("closing.hai"), "secret".toCharArray())
            window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST))
        }
    }

    private fun press(text: String) {
        val pane = AlertSupport.shown()
        AlertSupport.press(pane, pane.buttonTypes.first { it.text == text })
    }

    /**
     * Use case: the window is closed while a save runs. The user is asked; "Cancel" keeps the window open and the save
     * running to its end.
     */
    @Test
    fun cancelKeepsTheWindowOpen() {
        closeDuringSave()
        val pane = AlertSupport.shown()
        assertEquals(
            "An operation is still running. Wait for it to end and exit afterwards, or exit now and abort it?",
            pane.contentText,
        )

        AlertSupport.press(pane, ButtonType.CANCEL)

        assertTrue(window.isShowing)
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        assertEquals(directory.resolve("closing.hai"), ProjectManager.projectFile)
    }

    /**
     * Use case: the window is closed while a save runs and the user chooses "Exit now". The operation is aborted and the
     * window closes at once, with no further question.
     */
    @Test
    fun exitNowAbortsAndClosesTheWindow() {
        closeDuringSave()
        AlertSupport.shown()

        press("Exit now")

        assertFalse(window.isShowing)
        assertFalse(ProjectManager.isBusy)
    }

    /**
     * Use case: the window is closed while a save runs and the user chooses "Wait and exit". The window closes once the
     * save has ended, without a question about unsaved changes, because the save wrote them.
     */
    @Test
    fun waitClosesTheWindowAfterTheSave() {
        closeDuringSave()
        AlertSupport.shown()

        press("Wait and exit")

        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !window.isShowing }
        assertFalse(ProjectManager.isBusy)
        assertFalse(ProjectManager.hasUnsavedChanges)
        assertEquals(directory.resolve("closing.hai"), ProjectManager.projectFile)
    }

    /**
     * Use case: nothing runs. A close request behaves as before: the unsaved changes are asked about, and "No" closes.
     */
    @Test
    fun closeWithoutAnOperationAsksAboutUnsavedChanges() {
        AlertSupport.start { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        val pane = AlertSupport.shown()
        assertEquals("There are unsaved changes. Save them?", pane.contentText)

        AlertSupport.press(pane, ButtonType.NO)

        assertFalse(window.isShowing)
    }

    /**
     * Use case: thumbnails are still being created. That is no operation of the application: the status bar shows none,
     * and nothing that would make closing the window ask about a running operation is running.
     */
    @Test
    fun creatingThumbnailsIsNoRunningOperation() {
        val statusBarShowsJobs = onImported(image("two.png")) {
            assertFalse(ProjectManager.entriesWithPendingThumbnail.isEmpty())
            assertFalse(ProjectManager.isBusy)
            window.scene.lookup("#boxJobs").isVisible
        }

        assertFalse(statusBarShowsJobs)
        awaitThumbnails()
    }
}
