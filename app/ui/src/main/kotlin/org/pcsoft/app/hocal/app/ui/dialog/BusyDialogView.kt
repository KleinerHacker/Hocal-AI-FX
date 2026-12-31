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
import java.net.URL
import java.util.ResourceBundle

/** View of the content of the busy pop-up: an endless progress indicator and a text. */
class BusyDialogView : FxmlView<BusyDialogViewModel>, Initializable {
    @FXML
    private lateinit var lblMessage: Label

    @InjectViewModel
    private lateinit var viewModel: BusyDialogViewModel

    /** Called by the FXML loader; binds the text to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblMessage.textProperty().bind(viewModel.message)
    }
}
