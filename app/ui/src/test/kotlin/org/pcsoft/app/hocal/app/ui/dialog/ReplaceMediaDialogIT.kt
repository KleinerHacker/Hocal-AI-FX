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
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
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

/** Integration test of the second question before media are replaced of [HocalDialog], shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class ReplaceMediaDialogIT {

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

    // Shows the alert on the FX thread, lets [act] work on its window and pane, and returns the answer.
    private fun ask(count: Int = 3, open: Boolean = false, act: (Stage, DialogPane) -> Unit): Boolean {
        val answer = CompletableFuture<Result<Boolean>>()
        Platform.runLater { answer.complete(runCatching { HocalDialog.confirmReplaceMedia(null, count, open) }) }
        WaitForAsyncUtils.waitForFxEvents()
        val window: Window = Window.getWindows().first { it.isShowing && it.scene?.root is DialogPane }
        act(window as Stage, window.scene.root as DialogPane)
        return answer.get(10, TimeUnit.SECONDS).getOrThrow()
    }

    private fun press(pane: DialogPane, type: ButtonType) {
        Platform.runLater { (pane.lookupButton(type) as Button).fire() }
    }

    /**
     * Use case: the alert says what is deleted, offers Yes and Cancel, and Yes confirms.
     */
    @Test
    fun yesConfirms() {
        val answer = ask { window, pane ->
            assertEquals("Replace media", window.title)
            assertEquals(
                "Replace the media with the same names? They are deleted with all their versions. This cannot be undone.\nMedia: 3",
                pane.contentText,
            )
            assertEquals(listOf(ButtonType.YES, ButtonType.CANCEL), pane.buttonTypes)
            press(pane, ButtonType.YES)
        }
        assertTrue(answer)
    }

    /**
     * Use case: Cancel is the default button, and it as well as closing the window does not confirm.
     */
    @Test
    fun cancelIsTheDefaultAndDoesNotConfirm() {
        val cancelled = ask { _, pane ->
            assertTrue((pane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton)
            press(pane, ButtonType.CANCEL)
        }
        assertEquals(false, cancelled)
        assertEquals(false, ask { window, _ -> Platform.runLater { window.close() } })
    }

    /**
     * Use case: a replaced medium is open in an editor window. The alert says in addition that the window is closed, in
     * the singular for one medium and for several that at least one is open.
     */
    @Test
    fun anOpenMediumIsNoted() {
        ask(count = 1, open = true) { _, pane ->
            assertTrue(pane.contentText.endsWith("\n\nThe medium is open in an editor window, which will be closed."))
            press(pane, ButtonType.CANCEL)
        }
        ask(open = true) { _, pane ->
            assertTrue(
                pane.contentText.endsWith("\n\nAt least one of the media is open in an editor window, which will be closed."),
            )
            press(pane, ButtonType.CANCEL)
        }
    }
}
