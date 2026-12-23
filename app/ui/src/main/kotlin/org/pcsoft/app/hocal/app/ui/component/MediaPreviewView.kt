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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Builds the preview node from the provider chosen by the view model and the current version, and replaces it
 * only when one of them is another object. The registration at the medium follows the screen state of the component.
 */
class MediaPreviewView : FxmlView<MediaPreviewViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @InjectViewModel
    private lateinit var viewModel: MediaPreviewViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle) {
        viewModel.selection.addListener { _, _, selection ->
            pnlRoot.center = selection?.provider?.createNode(resources, selection.entry, viewModel.fit)
        }

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }
}
