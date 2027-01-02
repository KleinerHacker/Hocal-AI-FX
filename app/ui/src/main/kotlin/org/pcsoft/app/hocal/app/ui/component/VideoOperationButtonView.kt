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
import javafx.scene.control.ToggleButton
import javafx.scene.control.Tooltip
import org.pcsoft.app.hocal.app.ui.HocalIcon
import java.net.URL
import java.util.ResourceBundle

/** View living in the component itself (`fx:root`); icon and tooltip follow the operation. */
class VideoOperationButtonView : FxmlView<VideoOperationButtonViewModel>, Initializable {
    @FXML
    private lateinit var btnRoot: ToggleButton

    @FXML
    private lateinit var icoIcon: HocalIcon

    @FXML
    private lateinit var tipOperation: Tooltip

    @InjectViewModel
    private lateinit var viewModel: VideoOperationButtonViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle) {
        // HocalIcon has plain variables only, so its name is written by a listener.
        viewModel.operation.addListener(InvalidationListener { icoIcon.name = viewModel.operation.get()?.icon })
        icoIcon.name = viewModel.operation.get()?.icon

        tipOperation.textProperty().bind(
            Bindings.createStringBinding(
                { viewModel.operation.get()?.let { resources.getString(it.textKey) }.orEmpty() },
                viewModel.operation,
            ),
        )
        btnRoot.tooltipProperty().bind(
            Bindings.createObjectBinding(
                { tipOperation.takeIf { viewModel.operation.get() != null } },
                viewModel.operation,
            ),
        )
    }
}
