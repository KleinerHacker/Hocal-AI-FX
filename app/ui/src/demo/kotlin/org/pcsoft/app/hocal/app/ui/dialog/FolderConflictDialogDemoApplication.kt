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
import javafx.beans.property.SimpleBooleanProperty
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.HocalDialog

/**
 * Demo of the alert of a folder name conflict of [HocalDialog]: one button per variant and a label that tells the answer of the user. Texts are
 * plain English, because a demo is a tool of the developer.
 */
class FolderConflictDialogDemoApplication : Application() {
    private val result = Label("No alert shown yet")
    private val replaceDisabled = SimpleBooleanProperty(false)

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Ask about a folder") {
                result.text = "Chosen: ${HocalDialog.confirmFolderConflict(stage, "Videos", "Images", replaceDisabled)}"
            },
            button("Ask with long names, without an owner window") {
                val name = "Holiday pictures of the whole family from the summer at the lake"
                result.text = "Chosen: ${HocalDialog.confirmFolderConflict(null, name, name, replaceDisabled)}"
            },
            CheckBox("Replacing is forbidden").also { replaceDisabled.bind(it.selectedProperty()) },
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "Alert of a folder name conflict demo"
        stage.scene = Scene(controls, 520.0, 220.0)
        stage.show()
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
