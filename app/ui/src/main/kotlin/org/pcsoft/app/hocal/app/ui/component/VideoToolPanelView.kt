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
import javafx.scene.control.ToggleGroup
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoTool

/** View living in the component itself (`fx:root`): one pane per group, all buttons in one toggle group. */
class VideoToolPanelView : FxmlView<VideoToolPanelViewModel> {
    @FXML
    private lateinit var pnlRoot: Accordion

    private val group = ToggleGroup()

    /** Builds the panes of [tools] once and chooses the first tool. */
    fun showTools(tools: List<VideoTool>) {
        val panes = tools.groupBy { it.group }.map { (operationGroup, groupTools) ->
            VideoOperationGroupPane().also { pane ->
                pane.id = "group-${operationGroup.id}"
                pane.group = operationGroup
                pane.buttons.setAll(groupTools.map(::createButton))
            }
        }
        // A TitledPane is expanded by default, so every pane but the first one is closed here.
        panes.forEachIndexed { index, pane -> pane.isExpanded = index == 0 }
        pnlRoot.panes.setAll(panes)
        pnlRoot.expandedPane = panes.firstOrNull()
        group.toggles.firstOrNull()?.let(group::selectToggle)
    }

    private fun createButton(tool: VideoTool): VideoOperationButton = VideoOperationButton().also {
        it.id = "operation-${tool.id}"
        it.operation = tool
        it.toggleGroup = group
    }
}
