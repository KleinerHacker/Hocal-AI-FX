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

package org.pcsoft.app.hocal.app.ui.dialog

import javafx.application.Platform
import javafx.scene.control.Button
import javafx.scene.control.DialogPane
import javafx.scene.control.Label
import javafx.scene.control.ProgressIndicator
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.StageStyle
import javafx.stage.Window
import javafx.stage.WindowEvent
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.Locale
import java.util.concurrent.Callable

/** Integration test of the busy pop-up ([BusyDialog]), shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class BusyDialogIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first pop-up is built. */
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

    private lateinit var owner: Stage
    private var popup: BusyDialog? = null

    /**
     * Shows a window the pop-up can be modal to.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        owner = stage
        stage.title = "Owner"
        stage.show()
    }

    /** Ends a pop-up a test left open. */
    @AfterEach
    fun closePopup() {
        Platform.runLater { popup?.finish() }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun show(window: Stage?, key: String): BusyDialog {
        val shown = WaitForAsyncUtils.asyncFx(Callable { HocalDialog.showBusy(window, key) }).get()
        WaitForAsyncUtils.waitForFxEvents()
        popup = shown
        return shown
    }

    private fun window(): Window = Window.getWindows().first { it.isShowing && it.scene?.root is DialogPane }

    private fun pane(): DialogPane = window().scene.root as DialogPane

    private fun fx(action: () -> Unit) {
        Platform.runLater(action)
        WaitForAsyncUtils.waitForFxEvents()
    }

    /**
     * Use case: the pop-up that blocks the window while a project is loaded shows an endless progress indicator and the
     * text of the bundle, has no button and no title bar, and is modal to the window it belongs to.
     */
    @Test
    fun showsIndicatorAndTextWithoutButtons() {
        val dialog = show(owner, "dialog.busy.loading")

        val pane = pane()
        assertEquals("Loading the project...", (pane.lookup("#lblMessage") as Label).text)
        val indicator = pane.lookup(".progress-indicator") as ProgressIndicator
        assertTrue(indicator.isIndeterminate)
        assertTrue(pane.buttonTypes.isEmpty())
        assertEquals(StageStyle.UNDECORATED, (window() as Stage).style)
        assertEquals(Modality.WINDOW_MODAL, dialog.modality)
        assertSame(owner, dialog.owner)
    }

    /**
     * Use case: the pop-up is exactly as high as its content, with the border of the content as its lower edge; no room of
     * an empty button bar stretches it down below the border.
     */
    @Test
    fun hasNoRoomBelowTheContent() {
        show(owner, "dialog.busy.loading")

        val pane = pane()
        val bottom = pane.content.localToScene(pane.content.boundsInLocal).maxY
        assertEquals(pane.height, bottom, 1.0)
    }

    /**
     * Use case: the pop-up that waits before the window closes shows its own text.
     */
    @Test
    fun showsTheTextOfTheGivenKey() {
        show(owner, "dialog.busy.closing")

        assertEquals("Waiting for the running operation to end...", (pane().lookup("#lblMessage") as Label).text)
    }

    /**
     * Use case: without an owner the pop-up is modal to the whole application.
     */
    @Test
    fun withoutOwnerItIsApplicationModal() {
        val dialog = show(null, "dialog.busy.loading")

        assertEquals(Modality.APPLICATION_MODAL, dialog.modality)
        assertNull(dialog.owner)
    }

    /**
     * Use case: the user cannot close the pop-up - neither with ESC or Enter nor with a close request of the window, for
     * instance Alt+F4 - and cannot press anything in it.
     */
    @Test
    fun theUserCannotCloseIt() {
        show(owner, "dialog.busy.loading")
        val window = window()

        fx { pane().fireEvent(KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false)) }
        fx { pane().fireEvent(KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false)) }
        fx { window.fireEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST)) }

        assertTrue(window.isShowing)
        assertTrue(pane().lookupAll(".button").none { it is Button })
    }

    /**
     * Use case: the program ends the pop-up with [BusyDialog.finish]; it closes, and ending it twice does no harm.
     */
    @Test
    fun finishClosesIt() {
        val dialog = show(owner, "dialog.busy.loading")
        val window = window()

        fx { dialog.finish() }
        assertFalse(window.isShowing)

        fx { dialog.finish() }
        assertFalse(window.isShowing)
    }
}
