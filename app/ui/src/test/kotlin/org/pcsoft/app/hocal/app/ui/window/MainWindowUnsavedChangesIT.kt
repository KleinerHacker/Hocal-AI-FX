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

import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.UnsavedChoice
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * Integration test of the question about unsaved changes, which "New", "Open" and every way of closing the main window
 * ask before they discard the project. The alert, the file choosers and the password choice are replaced by handlers
 * of the test; everything else is the real window, project manager and project file.
 *
 * The window loads its bundle in the default language, so the default locale is fixed to English for the whole class
 * and restored afterwards.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowUnsavedChangesIT {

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

    /** Directory of the test, deleted afterwards; holds the project file. */
    @TempDir
    lateinit var directory: Path

    private var questions = 0

    private var openChoices = 0

    private val errors = mutableListOf<String>()

    /**
     * Shows the main window the way the application does, with a status file of its own; the question about unsaved
     * changes is answered "cancel" and counted, the file chooser of "Open" cancels and is counted.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        // The project manager is a singleton; every test starts on the empty project.
        ProjectManager.reset()
        window = MainWindow(Files.createTempDirectory("hocal-window-unsaved-it").resolve("status.properties"))
        window.view.confirmUnsavedChanges = {
            questions++
            UnsavedChoice.CANCEL
        }
        window.view.chooseOpenFile = {
            openChoices++
            null
        }
        window.view.showError = { errors += it }
        window.show()
    }

    /** Leaves an empty project behind, because the project manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    private fun answer(choice: UnsavedChoice) {
        window.view.confirmUnsavedChanges = {
            questions++
            choice
        }
    }

    private fun exitItem(): MenuItem =
        (window.scene.lookup("#mnuMain") as MenuBar).menus.flatMap { it.items }.first { it.id == "mniExit" }

    /** Gives the project a name and a file, saves it there and then marks it as changed. */
    private fun holdFileAndChange(): Path {
        val file = directory.resolve("held.hai")
        fx {
            ProjectManager.projectProperty.info!!.name = "Saved"
            ProjectManager.save(file)
            ProjectManager.projectProperty.info!!.name = "Changed"
            ProjectManager.markModified()
        }
        return file
    }

    private fun savedName(file: Path): String {
        var name = ""
        fx {
            val before = ProjectManager.projectProperty.info!!.name
            ProjectManager.load(file)
            name = ProjectManager.projectProperty.info!!.name!!
            ProjectManager.projectProperty.info!!.name = before
            ProjectManager.markModified()
        }
        return name
    }

    /**
     * Use case: the project has no unsaved changes. "New" runs without any question and starts the empty project.
     */
    @Test
    fun newWithoutChangesAsksNothing() {
        fx { ProjectManager.projectProperty.info!!.name = "Sample" }

        fx { window.view.newProject() }

        assertEquals(0, questions)
        assertTrue(ProjectManager.projectProperty.info!!.name.isNullOrEmpty())
    }

    /**
     * Use case: the project has unsaved changes and the user cancels the question. "New" does nothing: the project
     * and its changes stay.
     */
    @Test
    fun newCancelledKeepsTheProject() {
        fx { ProjectManager.projectProperty.info!!.name = "Sample" }
        fx { ProjectManager.markModified() }

        fx { window.view.newProject() }

        assertEquals(1, questions)
        assertEquals("Sample", ProjectManager.projectProperty.info!!.name)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user answers "No" (discard). "New" runs without saving: the file keeps what it held before the
     * changes, the project is empty and clean.
     */
    @Test
    fun newDiscardingStartsTheEmptyProjectWithoutSaving() {
        val file = holdFileAndChange()
        answer(UnsavedChoice.DISCARD)

        fx { window.view.newProject() }

        assertEquals(1, questions)
        assertTrue(ProjectManager.projectProperty.info!!.name.isNullOrEmpty())
        assertFalse(ProjectManager.hasUnsavedChanges)
        assertEquals("Saved", savedName(file))
    }

    /**
     * Use case: the user answers "Yes" (save). The changes are written into the held file first, then "New" runs.
     */
    @Test
    fun newSavingWritesFirstThenStartsTheEmptyProject() {
        val file = holdFileAndChange()
        answer(UnsavedChoice.SAVE)

        fx { window.view.newProject() }

        assertTrue(ProjectManager.projectProperty.info!!.name.isNullOrEmpty())
        assertFalse(ProjectManager.hasUnsavedChanges)
        assertEquals("Changed", savedName(file))
    }

    /**
     * Use case: the user answers "Yes", but the project has no file and the user cancels the file chooser. Nothing is
     * saved and "New" does not run, so the changes are not lost.
     */
    @Test
    fun newSavingWithoutFileAndCancelledChooserKeepsTheProject() {
        fx { ProjectManager.projectProperty.info!!.name = "Sample" }
        fx { ProjectManager.markModified() }
        answer(UnsavedChoice.SAVE)
        window.view.chooseSaveFile = { null }

        fx { window.view.newProject() }

        assertEquals("Sample", ProjectManager.projectProperty.info!!.name)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user answers "Yes" and the saving fails (the folder does not exist). The error is shown, "New" does
     * not run and the changes stay.
     */
    @Test
    fun newSavingThatFailsKeepsTheProject() {
        fx { ProjectManager.projectProperty.info!!.name = "Sample" }
        fx { ProjectManager.markModified() }
        answer(UnsavedChoice.SAVE)
        window.view.chooseSaveFile = { directory.resolve("missing").resolve("target.hai") }
        window.view.choosePassword = { PasswordChoice.Unprotected }

        fx { window.view.newProject() }

        assertEquals(1, errors.size)
        assertEquals("Sample", ProjectManager.projectProperty.info!!.name)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: "Open" with unsaved changes asks first; on "Cancel" it does not even show the file chooser.
     */
    @Test
    fun openCancelledAtTheQuestionShowsNoFileChooser() {
        fx { ProjectManager.markModified() }

        fx { window.view.open() }

        assertEquals(1, questions)
        assertEquals(0, openChoices)
    }

    /**
     * Use case: "Open" with unsaved changes and the answer "No" goes on to the file chooser; without unsaved changes
     * it shows the file chooser without any question.
     */
    @Test
    fun openAsksOnlyWhileTheProjectIsUnsaved() {
        fx { ProjectManager.markModified() }
        answer(UnsavedChoice.DISCARD)
        fx { window.view.open() }
        assertEquals(1, questions)
        assertEquals(1, openChoices)

        fx { ProjectManager.reset() }
        fx { window.view.open() }
        assertEquals(1, questions)
        assertEquals(2, openChoices)
    }

    /**
     * Use case: the user chooses "Exit" with unsaved changes and cancels the question. The window stays open.
     */
    @Test
    fun exitCancelledKeepsTheWindowOpen() {
        fx { ProjectManager.markModified() }

        fx { exitItem().fire() }

        assertEquals(1, questions)
        assertTrue(window.isShowing)
    }

    /**
     * Use case: the user presses the close button or Alt+F4 with unsaved changes and cancels the question. Both end in
     * the close request of the window, which is consumed; the window stays open.
     */
    @Test
    fun closeRequestCancelledKeepsTheWindowOpen() {
        fx { ProjectManager.markModified() }

        fx { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }

        assertEquals(1, questions)
        assertTrue(window.isShowing)
    }

    /**
     * Use case: "Exit" with unsaved changes and the answer "No" closes the window without saving.
     */
    @Test
    fun exitDiscardingClosesTheWindow() {
        val file = holdFileAndChange()
        answer(UnsavedChoice.DISCARD)

        fx { exitItem().fire() }

        assertFalse(window.isShowing)
        assertEquals("Saved", savedName(file))
    }

    /**
     * Use case: closing with unsaved changes and the answer "Yes" saves into the held file and then closes the window.
     */
    @Test
    fun closeRequestSavingWritesThenClosesTheWindow() {
        val file = holdFileAndChange()
        answer(UnsavedChoice.SAVE)

        fx { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }

        assertFalse(window.isShowing)
        assertEquals("Changed", savedName(file))
    }

    /**
     * Use case: closing with unsaved changes and the answer "Yes", but the project has no file and the user cancels the
     * file chooser. The window stays open.
     */
    @Test
    fun closeSavingWithoutFileAndCancelledChooserKeepsTheWindowOpen() {
        fx { ProjectManager.markModified() }
        answer(UnsavedChoice.SAVE)
        window.view.chooseSaveFile = { null }

        fx { exitItem().fire() }

        assertTrue(window.isShowing)
    }

    /**
     * Use case: closing with unsaved changes and the answer "Yes", but the saving fails. The error is shown and the
     * window stays open.
     */
    @Test
    fun closeSavingThatFailsKeepsTheWindowOpen() {
        fx { ProjectManager.markModified() }
        answer(UnsavedChoice.SAVE)
        window.view.chooseSaveFile = { directory.resolve("missing").resolve("target.hai") }
        window.view.choosePassword = { PasswordChoice.Unprotected }

        fx { exitItem().fire() }

        assertEquals(1, errors.size)
        assertTrue(window.isShowing)
    }

    /**
     * Use case: without unsaved changes "Exit" and the close request close the window without any question.
     */
    @Test
    fun closeWithoutChangesAsksNothing() {
        fx { exitItem().fire() }

        assertEquals(0, questions)
        assertFalse(window.isShowing)
    }
}
