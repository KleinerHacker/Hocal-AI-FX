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

package org.pcsoft.app.hocal.app.startup.step

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.MainWindowStatus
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

    private fun context() = StartupContext(
        folder.resolve("status.yaml"),
        folder.resolve("settings.yaml"),
        folder.resolve("templates"),
    )

    /** Use case: the values of the settings file are at hand for the first window. */
    @Test
    fun settingsAreRead() {
        val context = context()
        val settings = Settings(appearance = AppearanceSettings(tileScale = 0.75))
        SettingsStore(context.settingsFile).save(settings)

        LoadSettingsStep().run(context)

        assertEquals(settings, context.settings)
    }

    /** Use case: the remembered state of the main window is at hand for the first window. */
    @Test
    fun statusIsRead() {
        val context = context()
        val status = MainWindowStatus(bounds = WindowBounds(10.0, 20.0, 1000.0, 700.0), maximized = true)
        StatusStore(context.statusFile).save(status)

        LoadStatusStep().run(context)

        assertEquals(status, context.status)
    }

    /**
     * Use case: the folder of the templates of the user is created if it is missing, and the built-in templates are
     * followed by those of the user.
     */
    @Test
    fun templatesAreRead() {
        val context = context()
        LoadTemplatesStep().run(context)
        assertTrue(Files.isDirectory(context.templatesDirectory))
        val builtIn = context.templates.size

        Files.writeString(context.templatesDirectory.resolve("film.yaml"), "name: Short film\nfolders: []\n")
        LoadTemplatesStep().run(context)

        assertEquals(builtIn + 1, context.templates.size)
        assertEquals("Short film", context.templates.last().name)
    }

    /** Use case: looking for the GPU also ends well on a machine without one. */
    @Test
    fun gpuIsPrepared() {
        assertDoesNotThrow { PrepareGpuStep().run(context()) }
    }
}
