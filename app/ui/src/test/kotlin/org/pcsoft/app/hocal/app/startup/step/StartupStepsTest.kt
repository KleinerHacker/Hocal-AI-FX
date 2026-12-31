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

package org.pcsoft.app.hocal.app.startup.step

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.startup.StartupContext
import java.nio.file.Files
import java.nio.file.Path

/** Tests of the jobs of the start, each with files in a temporary folder. */
class StartupStepsTest {

    @TempDir
    lateinit var folder: Path

    /** Use case: the values of the settings file are at hand for the first window. */
    @Test
    fun settingsAreRead() {
        val file = folder.resolve("settings.yaml")
        val settings = Settings(appearance = AppearanceSettings(tileScale = 0.75))
        SettingsStore(file).save(settings)
        val context = StartupContext()

        LoadSettingsStep(file).run(context)

        assertEquals(settings, context.get<Settings>())
    }

    /** Use case: the remembered state of the main window is at hand for the first window. */
    @Test
    fun statusIsRead() {
        val file = folder.resolve("status.yaml")
        val status = MainWindowStatus(bounds = WindowBounds(10.0, 20.0, 1000.0, 700.0), maximized = true)
        StatusStore(file).save(status)
        val context = StartupContext()

        LoadStatusStep(file).run(context)

        assertEquals(status, context.get<MainWindowStatus>())
    }

    /**
     * Use case: the folder of the templates of the user is created if it is missing, and the built-in templates are
     * followed by those of the user.
     */
    @Test
    fun templatesAreRead() {
        val directory = folder.resolve("templates")
        val first = StartupContext()
        LoadTemplatesStep(directory).run(first)
        assertTrue(Files.isDirectory(directory))
        val builtIn = first.get<List<ProjectTemplate>>().size

        Files.writeString(directory.resolve("film.yaml"), "name: Short film\nfolders: []\n")
        val second = StartupContext()
        LoadTemplatesStep(directory).run(second)

        val templates = second.get<List<ProjectTemplate>>()
        assertEquals(builtIn + 1, templates.size)
        assertEquals("Short film", templates.last().name)
    }

    /** Use case: without a file of their own, the steps work with those of the application folder. */
    @Test
    fun stepsReadTheFilesOfTheApplication() {
        val home = System.getProperty("user.home")
        System.setProperty("user.home", folder.toString())
        try {
            val settings = Settings(appearance = AppearanceSettings(tileScale = 0.75))
            SettingsStore(AppHome.settingsFile).save(settings)
            val status = MainWindowStatus(maximized = true)
            StatusStore(AppHome.statusFile).save(status)
            val context = StartupContext()

            listOf(LoadSettingsStep(), LoadStatusStep(), LoadTemplatesStep()).forEach { it.run(context) }

            assertEquals(settings, context.get<Settings>())
            assertEquals(status, context.get<MainWindowStatus>())
            assertTrue(Files.isDirectory(AppHome.templatesDirectory))
        } finally {
            System.setProperty("user.home", home)
        }
    }

    /** Use case: looking for the GPU also ends well on a machine without one. */
    @Test
    fun gpuIsPrepared() {
        assertDoesNotThrow { PrepareGpuStep().run(StartupContext()) }
    }
}
