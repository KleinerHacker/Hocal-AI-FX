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
import javafx.scene.control.ButtonType
import javafx.scene.control.DialogPane
import javafx.scene.image.ImageView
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

/** Integration test of the error alert of [HocalDialog], shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class ErrorDialogIT {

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

    /**
     * Use case: the error alert shows the given message under the title of the bundle, is of type ERROR, shows the
     * icon `error` of the application as its symbol and as the icon of its window, and closes with its OK button.
     */
    @Test
    fun showsMessage() {
        val closed = CompletableFuture<Unit>()
        Platform.runLater {
            HocalDialog.error(null, "The file could not be read.")
            closed.complete(Unit)
        }
        WaitForAsyncUtils.waitForFxEvents()
        val window: Window = Window.getWindows().first { it.isShowing && it.scene?.root is DialogPane }
        val pane = window.scene.root as DialogPane
        assertEquals("The file could not be read.", pane.contentText)
        assertEquals("Error", (window as Stage).title)
        assertEquals(listOf(ButtonType.OK), pane.buttonTypes)
        assertTrue(pane.graphic is ImageView)
        assertEquals(1, window.icons.size)
        Platform.runLater { (pane.lookupButton(ButtonType.OK) as javafx.scene.control.Button).fire() }
        closed.get(10, TimeUnit.SECONDS)
    }
}
