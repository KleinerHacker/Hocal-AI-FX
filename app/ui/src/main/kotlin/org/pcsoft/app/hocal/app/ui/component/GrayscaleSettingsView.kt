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
import javafx.beans.property.DoubleProperty
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.Slider
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 */
class GrayscaleSettingsView : FxmlView<GrayscaleSettingsViewModel>, Initializable {
    @FXML
    private lateinit var sldRed: Slider

    @FXML
    private lateinit var lblRed: Label

    @FXML
    private lateinit var sldGreen: Slider

    @FXML
    private lateinit var lblGreen: Label

    @FXML
    private lateinit var sldBlue: Slider

    @FXML
    private lateinit var lblBlue: Label

    @InjectViewModel
    private lateinit var viewModel: GrayscaleSettingsViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        bind(sldRed, lblRed, viewModel.red)
        bind(sldGreen, lblGreen, viewModel.green)
        bind(sldBlue, lblBlue, viewModel.blue)
    }

    private fun bind(slider: Slider, label: Label, weight: DoubleProperty) {
        slider.valueProperty().bindBidirectional(weight)
        label.textProperty().bind(Bindings.createStringBinding({ "%.2f".format(weight.get()) }, weight))
    }
}
