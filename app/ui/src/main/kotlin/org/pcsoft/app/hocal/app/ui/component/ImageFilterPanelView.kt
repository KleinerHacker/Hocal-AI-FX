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
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`): the list of the filters, the settings of the selected one and the
 * button that applies it.
 */
class ImageFilterPanelView : FxmlView<ImageFilterPanelViewModel>, Initializable {
    @FXML
    private lateinit var lstFilters: ImageFilterList

    @FXML
    private lateinit var boxSettings: VBox

    @FXML
    private lateinit var btnApply: Button

    @InjectViewModel
    private lateinit var viewModel: ImageFilterPanelViewModel

    private lateinit var bundle: ResourceBundle

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        bundle = requireNotNull(resources) { "The view is loaded with the bundle of the application" }
        viewModel.selectedFilter.bind(lstFilters.selectedOperationProperty)
        viewModel.selectedFilter.addListener(
            InvalidationListener {
                boxSettings.children.setAll(listOfNotNull(viewModel.selectedFilter.get()?.settingsNode))
            },
        )
        boxSettings.visibleProperty().bind(Bindings.isNotEmpty(boxSettings.children))
        boxSettings.managedProperty().bind(boxSettings.visibleProperty())
        btnApply.visibleProperty().bind(viewModel.selectedFilter.isNotNull)
        btnApply.disableProperty().bind(viewModel.selectedFilter.isNull.or(viewModel.image.isNull))
    }

    /** The open group of the list of filters, see [ImageOperationPanel.expandedGroup]. */
    var expandedGroup: String?
        get() = lstFilters.expandedGroup
        set(value) {
            lstFilters.expandedGroup = value
        }

    /** Shows [filters] in the list; called once. */
    fun showFilters(filters: List<ImageFilter>) {
        lstFilters.showFilters(filters)
    }

    @FXML
    private fun apply() {
        val filter = checkNotNull(viewModel.selectedFilter.get()) { "No filter is selected" }
        viewModel.apply(bundle.getString(filter.textKey))
    }
}
