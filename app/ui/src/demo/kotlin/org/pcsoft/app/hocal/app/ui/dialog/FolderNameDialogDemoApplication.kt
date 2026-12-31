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
 * Demo of [FolderNameDialog]: one button for a new folder, one for renaming a folder, one for renaming a medium and one
 * without an owner window, and a label that tells the answer. The siblings "Images" and "Videos" are taken. Texts are plain English, because a demo is a tool
 * of the developer.
 */
class FolderNameDialogDemoApplication : Application() {
    private val result = Label("No dialog shown yet")
    private val siblings = listOf("Images", "Videos")

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("New folder") { show(HocalDialog.newFolderName(stage, siblings)) },
            button("Rename the folder 'Portraits'") {
                show(HocalDialog.renameFolderName(stage, "Portraits", siblings))
            },
            button("Rename the medium 'Sunset'") {
                show(HocalDialog.renameMediaName(stage, "Sunset", siblings))
            },
            button("New folder without an owner window") { show(HocalDialog.newFolderName(null, siblings)) },
            Label("Taken names: ${siblings.joinToString()}"),
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "Folder name dialog demo"
        stage.scene = Scene(controls, 520.0, 250.0)
        stage.show()
    }

    private fun show(name: String?) {
        result.text = if (name == null) "Cancelled" else "Name: '$name'"
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
