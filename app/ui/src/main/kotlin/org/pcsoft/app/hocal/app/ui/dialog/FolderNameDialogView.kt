/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.TextField
import javafx.scene.layout.Pane
import org.controlsfx.validation.ValidationResult
import org.controlsfx.validation.ValidationSupport
import org.controlsfx.validation.Validator
import org.pcsoft.app.hocal.app.ui.HocalIcon
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the content of the folder name dialog; binds the field. A name that cannot be used is shown by the
 * validation of ControlsFX as a marker with a tooltip at the field, which takes no room of its own. An empty field
 * gets no marker: the disabled OK button says enough then. The field has the focus and its text selected when the
 * dialog opens, so typing replaces a name that is renamed.
 */
class FolderNameDialogView : FxmlView<FolderNameDialogViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var icnFolder: HocalIcon

    @FXML
    private lateinit var txtName: TextField

    @InjectViewModel
    private lateinit var viewModel: FolderNameDialogViewModel

    private val validation = ValidationSupport()

    /** Called by the FXML loader; wires the controls to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        txtName.textProperty().bindBidirectional(viewModel.input)
        viewModel.icon.addListener { _, _, name -> icnFolder.name = name }

        val invalid = resources!!.getString("dialog.folderName.invalid")
        val duplicate = resources.getString("dialog.folderName.duplicate")
        validation.registerValidator(
            txtName,
            false,
            Validator<String> { control, text ->
                val message = if (viewModel.duplicate.get()) duplicate else invalid
                val wrong = !text.isNullOrEmpty() && viewModel.okDisabled.get()
                ValidationResult.fromErrorIf(control, message, wrong)
            },
        )
        // The verdict depends on the sibling names as well, not only on the text of the field.
        viewModel.okDisabled.addListener(InvalidationListener { validation.revalidate() })

        // The focus can only be taken once the content is part of the dialog.
        Platform.runLater {
            txtName.requestFocus()
            txtName.selectAll()
        }
    }
}
