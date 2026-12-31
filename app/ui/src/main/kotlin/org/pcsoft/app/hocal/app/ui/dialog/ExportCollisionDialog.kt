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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.control.Alert
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Window
import java.util.ResourceBundle

/**
 * Dialog asking what happens with files that exist already in the folder of an export (Component, View, ViewModel).
 *
 * Based on a plain [Alert] without type; the content is the FXML of [ExportCollisionDialogView]: the question, the
 * list of all files and the choice. The buttons are Rename (the default), Overwrite, Skip and the standard Cancel; ESC
 * and the close button answer Cancel.
 *
 * @param ownerWindow the window the dialog is modal to, `null` for application modal
 * @param fileNames the names of the files that exist already; the list shows all of them
 */
class ExportCollisionDialog(ownerWindow: Window?, fileNames: List<String>) : Alert(AlertType.NONE) {
    private val rename: ButtonType
    private val overwrite: ButtonType
    private val skip: ButtonType

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(ExportCollisionDialogView::class.java).resourceBundle(bundle).load()
        tuple.viewModel.fileNames.setAll(fileNames)

        rename = ButtonType(bundle.getString("dialog.exportCollision.rename"), ButtonBar.ButtonData.OK_DONE)
        overwrite = ButtonType(bundle.getString("dialog.exportCollision.overwrite"), ButtonBar.ButtonData.OTHER)
        skip = ButtonType(bundle.getString("dialog.exportCollision.skip"), ButtonBar.ButtonData.OTHER)

        title = bundle.getString("dialog.exportCollision.title")
        headerText = null
        graphic = null
        dialogPane.header = null
        dialogPane.graphic = null
        dialogPane.content = tuple.view
        dialogPane.buttonTypes.setAll(rename, overwrite, skip, ButtonType.CANCEL)
        useIcon("question")

        if (ownerWindow != null) {
            initOwner(ownerWindow)
            initModality(Modality.WINDOW_MODAL)
        } else {
            initModality(Modality.APPLICATION_MODAL)
        }
    }

    /**
     * Shows the dialog and waits until it is closed; call it on the FX thread.
     *
     * @return the choice of the user, [ExportCollision.CANCEL] for Cancel, ESC and the close button
     */
    fun showAndSelect(): ExportCollision =
        when (showAndWait().orElse(ButtonType.CANCEL)) {
            rename -> ExportCollision.RENAME
            overwrite -> ExportCollision.OVERWRITE
            skip -> ExportCollision.SKIP
            else -> ExportCollision.CANCEL
        }
}
