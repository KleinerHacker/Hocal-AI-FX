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

import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.nio.file.Files
import java.nio.file.Path

/** Integration test of a main window that gets what was read while the application started. */
@ExtendWith(ApplicationExtension::class)
class MainWindowRestoreIT {
    private val settings = Settings(appearance = AppearanceSettings(tileScale = 1.25))
    private val status = MainWindowStatus(bounds = WindowBounds(null, null, 1000.0, 700.0))

    private lateinit var window: MainWindow
    private lateinit var directory: Path

    /**
     * Restores and shows a main window whose files do not exist.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-window-restore-it")
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.restore(settings, status, emptyList())
        window.show()
    }

    /** Closes the window. */
    @AfterEach
    fun closeWindow() {
        fx {
            window.hide()
            ProjectManager.reset()
        }
    }

    /** Use case: the window takes what was handed over and reads none of its files again. */
    @Test
    fun restoredWindowReadsNoFile() {
        assertEquals(1000.0, window.width)
        assertEquals(700.0, window.height)
        assertEquals(1.25, AppSettings.tileScaleProperty.get())
        assertTrue(Files.notExists(directory.resolve("status.yaml")))
        assertTrue(Files.notExists(directory.resolve("settings.yaml")))
        assertTrue(Files.notExists(directory.resolve("templates")))
    }

    /** Use case: a second hand over is a programming error. */
    @Test
    fun windowIsRestoredOnlyOnce() {
        var result: Result<Unit>? = null
        fx { result = runCatching { window.restore(settings, status, emptyList()) } }

        assertTrue(result?.exceptionOrNull() is IllegalStateException)
    }
}
