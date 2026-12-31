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
import javafx.scene.control.ButtonType
import javafx.stage.Modality
import javafx.stage.Window
import java.util.ResourceBundle

/**
 * Dialog asking for the password of an encrypted file that is opened (Component, View, ViewModel).
 *
 * Based on a plain [Alert] without type; the content is the FXML of [PasswordPromptDialogView]. OK, ESC and the
 * close button decide as the standard buttons of Java FX do: ESC and the close button cancel. OK is enabled only
 * while the field is not empty.
 *
 * Limit: the text of a `PasswordField` is a `String` that cannot be erased from memory; the dialog reads it once into
 * a `CharArray` and empties the field.
 *
 * @param ownerWindow the window the dialog is modal to, `null` for application modal
 * @param fileName the name of the file shown in the message
 */
class PasswordPromptDialog(ownerWindow: Window?, fileName: String) : Alert(AlertType.NONE) {
    private val viewModel: PasswordPromptDialogViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(PasswordPromptDialogView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        viewModel.fileName.set(fileName)

        title = bundle.getString("dialog.passwordPrompt.title")
        headerText = null
        graphic = null
        dialogPane.header = null
        dialogPane.graphic = null
        dialogPane.content = tuple.view
        dialogPane.buttonTypes.setAll(ButtonType.OK, ButtonType.CANCEL)
        useIcon("lock")

        // The OK button exists only after the button types are set.
        dialogPane.lookupButton(ButtonType.OK).disableProperty().bind(viewModel.okDisabled)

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
     * @return the password, `null` if the user cancelled, pressed ESC or closed the window; the caller SHOULD
     * overwrite the array after use
     */
    fun showAndSelect(): CharArray? {
        val answer = showAndWait().orElse(null)
        return if (answer == ButtonType.OK) viewModel.confirm() else {
            viewModel.discard()
            null
        }
    }
}
