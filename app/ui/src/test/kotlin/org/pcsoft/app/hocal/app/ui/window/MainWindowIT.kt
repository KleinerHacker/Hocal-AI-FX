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

import javafx.scene.layout.BorderPane
import javafx.stage.Modality
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.HocalIcons
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Integration test of the main window: the window is built and shown exactly like the application does it, on the
 * headless toolkit, and its properties are read from the real stage.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowIT {

    private lateinit var window: MainWindow

    /**
     * Shows the main window, as the application does at its start.
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        window = MainWindow()
        window.show()
    }

    /**
     * Use case: the user starts the application. The window is open and carries the title `Hocal AI`, taken from
     * the message bundle.
     */
    @Test
    fun windowIsShownWithTitle() {
        assertTrue(window.isShowing)
        assertEquals("Hocal AI", window.title)
    }

    /**
     * Use case: the window opens in the size fixed for it, 1280 x 800, and cannot be dragged smaller than
     * 900 x 600.
     */
    @Test
    fun windowHasSizeAndMinimumSize() {
        assertEquals(1280.0, window.width)
        assertEquals(800.0, window.height)
        assertEquals(900.0, window.minWidth)
        assertEquals(600.0, window.minHeight)
    }

    /**
     * Use case: the window can be resized and does not block any other window, so it is not modal.
     */
    @Test
    fun windowIsResizableAndNotModal() {
        assertTrue(window.isResizable)
        assertEquals(Modality.NONE, window.modality)
    }

    /**
     * Use case: the window shows the application icon; every size that exists as a file is handed to the window
     * system, so it can choose the one it needs.
     */
    @Test
    fun windowCarriesApplicationIcons() {
        assertEquals(HocalIcons.appSizes.size, window.icons.size)
        assertEquals(HocalIcons.appSizes.map { it.toDouble() }, window.icons.map { it.width })
    }

    /**
     * Use case: the content of the window is the empty border pane of the FXML, reachable through its identifier.
     */
    @Test
    fun windowContentIsTheBorderPaneOfTheFxml() {
        val root = window.scene.root
        assertTrue(root is BorderPane)
        assertEquals("pnlRoot", root.id)
        assertFalse(root.isDisabled)
    }
}
