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
import javafx.scene.control.TitledPane
import javafx.scene.layout.FlowPane
import java.net.URL
import java.util.ResourceBundle

/** View living in the component itself (`fx:root`); the title and the buttons follow the view model. */
class VideoOperationGroupPaneView : FxmlView<VideoOperationGroupPaneViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: TitledPane

    @FXML
    private lateinit var pnlOperations: FlowPane

    @InjectViewModel
    private lateinit var viewModel: VideoOperationGroupPaneViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle) {
        pnlRoot.textProperty().bind(
            Bindings.createStringBinding(
                { viewModel.group.get()?.let { resources.getString(it.titleKey) }.orEmpty() },
                viewModel.group,
            ),
        )
        Bindings.bindContent(pnlOperations.children, viewModel.buttons)
    }
}
