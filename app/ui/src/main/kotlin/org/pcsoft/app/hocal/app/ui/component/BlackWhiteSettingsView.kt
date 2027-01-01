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
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.CheckBox
import javafx.scene.control.ColorPicker
import javafx.scene.control.Label
import javafx.scene.control.Slider
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 */
class BlackWhiteSettingsView : FxmlView<BlackWhiteSettingsViewModel>, Initializable {
    @FXML
    private lateinit var sldThreshold: Slider

    @FXML
    private lateinit var lblThreshold: Label

    @FXML
    private lateinit var chkInverted: CheckBox

    @FXML
    private lateinit var clrLight: ColorPicker

    @FXML
    private lateinit var clrDark: ColorPicker

    @InjectViewModel
    private lateinit var viewModel: BlackWhiteSettingsViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        sldThreshold.valueProperty().bindBidirectional(viewModel.threshold)
        chkInverted.selectedProperty().bindBidirectional(viewModel.inverted)
        clrLight.valueProperty().bindBidirectional(viewModel.light)
        clrDark.valueProperty().bindBidirectional(viewModel.dark)
        lblThreshold.textProperty().bind(
            Bindings.createStringBinding({ "%.2f".format(viewModel.threshold.get()) }, viewModel.threshold),
        )
    }
}
