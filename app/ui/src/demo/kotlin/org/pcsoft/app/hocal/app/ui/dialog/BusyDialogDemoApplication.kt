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

import javafx.animation.PauseTransition
import javafx.application.Application
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.util.Duration
import org.pcsoft.app.hocal.app.ui.HocalDialog

/**
 * Demo of the busy pop-up of [HocalDialog]: one button per text (loading a project, waiting for the end of an operation)
 * and one without an owner window. The pop-up cannot be closed by the user; the demo ends it after three seconds. Texts are
 * plain English, because a demo is a tool of the developer.
 */
class BusyDialogDemoApplication : Application() {
    private val state = Label("No pop-up shown yet")

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Pop-up while loading") { show(stage, "dialog.busy.loading") },
            button("Pop-up while waiting before closing") { show(stage, "dialog.busy.closing") },
            button("Pop-up without an owner window") { show(null, "dialog.busy.loading") },
            state,
        )
        controls.padding = Insets(12.0)
        stage.title = "Busy pop-up demo"
        stage.scene = Scene(controls, 520.0, 190.0)
        stage.show()
    }

    private fun show(owner: Stage?, messageKey: String) {
        val popup = HocalDialog.showBusy(owner, messageKey)
        state.text = "Pop-up shown, it ends by itself after three seconds"
        PauseTransition(Duration.seconds(3.0)).also {
            it.setOnFinished {
                popup.finish()
                state.text = "Pop-up ended"
            }
        }.play()
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
