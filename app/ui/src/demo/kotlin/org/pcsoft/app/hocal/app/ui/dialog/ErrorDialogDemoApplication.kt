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
 * Demo of the error alert of [HocalDialog]: one button per variant and a label that tells when the alert was
 * closed. Texts are plain English, because a demo is a tool of the developer.
 */
class ErrorDialogDemoApplication : Application() {
    private val result = Label("No alert shown yet")
    private var count = 0

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Short error message") { show(stage, "The file could not be read.") },
            button("Long error message") {
                show(stage, "The project file could not be saved because the target directory is not writable. ".repeat(4))
            },
            button("Error without an owner window") { show(null, "The file could not be read.") },
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "Error alert demo"
        stage.scene = Scene(controls, 520.0, 200.0)
        stage.show()
    }

    private fun show(owner: Stage?, message: String) {
        HocalDialog.error(owner, message)
        result.text = "Alert closed (${++count})"
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
