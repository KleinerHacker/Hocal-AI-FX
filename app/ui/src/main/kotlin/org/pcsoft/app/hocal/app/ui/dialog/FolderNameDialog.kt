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
 * Dialog asking for the name of a folder, for a new one and for renaming one, or of a medium (Component, View,
 * ViewModel).
 *
 * Based on a plain [Alert] without type; the content is the FXML of [FolderNameDialogView]. OK, ESC and the close
 * button decide as the standard buttons of Java FX do: ESC and the close button cancel. OK is enabled only for a valid
 * name no sibling has, without regard to case.
 *
 * @param ownerWindow the window the dialog is modal to, `null` for application modal
 * @param titleKey the bundle key of the title
 * @param icon the name of the icon of the window and of the content
 * @param initialName the name in the field when the dialog opens, empty for a new folder
 * @param siblingNames the names the new name must differ from
 * @param duplicateKey the bundle key of the message that marks a name a sibling has
 */
class FolderNameDialog(
    ownerWindow: Window?,
    titleKey: String,
    icon: String,
    initialName: String,
    siblingNames: List<String>,
    duplicateKey: String = "dialog.folderName.duplicate",
) : Alert(AlertType.NONE) {
    private val viewModel: FolderNameDialogViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(FolderNameDialogView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        viewModel.icon.set(icon)
        viewModel.takeSiblings(siblingNames)
        viewModel.duplicateKey.set(duplicateKey)
        viewModel.input.set(initialName)

        title = bundle.getString(titleKey)
        headerText = null
        graphic = null
        dialogPane.header = null
        dialogPane.graphic = null
        dialogPane.content = tuple.view
        dialogPane.buttonTypes.setAll(ButtonType.OK, ButtonType.CANCEL)
        useIcon(icon)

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
     * @return the name, `null` if the user cancelled, pressed ESC or closed the window
     */
    fun showAndSelect(): String? = if (showAndWait().orElse(null) == ButtonType.OK) viewModel.input.get() else null
}
