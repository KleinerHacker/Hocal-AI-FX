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
 * Demo of the delete folder alert of [HocalDialog]: one button per variant (empty folder, folder with content, long name,
 * without an owner window) and a label that tells the answer of the user. Texts are plain English, because a demo is a
 * tool of the developer.
 */
class DeleteFolderDialogDemoApplication : Application() {
    private val result = Label("No alert shown yet")

    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Delete an empty folder") { show(stage, "Videos", 0, 0) },
            button("Delete a folder with content") { show(stage, "Images", 2, 148) },
            button("Delete a folder with a long name") {
                show(stage, "Holiday pictures of the whole family from the summer at the lake", 12, 1024)
            },
            button("Delete a folder with an open medium") { show(stage, "Images", 2, 148, open = true) },
            button("Alert without an owner window") { show(null, "Images", 1, 3) },
            result,
        )
        controls.padding = Insets(12.0)
        stage.title = "Delete folder alert demo"
        stage.scene = Scene(controls, 520.0, 260.0)
        stage.show()
    }

    private fun show(owner: Stage?, name: String, folderCount: Int, mediaCount: Int, open: Boolean = false) {
        result.text = "Deleted: ${HocalDialog.confirmDeleteFolder(owner, name, folderCount, mediaCount, open)}"
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
