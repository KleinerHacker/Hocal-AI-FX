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
 * Demo of the export collision dialog of [HocalDialog]: one button per variant (one file, a few files, more files than
 * the list shows without scrolling, without an owner window) and a label that tells the answer of the user. Texts are plain English,
 * because a demo is a tool of the developer.
 */
class ExportCollisionDialogDemoApplication : Application() {
    private val result = Label("No dialog shown yet")

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("One file exists already") { show(stage, names(1)) },
            button("Three files exist already") { show(stage, names(3)) },
            button("Fifteen files exist already (the list scrolls)") { show(stage, names(15)) },
            button("Alert without an owner window") { show(null, names(2)) },
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "Export collision dialog demo"
        stage.scene = Scene(controls, 520.0, 220.0)
        stage.show()
    }

    private fun names(count: Int): List<String> = (1..count).map { "Picture $it.png" }

    private fun show(owner: Stage?, names: List<String>) {
        result.text = "Answer: ${HocalDialog.confirmExportCollision(owner, names)}"
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
