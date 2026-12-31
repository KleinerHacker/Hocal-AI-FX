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
import javafx.scene.control.SplitPane
import javafx.stage.Screen
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.MainWindowDividers
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.testfx.api.FxToolkit
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.CountDownLatch

/**
 * Integration test of the remembered state of the main window: the window is built and shown on the headless toolkit
 * with a status file of its own, and size, position, maximized state and divider are checked on the real stage, in both
 * directions - from the file to the window when it opens, from the window to the file when it closes.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowStatusIT {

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

    private val folder: Path = Files.createTempDirectory("hocal-status-it")
    private val file: Path = folder.resolve("status.yaml")
    private var window: MainWindow? = null

    /** Closes a window the test left open, so the next test starts on its own. */
    @AfterEach
    fun closeWindow() {
        fx { window?.close() }
        window = null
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

    private fun open(): MainWindow = fx {
        // The project manager is a singleton; every test starts on the empty project.
        ProjectManager.reset()
        MainWindow(file, folder.resolve("settings.yaml"), folder.resolve("templates")).also {
            it.show()
            window = it
        }
    }

    private fun splitter(window: MainWindow): SplitPane = window.scene.lookup("#splMain") as SplitPane

    private fun stored(): MainWindowStatus = StatusStore(file).load()

    private fun status(
        x: Double,
        y: Double,
        width: Double,
        height: Double,
        maximized: Boolean,
        divider: Double,
    ) = MainWindowStatus(WindowBounds(x, y, width, height), maximized, MainWindowDividers(divider))

    /**
     * Without a status file the window has the former fixed values: 1280 x 800 (within the screen), not maximized, the
     * divider at one quarter; the file exists afterwards and holds the defaults.
     */
    @Test
    fun withoutAFileTheDefaultsApplyAndTheFileIsCreated() {
        val window = open()
        val screen = Screen.getPrimary().visualBounds
        assertEquals(minOf(1280.0, screen.width), window.width)
        assertEquals(minOf(800.0, screen.height), window.height)
        assertFalse(window.isMaximized)
        assertEquals(0.25, splitter(window).dividerPositions[0], 0.02)
        assertEquals(MainWindowStatus.DEFAULT, stored())
    }

    /** Size, position and divider of the file are the ones of the real stage and the real split pane. */
    @Test
    fun valuesOfTheFileReachTheStage() {
        StatusStore(file).save(status(30.0, 40.0, 1000.0, 700.0, false, 0.4))
        val window = open()
        assertEquals(30.0, window.x)
        assertEquals(40.0, window.y)
        assertEquals(1000.0, window.width)
        assertEquals(700.0, window.height)
        assertFalse(window.isMaximized)
        assertEquals(0.4, splitter(window).dividerPositions[0], 0.02)
    }

    /** The maximized state of the file reaches the stage. */
    @Test
    fun maximizedStateOfTheFileReachesTheStage() {
        StatusStore(file).save(status(30.0, 40.0, 1000.0, 700.0, true, 0.25))
        assertTrue(open().isMaximized)
    }

    /** A position that lies on no screen is not used: the window is centered on the screen instead. */
    @Test
    fun positionOutsideAllScreensCentersTheWindow() {
        StatusStore(file).save(status(99999.0, 99999.0, 1000.0, 700.0, false, 0.25))
        val window = open()
        val screen = Screen.getPrimary().visualBounds
        assertTrue(window.x < screen.maxX && window.y < screen.maxY)
        assertTrue(window.x + window.width > screen.minX)
    }

    /** A size that is too small is raised to the minimum of the window. */
    @Test
    fun tooSmallSizeInTheFileIsRaisedToTheMinimum() {
        file.toFile().writeText("mainWindow:\n  bounds:\n    width: 100\n    height: 100\n")
        val window = open()
        assertEquals(MainWindowStatus.MIN_WIDTH, window.width)
        assertEquals(MainWindowStatus.MIN_HEIGHT, window.height)
    }

    /**
     * What the user changes - move, resize, drag the divider - stands in the file only after the window is closed; while
     * it is open nothing is written.
     */
    @Test
    fun changesAreWrittenWhenTheWindowIsClosed() {
        StatusStore(file).save(status(30.0, 40.0, 1000.0, 700.0, false, 0.25))
        val window = open()
        fx {
            window.x = 50.0
            window.y = 60.0
            window.width = 1100.0
            window.height = 750.0
        }
        // The divider is dragged once the window has its new size: resizing moves it, as the tree keeps its width.
        fx { splitter(window).setDividerPositions(0.35) }
        assertEquals(status(30.0, 40.0, 1000.0, 700.0, false, 0.25), stored())

        fx { window.close() }
        val written = stored()
        assertEquals(50.0, written.bounds.x)
        assertEquals(60.0, written.bounds.y)
        assertEquals(1100.0, written.bounds.width)
        assertEquals(750.0, written.bounds.height)
        assertEquals(0.35, written.dividers.treeGallery, 0.02)
        assertFalse(written.maximized)
    }

    /** Closing through the "Exit" button of the backstage writes the state as well. */
    @Test
    fun exitWritesTheState() {
        StatusStore(file).save(status(30.0, 40.0, 1000.0, 700.0, false, 0.25))
        val window = open()
        fx {
            window.width = 1234.0
            RibbonSupport.quickAction(window.scene, "icnExit").fire()
        }
        assertEquals(1234.0, stored().bounds.width)
    }

    /** Maximizing keeps the normal size in the file and stores the maximized state. */
    @Test
    fun maximizedWindowKeepsItsNormalBounds() {
        StatusStore(file).save(status(30.0, 40.0, 1000.0, 700.0, false, 0.25))
        val window = open()
        fx { window.isMaximized = true }
        fx { window.close() }
        val written = stored()
        assertTrue(written.maximized)
        assertEquals(1000.0, written.bounds.width)
        assertEquals(700.0, written.bounds.height)
    }

    /** A window that was opened with a file of values and closed untouched writes the same values back. */
    @Test
    fun untouchedWindowWritesTheSameValues() {
        val status = status(30.0, 40.0, 1000.0, 700.0, false, 0.3)
        StatusStore(file).save(status)
        val window = open()
        fx { window.close() }
        val written = stored()
        assertEquals(status.copy(dividers = written.dividers), written)
        assertEquals(0.3, written.dividers.treeGallery, 0.02)
    }

    /** Releases the toolkit resources of the test framework. */
    @AfterEach
    fun cleanUp() {
        FxToolkit.cleanupStages()
    }
}
