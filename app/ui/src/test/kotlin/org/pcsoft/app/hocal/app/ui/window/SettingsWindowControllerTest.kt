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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.GeneralSettings
import org.pcsoft.app.hocal.app.data.ImageEditorSettings
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Path
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit

/**
 * Tests of [SettingsWindowController]: reading and taking over the settings, without the window.
 */
@ExtendWith(ApplicationExtension::class)
class SettingsWindowControllerTest {

    @TempDir
    private lateinit var directory: Path

    private val file: Path get() = directory.resolve("settings.yaml")

    /** Makes settings with one recent file those of the application. */
    @BeforeEach
    fun loadSettings() {
        onFx {
            AppSettings.load(
                file,
                Settings(
                    GeneralSettings(openRecent = listOf(directory.resolve("one.hai").toString()), maxOpenRecent = 5),
                    AppearanceSettings(tileScale = 1.25, hoverZoom = 1.5, historyRefreshSeconds = 20),
                    ImageEditorSettings(zoomStep = 0.2),
                ),
            )
        }
    }

    /**
     * Use case: the window of the settings shows the settings of the application.
     */
    @Test
    fun theSettingsOfTheApplicationAreRead() {
        onFx {
            val controller = SettingsWindowController()

            assertEquals(5, controller.maxOpenRecent)
            assertEquals(1.25, controller.tileScale)
            assertEquals(1.5, controller.hoverZoom)
            assertEquals(20, controller.historyRefreshSeconds)
            assertEquals(0.2, controller.imageEditorZoomStep)
            assertFalse(controller.noRecentFiles.get())
        }
    }

    /**
     * Use case: the user confirms the changed settings; they are written into the settings file, and the recent files are
     * cleared if the user asked for that.
     */
    @Test
    fun changedSettingsAreTakenOver() {
        onFx {
            val controller = SettingsWindowController()

            controller.apply(
                3, 1.0, 1.25, 30, 0.1, clearRecent = true,
                galleryVideoPreview = VideoPreviewMode.ALWAYS, historyVideoPreview = VideoPreviewMode.NEVER,
            )

            assertTrue(controller.noRecentFiles.get())
        }

        val stored = SettingsStore(file).load()
        assertEquals(3, stored.general.maxOpenRecent)
        assertEquals(emptyList<String>(), stored.general.openRecent)
        assertEquals(
            AppearanceSettings(1.0, 1.25, 30, VideoPreviewMode.ALWAYS, VideoPreviewMode.NEVER),
            stored.appearance,
        )
        assertEquals(ImageEditorSettings(0.1), stored.imageEditor)
    }

    // The settings are properties of the FX thread.
    private fun <T> onFx(action: () -> T): T = WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)
}
