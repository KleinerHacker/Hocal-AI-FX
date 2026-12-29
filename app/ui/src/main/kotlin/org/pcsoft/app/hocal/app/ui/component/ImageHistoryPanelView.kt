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
import javafx.scene.control.ListView
import javafx.scene.layout.BorderPane
import javafx.util.Callback
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Shows the versions of the view model in the list, one [ImageHistoryCell] per row, and hands the selection to the view
 * model. The registration at the medium follows the screen state of the component.
 */
class ImageHistoryPanelView : FxmlView<ImageHistoryPanelViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var lstHistory: ListView<HistoryEntryModel>

    @InjectViewModel
    private lateinit var viewModel: ImageHistoryPanelViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        val bundle = requireNotNull(resources) { "The view is loaded with the bundle of the application" }
        lstHistory.cellFactory = Callback { ImageHistoryCell(bundle) }
        lstHistory.items = viewModel.entries
        viewModel.selectedEntry.bind(lstHistory.selectionModel.selectedItemProperty())

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }
}
