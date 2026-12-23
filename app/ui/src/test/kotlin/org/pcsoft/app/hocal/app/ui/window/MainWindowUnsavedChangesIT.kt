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
import org.junit.jupiter.api.AfterEach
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
 * Integration test of "New", "Exit" and closing the main window for a project WITHOUT unsaved changes, which discard
 * the project without asking. The question about unsaved changes is a real alert of the system that a test cannot
 * answer, so the cases with unsaved changes are not covered here; they follow the rule of `confirmDiscard`.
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
        window = MainWindow(Files.createTempDirectory("hocal-window-unsaved-it").resolve("status.properties"))
        window.show()
    }

    /** Leaves an empty project behind, because the project manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    private fun exitItem(): MenuItem =
        (window.scene.lookup("#mnuMain") as MenuBar).menus.flatMap { it.items }.first { it.id == "mniExit" }

    /**
     * Use case: the project has no unsaved changes. "New" runs without any question and starts the empty project.
     */
    @Test
    fun newWithoutChangesStartsTheEmptyProject() {
        fx { ProjectManager.projectProperty.folders = listOf(ProjectFolder(name = "Sample")) }

        fx { window.view.newProject() }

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
}
