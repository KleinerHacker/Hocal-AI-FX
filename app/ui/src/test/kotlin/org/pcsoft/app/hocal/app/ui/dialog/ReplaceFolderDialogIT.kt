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

/** Integration test of the second question before a folder is replaced of [HocalDialog], shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class ReplaceFolderDialogIT {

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
    private fun ask(open: Boolean = false, act: (Stage, DialogPane) -> Unit): Boolean {
        val answer = CompletableFuture<Result<Boolean>>()
        Platform.runLater { answer.complete(runCatching { HocalDialog.confirmReplaceFolder(null, "Videos", 2, 5, open) }) }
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
            assertEquals("Replace folder", window.title)
            assertEquals(
                "Replace the folder 'Videos'? It is deleted with all its content. This cannot be undone.\nSubfolders: 2, media: 5",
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

    /** Use case: a medium of the replaced folder is open in an editor window. The alert says that it is closed. */
    @Test
    fun anOpenMediumOfTheFolderIsNoted() {
        ask(open = true) { _, pane ->
            assertTrue(
                pane.contentText.endsWith("\n\nA medium of this folder is open in an editor window, which will be closed."),
            )
            press(pane, ButtonType.CANCEL)
        }
    }
}
