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
import javafx.beans.property.SimpleBooleanProperty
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
import org.pcsoft.app.hocal.fx.model.MediaConflict
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Integration test of the alert of a media name conflict of [HocalDialog], shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class MediaConflictDialogIT {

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

    private val replaceDisabled = SimpleBooleanProperty(false)

    /** Provides the toolkit; the alert opens its own window. */
    @Start
    fun start(stage: Stage) {
    }

    // Shows the alert on the FX thread, lets [act] work on its window and pane, and returns the answer.
    private fun ask(act: (Stage, DialogPane) -> Unit): MediaConflict? {
        val answer = CompletableFuture<Result<MediaConflict?>>()
        Platform.runLater { answer.complete(runCatching { HocalDialog.confirmMediaConflict(null, 2, "Images", replaceDisabled) }) }
        WaitForAsyncUtils.waitForFxEvents()
        val window: Window = Window.getWindows().first { it.isShowing && it.scene?.root is DialogPane }
        act(window as Stage, window.scene.root as DialogPane)
        return answer.get(10, TimeUnit.SECONDS).getOrThrow()
    }

    private fun press(pane: DialogPane, type: ButtonType) {
        Platform.runLater { (pane.lookupButton(type) as Button).fire() }
    }

    private fun button(pane: DialogPane, text: String): ButtonType = pane.buttonTypes.first { it.text == text }

    /**
     * Use case: the alert names the target and the number of used names, offers Replace, Rename and Cancel, the last as
     * the default, and every answer is returned.
     */
    @Test
    fun everyAnswerIsReturned() {
        val renamed = ask { window, pane ->
            assertEquals("Duplicate media", window.title)
            assertEquals(
                "'Images' already contains media with the same names: 2\nWhat do you want to do with all of them?",
                pane.contentText,
            )
            assertEquals(listOf("Replace", "Rename"), pane.buttonTypes.dropLast(1).map { it.text })
            assertTrue((pane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton)
            press(pane, button(pane, "Rename"))
        }
        assertEquals(MediaConflict.RENAME, renamed)
        assertEquals(MediaConflict.REPLACE, ask { _, pane -> press(pane, button(pane, "Replace")) })
        assertEquals(null, ask { _, pane -> press(pane, ButtonType.CANCEL) })
        assertEquals(null, ask { window, _ -> Platform.runLater { window.close() } })
    }

    /**
     * Use case: while replacing is forbidden, for instance during an export, its button is disabled.
     */
    @Test
    fun replaceCanBeForbidden() {
        replaceDisabled.set(true)
        ask { _, pane ->
            assertTrue(pane.lookupButton(button(pane, "Replace")).isDisable)
            press(pane, ButtonType.CANCEL)
        }
    }
}
