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
import javafx.fxml.FXML
import javafx.scene.control.Accordion
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoFilter

/** View living in the component itself (`fx:root`): one pane per group. */
class VideoFilterPanelView : FxmlView<VideoFilterPanelViewModel> {
    @FXML
    private lateinit var pnlRoot: Accordion

    /** Builds the panes of [filters] once. */
    fun showFilters(filters: List<VideoFilter>) {
        val panes = filters.groupBy { it.group }.map { (operationGroup, groupFilters) ->
            VideoOperationGroupPane().also { pane ->
                pane.id = "group-${operationGroup.id}"
                pane.group = operationGroup
                pane.buttons.setAll(groupFilters.map(::createButton))
            }
        }
        // A TitledPane is expanded by default, so every pane but the first one is closed here.
        panes.forEachIndexed { index, pane -> pane.isExpanded = index == 0 }
        pnlRoot.panes.setAll(panes)
        pnlRoot.expandedPane = panes.firstOrNull()
    }

    private fun createButton(filter: VideoFilter): VideoFilterButton = VideoFilterButton().also {
        it.id = "operation-${filter.id}"
        it.operation = filter
    }
}
