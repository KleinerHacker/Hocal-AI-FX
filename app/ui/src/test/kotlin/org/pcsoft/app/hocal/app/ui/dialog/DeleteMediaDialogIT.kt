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

/** Integration test of the delete media alert of [HocalDialog], shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class DeleteMediaDialogIT {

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

    /** Shows the alert for [count] media on the FX thread, lets [act] work on its window and pane, and returns the answer. */
    private fun ask(count: Int, open: Boolean = false, act: (Stage, DialogPane) -> Unit): Boolean {
        val answer = CompletableFuture<Boolean>()
        Platform.runLater { answer.complete(HocalDialog.confirmDeleteMedia(null, count, open)) }
        WaitForAsyncUtils.waitForFxEvents()
        val window: Window = Window.getWindows().first { it.isShowing && it.scene?.root is DialogPane }
        act(window as Stage, window.scene.root as DialogPane)
        return answer.get(10, TimeUnit.SECONDS)
    }

    private fun press(pane: DialogPane, type: ButtonType) {
        Platform.runLater { (pane.lookupButton(type) as Button).fire() }
    }

    /**
     * Use case: one medium is selected. The alert names a single medium under its title, offers Yes and Cancel, shows the
     * icon `question` as its symbol and as the icon of its window, and Yes confirms.
     */
    @Test
    fun oneMediumIsNamedAndYesConfirms() {
        val answer = ask(1) { window, pane ->
            assertEquals("Delete the selected medium? This cannot be undone.", pane.contentText)
            assertEquals("Delete media", window.title)
            assertEquals(listOf(ButtonType.YES, ButtonType.CANCEL), pane.buttonTypes)
            assertTrue(pane.graphic is ImageView)
            assertEquals(1, window.icons.size)
            press(pane, ButtonType.YES)
        }
        assertTrue(answer)
    }

    /**
     * Use case: several media are selected. The alert names their number.
     */
    @Test
    fun severalMediaAreCounted() {
        val answer = ask(12) { _, pane ->
            assertEquals("Delete the 12 selected media? This cannot be undone.", pane.contentText)
            press(pane, ButtonType.YES)
        }
        assertTrue(answer)
    }

    /**
     * Use case: Cancel is the default button, so pressing Enter cannot delete by accident; Yes is not the default.
     */
    @Test
    fun cancelIsTheDefaultButton() {
        ask(2) { _, pane ->
            assertTrue((pane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton)
            assertFalse((pane.lookupButton(ButtonType.YES) as Button).isDefaultButton)
            press(pane, ButtonType.CANCEL)
        }
    }

    /**
     * Use case: the user chooses Cancel. Nothing is deleted.
     */
    @Test
    fun cancelDoesNotConfirm() {
        assertFalse(ask(2) { _, pane -> press(pane, ButtonType.CANCEL) })
    }

    /**
     * Use case: the user closes the window of the alert (ESC or the close button) without choosing. Nothing is deleted.
     */
    @Test
    fun closingTheWindowDoesNotConfirm() {
        assertFalse(ask(2) { window, _ -> Platform.runLater { window.close() } })
    }

    /**
     * Use case: a removed medium is open in an editor window. The alert says in addition that the window is closed, in
     * the singular for one medium and for several that at least one is open.
     */
    @Test
    fun anOpenMediumIsNoted() {
        ask(1, open = true) { _, pane ->
            assertEquals(
                "Delete the selected medium? This cannot be undone.\n\n" +
                    "The medium is open in an editor window, which will be closed.",
                pane.contentText,
            )
            press(pane, ButtonType.CANCEL)
        }
        ask(3, open = true) { _, pane ->
            assertEquals(
                "Delete the 3 selected media? This cannot be undone.\n\n" +
                    "At least one of the media is open in an editor window, which will be closed.",
                pane.contentText,
            )
            press(pane, ButtonType.CANCEL)
        }
    }
}
