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
import javafx.scene.control.Dialog
import org.testfx.util.WaitForAsyncUtils
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * Helper of the dialog tests: `showAndWait()` must not run on the test thread, so the dialog is created and shown on
 * the FX thread and the test thread works on its real controls meanwhile.
 *
 * @property dialog the shown dialog
 * @property result completes with the result of the selection function when the dialog was closed
 */
class OpenedDialog<D : Dialog<*>, R>(val dialog: D, val result: CompletableFuture<R>) {

    /** Runs [action] on the FX thread and waits until everything it triggered is processed. */
    fun fx(action: () -> Unit) {
        Platform.runLater(action)
        WaitForAsyncUtils.waitForFxEvents()
    }

    /** Looks a control of the dialog up by its id. */
    @Suppress("UNCHECKED_CAST")
    fun <T> node(id: String): T = dialog.dialogPane.lookup("#$id") as T

    /** Fires the button of the given type on the FX thread, as a click of the user does. */
    fun press(type: ButtonType) {
        fx { (dialog.dialogPane.lookupButton(type) as javafx.scene.control.Button).fire() }
    }

    /** Waits for the closed dialog and returns its result. */
    fun await(): R = result.get(10, TimeUnit.SECONDS)
}

/** Creation and showing of dialogs for the tests. */
object DialogTestSupport {

    /**
     * Creates the dialog with [create] and shows it with [select] on the FX thread; returns when it is on screen.
     */
    fun <D : Dialog<*>, R> open(create: () -> D, select: (D) -> R): OpenedDialog<D, R> {
        val created = CompletableFuture<D>()
        val result = CompletableFuture<R>()
        Platform.runLater {
            try {
                val dialog = create()
                created.complete(dialog)
                result.complete(select(dialog))
            } catch (e: Throwable) {
                created.completeExceptionally(e)
                result.completeExceptionally(e)
            }
        }
        val dialog = created.get(10, TimeUnit.SECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        return OpenedDialog(dialog, result)
    }
}
