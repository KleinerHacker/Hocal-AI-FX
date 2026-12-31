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

import javafx.application.Application
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.HocalDialog

/**
 * Demo of the [PasswordChoiceDialog]: one button per variant and a label for the result. Inside the dialog the box
 * can be switched on and off and the fields filled equal or different. The result shows only the length of the
 * password, never its text. Texts are plain English, because a demo is a tool of the developer.
 */
class PasswordChoiceDialogDemoApplication : Application() {
    private val result = Label("No dialog shown yet")

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Choose with the main window as owner") { show(stage) },
            button("Choose without an owner window") { show(null) },
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "PasswordChoiceDialog demo"
        stage.scene = Scene(controls, 520.0, 160.0)
        stage.show()
    }

    private fun show(owner: Stage?) {
        result.text = when (val choice = HocalDialog.passwordChoice(owner)) {
            PasswordChoice.Cancelled -> "Cancelled: saving is aborted"
            PasswordChoice.Unprotected -> "Save without password"
            is PasswordChoice.Protected -> "Save with a password of ${choice.password.size} characters".also { choice.password.fill('\u0000') }
        }
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
