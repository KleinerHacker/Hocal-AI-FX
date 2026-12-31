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

package org.pcsoft.app.hocal.app

import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.window.MainWindow
import org.pcsoft.app.hocal.app.ui.window.SplashWindow
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/** Integration test of the start of the application, with a home directory of its own. */
@ExtendWith(ApplicationExtension::class)
class HocalApplicationIT {
    private lateinit var home: Path
    private var previousHome: String = System.getProperty("user.home")

    /**
     * Starts the toolkit; the windows are stages of the application itself.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
    }

    /** Nothing of the home directory of the user is read or written. */
    @BeforeEach
    fun useOwnHome() {
        fx { ProjectManager.reset() }
        previousHome = System.getProperty("user.home")
        home = Files.createTempDirectory("hocal-start-it")
        System.setProperty("user.home", home.toString())
    }

    /** Closes the windows and gives the home directory back. */
    @AfterEach
    fun closeWindows() {
        fx {
            Window.getWindows().toList().forEach { it.hide() }
            ProjectManager.reset()
        }
        System.setProperty("user.home", previousHome)
    }

    // The list of the windows belongs to the FX thread.
    private fun shown(type: Class<out Window>): Boolean {
        var result = false
        fx { result = Window.getWindows().any { type.isInstance(it) && it.isShowing } }
        return result
    }

    private fun splashShown() = shown(SplashWindow::class.java)

    private fun mainShown() = shown(MainWindow::class.java)

    /**
     * Use case: the application starts. The splash is shown first; after every job is done the main window opens, the
     * splash closes and the files of the application exist.
     */
    @Test
    fun splashHandsOverToTheMainWindow() {
        fx { HocalApplication().start(Stage()) }
        assertTrue(splashShown())

        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { mainShown() && !splashShown() }

        val data = home.resolve(".hocal-ai")
        assertTrue(Files.exists(data.resolve("settings.yaml")))
        assertTrue(Files.exists(data.resolve("status.yaml")))
        assertTrue(Files.isDirectory(data.resolve("templates")))
    }
}
