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

import javafx.application.Platform
import javafx.scene.control.ButtonType
import javafx.scene.layout.FlowPane
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.DragSupport
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.GalleryItem
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Integration test of the main window and the settings: the tiles follow the settings of the file, and saving a project
 * through the window is remembered in the lists of recent files.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowSettingsIT {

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
    private lateinit var settingsFile: Path
    private lateinit var projectFile: Path

    /**
     * Shows the main window with a settings file that asks for small tiles, and a project of one medium that was saved
     * once and changed afterwards, so "Save" is enabled.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-window-settings-it")
        settingsFile = directory.resolve("settings.yaml")
        SettingsStore(settingsFile).save(Settings(appearance = AppearanceSettings(tileScale = 0.75)))
        val image = directory.resolve("one.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", image.toFile()))
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(image))
        projectFile = directory.resolve("project.hai")
        ProjectManagerSupport.save(projectFile)
        ProjectManager.markModified()
        window = MainWindow(directory.resolve("status.yaml"), settingsFile, directory.resolve("templates"))
        window.show()
    }

    /** Waits until no operation runs any more and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.reset() }
    }

    private fun <T> fx(action: () -> T): T {
        var result: Result<T>? = null
        val done = CountDownLatch(1)
        Platform.runLater {
            result = runCatching(action)
            done.countDown()
        }
        done.await()
        WaitForAsyncUtils.waitForFxEvents()
        return result!!.getOrThrow()
    }

    private fun tile(): GalleryItem =
        (window.scene.lookup("#flwMedia") as FlowPane).children.filterIsInstance<GalleryItem>().first()

    private fun save() {
        fx { RibbonSupport.button(window.scene, "btnSave").fire() }
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun stored(): Settings = SettingsStore(settingsFile).load()

    /** Use case: the tiles of the window have the size and the zoom of the settings, also after they were changed. */
    @Test
    fun tilesFollowTheSettings() {
        assertEquals(99.0, tile().prefWidth, 0.001)
        assertEquals(106.5, tile().prefHeight, 0.001)
        assertEquals(1.25, tile().hoverZoomProperty.get())

        fx { AppSettings.apply(tileScale = 1.25, hoverZoom = 1.5) }

        assertEquals(165.0, tile().prefWidth, 0.001)
        assertEquals(177.5, tile().prefHeight, 0.001)
        assertEquals(1.5, tile().hoverZoomProperty.get())
    }

    /** Use case: a successful "Save" puts the project file into both lists of recent files and into the file. */
    @Test
    fun savingRemembersTheProjectFile() {
        save()

        val expected = listOf(projectFile.toAbsolutePath().normalize().toString())
        assertEquals(expected, stored().general.openRecent)
        assertEquals(expected, stored().general.recentlySaved)
    }

    /** Use case: "Save" fails. The error is shown and no list changes. */
    @Test
    fun failedSaveRemembersNothing() {
        // The file is replaced by a folder that is not empty, so it cannot be written any more.
        Files.delete(projectFile)
        Files.createDirectory(projectFile)
        Files.writeString(projectFile.resolve("keep.txt"), "x")

        AlertSupport.start { RibbonSupport.button(window.scene, "btnSave").fire() }
        AlertSupport.press(AlertSupport.shown(), ButtonType.OK)

        assertEquals(emptyList<String>(), stored().general.openRecent)
        assertEquals(emptyList<String>(), stored().general.recentlySaved)
    }

    /**
     * Use case: the gallery of the window follows the setting of the gallery for the previews of videos, not the one of
     * the history, also after it was changed.
     */
    @Test
    fun galleryFollowsItsVideoPreviewSetting() {
        val gallery = DragSupport.componentOf<Gallery>(window.scene, "lblEmpty")
        assertEquals(VideoPreviewMode.HOVER, gallery.videoPreviewModeProperty.get())

        fx { AppSettings.apply(historyVideoPreview = VideoPreviewMode.NEVER) }
        assertEquals(VideoPreviewMode.HOVER, gallery.videoPreviewModeProperty.get())

        fx { AppSettings.apply(galleryVideoPreview = VideoPreviewMode.ALWAYS) }
        assertEquals(VideoPreviewMode.ALWAYS, gallery.videoPreviewModeProperty.get())
    }
}
