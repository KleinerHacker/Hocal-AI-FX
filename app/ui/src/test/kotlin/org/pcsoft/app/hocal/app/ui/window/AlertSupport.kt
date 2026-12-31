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
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.DialogPane
import javafx.stage.Window
import org.testfx.util.WaitForAsyncUtils
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit

/**
 * Helper of the window tests for the alerts a window opens, for instance the question before media are deleted: an alert
 * blocks the FX thread until it is answered, so the action that opens it is started without waiting, the test finds the
 * alert on screen and presses its button as the user does.
 */
object AlertSupport {

    /** Starts [action] on the FX thread and returns at once, because the action opens an alert that waits for the answer. */
    fun start(action: () -> Unit) {
        Platform.runLater(action)
    }

    /** Waits until an alert is on screen and returns its dialog pane; fails after ten seconds. */
    fun shown(): DialogPane {
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { find() != null }
        return find()!!
    }

    /** Tells whether an alert is on screen. */
    fun isShown(): Boolean = find() != null

    /** Presses the button of the given type of [pane] on the FX thread and waits until everything it triggered is done. */
    fun press(pane: DialogPane, type: ButtonType) {
        Platform.runLater { (pane.lookupButton(type) as Button).fire() }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun find(): DialogPane? = Window.getWindows().firstOrNull { it.isShowing && it.scene?.root is DialogPane }?.scene?.root as? DialogPane
}
