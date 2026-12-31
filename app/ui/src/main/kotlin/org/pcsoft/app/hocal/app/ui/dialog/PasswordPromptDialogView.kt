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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.PasswordField
import javafx.scene.layout.Pane
import java.net.URL
import java.text.MessageFormat
import java.util.ResourceBundle

/** View of the content of the password prompt; binds the message and the password field. */
class PasswordPromptDialogView : FxmlView<PasswordPromptDialogViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var lblMessage: Label

    @FXML
    private lateinit var pwdPassword: PasswordField

    @InjectViewModel
    private lateinit var viewModel: PasswordPromptDialogViewModel

    /** Called by the FXML loader; wires the controls to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        val pattern = resources!!.getString("dialog.passwordPrompt.message")
        lblMessage.textProperty().bind(viewModel.fileName.map { MessageFormat.format(pattern, it) })
        pwdPassword.textProperty().bindBidirectional(viewModel.input)
    }
}
