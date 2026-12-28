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

import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files

/**
 * Integration test of "New", "Exit" and closing the main window: without unsaved changes they discard the project
 * without asking; with unsaved changes the window asks first, and the test answers the alert on screen. The answer
 * "Yes" saves into a file the user chooses in a chooser of the system that a test cannot operate, so it is not covered.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowUnsavedChangesIT {

    private lateinit var window: MainWindow

    /**
     * Shows the main window the way the application does, with a status file of its own.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        // The project manager is a singleton; every test starts on the empty project.
        ProjectManager.reset()
        val directory = Files.createTempDirectory("hocal-window-unsaved-it")
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.show()
    }

    /** Leaves an empty project behind, because the project manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    private fun exitItem(): Button = RibbonSupport.quickAction(window.scene, "icnExit")

    private fun newItem(): Button = RibbonSupport.button(window.scene, "btnTemplate0")

    private fun mediaTypesItem(): Button = RibbonSupport.button(window.scene, "btnTemplate1")

    /**
     * Use case: the project has no unsaved changes. "New" runs without any question and starts the empty project.
     */
    @Test
    fun newWithoutChangesStartsTheEmptyProject() {
        fx { ProjectManager.projectProperty.folders = listOf(ProjectFolder(name = "Sample")) }

        fx { newItem().fire() }

        assertTrue(ProjectManager.projectProperty.folders.isEmpty())
    }

    /**
     * Use case: the project has no unsaved changes. "Exit" closes the window without any question.
     */
    @Test
    fun exitWithoutChangesClosesTheWindow() {
        fx { exitItem().fire() }

        assertFalse(window.isShowing)
    }

    /**
     * Use case: the project has no unsaved changes. The close request of the window, for instance by its close button,
     * closes it without any question.
     */
    @Test
    fun closeRequestWithoutChangesClosesTheWindow() {
        assertTrue(window.isShowing)

        fx { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }

        assertFalse(window.isShowing)
    }

    private fun answer(start: () -> Unit, type: ButtonType) {
        AlertSupport.start(start)
        AlertSupport.press(AlertSupport.shown(), type)
    }

    /**
     * Use case: the project has unsaved changes. "New" asks first; "No" discards the changes and starts the empty project.
     */
    @Test
    fun newWithChangesAnsweredNoStartsTheEmptyProject() {
        fx { ProjectManager.projectProperty.folders = listOf(ProjectFolder(name = "Sample")) }
        fx { ProjectManager.markModified() }

        answer({ newItem().fire() }, ButtonType.NO)

        assertTrue(ProjectManager.projectProperty.folders.isEmpty())
    }

    /**
     * Use case: the project has unsaved changes. "New" asks first; "Cancel" keeps the project as it is.
     */
    @Test
    fun newWithChangesAnsweredCancelKeepsTheProject() {
        fx { ProjectManager.projectProperty.folders = listOf(ProjectFolder(name = "Sample")) }
        fx { ProjectManager.markModified() }

        answer({ newItem().fire() }, ButtonType.CANCEL)

        assertEquals(1, ProjectManager.projectProperty.folders.size)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the project has unsaved changes. The template with folders asks first as well; "Cancel" creates no
     * folder and keeps the project.
     */
    @Test
    fun templateWithFoldersAnsweredCancelKeepsTheProject() {
        fx { ProjectManager.markModified() }

        answer({ mediaTypesItem().fire() }, ButtonType.CANCEL)

        assertTrue(ProjectManager.projectProperty.folders.isEmpty())
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the project has unsaved changes. "Exit" asks first; "Cancel" keeps the window open, "No" closes it.
     */
    @Test
    fun exitWithChangesAsksBeforeClosing() {
        fx { ProjectManager.markModified() }

        answer({ exitItem().fire() }, ButtonType.CANCEL)
        assertTrue(window.isShowing)

        answer({ exitItem().fire() }, ButtonType.NO)
        assertFalse(window.isShowing)
    }
}
