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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.control.Label
import org.pcsoft.app.hocal.app.ui.HocalIcon
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 */
class ImageFilterButtonView : FxmlView<ImageFilterButtonViewModel>, Initializable {
    @FXML
    private lateinit var btnFilter: Button

    @FXML
    private lateinit var icoIcon: HocalIcon

    @FXML
    private lateinit var lblName: Label

    @InjectViewModel
    private lateinit var viewModel: ImageFilterButtonViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle) {
        // HocalIcon has plain variables only, so its name is written by a listener.
        viewModel.operation.addListener(InvalidationListener { icoIcon.name = viewModel.operation.get()?.icon })
        icoIcon.name = viewModel.operation.get()?.icon

        lblName.textProperty().bind(
            Bindings.createStringBinding(
                { viewModel.operation.get()?.let { resources.getString(it.textKey) }.orEmpty() },
                viewModel.operation,
            ),
        )
        // The button shows no text of its own, so what reads the screen aloud gets the name from the label.
        btnFilter.accessibleTextProperty().bind(lblName.textProperty())
        btnFilter.onActionProperty().bind(viewModel.onAction)
    }
}
