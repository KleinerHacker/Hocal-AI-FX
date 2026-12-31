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
import javafx.scene.control.ButtonType
import javafx.scene.control.DialogPane
import javafx.scene.image.ImageView
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Integration test of the alert of [HocalDialog] that asks what happens with the open edits. */
@ExtendWith(ApplicationExtension::class)
class PendingEditsDialogIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first alert is built. */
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

    /** Provides the toolkit; the alert opens its own window. */
    @Start
    fun start(stage: Stage) {
    }

    /** Shows the alert on the FX thread, lets [act] work on its window and pane, and returns the answer. */
    private fun ask(act: (Stage, DialogPane) -> Unit): PendingEditsChoice {
        val answer = CompletableFuture<PendingEditsChoice>()
        Platform.runLater { answer.complete(HocalDialog.confirmPendingEdits(null)) }
        WaitForAsyncUtils.waitForFxEvents()
        val window: Window = Window.getWindows().first { it.isShowing && it.scene?.root is DialogPane }
        act(window as Stage, window.scene.root as DialogPane)
        return answer.get(10, TimeUnit.SECONDS)
    }

    private fun button(pane: DialogPane, text: String): Button =
        pane.buttonTypes.first { it.text == text }.let { pane.lookupButton(it) as Button }

    private fun press(button: Button) {
        Platform.runLater { button.fire() }
    }

    /**
     * Use case: the alert shows its title, the question, the question icon and the buttons "Wait" (the default),
     * "Discard" and Cancel; the answer "Wait" is [PendingEditsChoice.WAIT].
     */
    @Test
    fun waitIsTheDefaultAnswer() {
        val choice = ask { stage, pane ->
            assertEquals("Open edits", stage.title)
            assertEquals(
                "Images are still being edited. Wait until the edits are stored, or discard them and continue?",
                pane.contentText,
            )
            assertTrue(pane.graphic is ImageView)
            assertEquals(listOf("Wait", "Discard", ButtonType.CANCEL.text), pane.buttonTypes.map { it.text })
            assertTrue(button(pane, "Wait").isDefaultButton)
            assertFalse(button(pane, "Discard").isDefaultButton)
            assertFalse(button(pane, ButtonType.CANCEL.text).isDefaultButton)
            press(button(pane, "Wait"))
        }

        assertEquals(PendingEditsChoice.WAIT, choice)
    }

    /** Use case: "Discard" answers [PendingEditsChoice.DISCARD]. */
    @Test
    fun discardIsAnswered() {
        val choice = ask { _, pane -> press(button(pane, "Discard")) }

        assertEquals(PendingEditsChoice.DISCARD, choice)
    }

    /** Use case: Cancel answers [PendingEditsChoice.CANCEL]. */
    @Test
    fun cancelIsAnswered() {
        val choice = ask { _, pane -> press(button(pane, ButtonType.CANCEL.text)) }

        assertEquals(PendingEditsChoice.CANCEL, choice)
    }

    /** Use case: the close button of the window answers like Cancel. */
    @Test
    fun closingTheWindowIsCancel() {
        val choice = ask { stage, _ -> Platform.runLater { stage.close() } }

        assertEquals(PendingEditsChoice.CANCEL, choice)
    }
}
