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
import javafx.beans.InvalidationListener
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.CheckBox
import javafx.scene.control.PasswordField
import javafx.scene.layout.Pane
import org.controlsfx.validation.ValidationResult
import org.controlsfx.validation.ValidationSupport
import org.controlsfx.validation.Validator
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the content of the password choice; binds the box and the two fields. A mismatch of the two passwords is
 * shown by the validation of ControlsFX as a marker with a tooltip at the repeat field, which takes no room of its
 * own, so the layout of the dialog never moves.
 */
class PasswordChoiceDialogView : FxmlView<PasswordChoiceDialogViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var chkProtect: CheckBox

    @FXML
    private lateinit var pwdPassword: PasswordField

    @FXML
    private lateinit var pwdRepeat: PasswordField

    @InjectViewModel
    private lateinit var viewModel: PasswordChoiceDialogViewModel

    private val validation = ValidationSupport()

    /** Called by the FXML loader; wires the controls to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        chkProtect.selectedProperty().bindBidirectional(viewModel.protect)
        pwdPassword.textProperty().bindBidirectional(viewModel.password)
        pwdRepeat.textProperty().bindBidirectional(viewModel.repeat)
        pwdPassword.disableProperty().bind(viewModel.protect.not())
        pwdRepeat.disableProperty().bind(viewModel.protect.not())

        val message = resources!!.getString("dialog.passwordChoice.mismatch")
        validation.registerValidator(
            pwdRepeat,
            false,
            Validator<String> { control, _ -> ValidationResult.fromErrorIf(control, message, viewModel.mismatch.get()) },
        )
        // The verdict depends on the password field and on the box as well, not only on the validated repeat field.
        val revalidate = InvalidationListener { validation.revalidate() }
        viewModel.password.addListener(revalidate)
        viewModel.protect.addListener(revalidate)
    }
}
