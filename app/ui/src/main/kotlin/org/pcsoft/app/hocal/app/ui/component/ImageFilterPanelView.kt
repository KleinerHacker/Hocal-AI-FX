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
import javafx.event.EventHandler
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Accordion
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`): one pane per group.
 */
class ImageFilterPanelView : FxmlView<ImageFilterPanelViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Accordion

    @InjectViewModel
    private lateinit var viewModel: ImageFilterPanelViewModel

    /** Called by the FXML loader; the content follows with [showFilters]. */
    override fun initialize(location: URL?, resources: ResourceBundle?) = Unit

    /** Builds the panes of [filters] once. */
    fun showFilters(filters: List<ImageFilter<*>>) {
        val panes = filters.groupBy { it.group }.map { (group, groupFilters) ->
            ImageOperationGroupPane().also { pane ->
                pane.id = "group-${group.id}"
                pane.group = group
                pane.buttons.setAll(groupFilters.map(::createButton))
            }
        }
        // A TitledPane is expanded by default, so every pane but the first one is closed here.
        panes.forEachIndexed { index, pane -> pane.isExpanded = index == 0 }
        pnlRoot.panes.setAll(panes)
        pnlRoot.expandedPane = panes.firstOrNull()
    }

    private fun createButton(filter: ImageFilter<*>): ImageFilterButton = ImageFilterButton().also {
        it.id = "operation-${filter.id}"
        it.operation = filter
        it.disableProperty().bind(viewModel.image.isNull.and(viewModel.requiresImage))
        it.onAction = EventHandler { viewModel.open(filter) }
    }
}
