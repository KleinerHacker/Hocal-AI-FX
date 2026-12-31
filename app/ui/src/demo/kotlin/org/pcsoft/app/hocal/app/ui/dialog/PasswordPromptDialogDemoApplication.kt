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
 * Demo of the [PasswordPromptDialog]: one button per variant and a label for the result. The result shows only the
 * length of the password, never its text. Texts are plain English, because a demo is a tool of the developer.
 */
class PasswordPromptDialogDemoApplication : Application() {
    private val result = Label("No dialog shown yet")

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Prompt with a short file name") { show(stage, "project.hai") },
            button("Prompt with a very long file name") { show(stage, "a-very-long-name-of-a-project-file-that-needs-wrapping-in-the-message-of-the-dialog.hai") },
            button("Prompt without an owner window") { show(null, "project.hai") },
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "PasswordPromptDialog demo"
        stage.scene = Scene(controls, 520.0, 200.0)
        stage.show()
    }

    private fun show(owner: Stage?, fileName: String) {
        val password = HocalDialog.passwordPrompt(owner, fileName)
        result.text = if (password == null) "Cancelled" else "Password of ${password.size} characters"
        password?.fill('\u0000')
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
