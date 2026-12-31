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
import javafx.scene.control.Accordion
import javafx.scene.control.ToggleGroup
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperation
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`): one pane per group, all buttons in one toggle group.
 */
class ImageOperationPanelView : FxmlView<ImageOperationPanelViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Accordion

    @InjectViewModel
    private lateinit var viewModel: ImageOperationPanelViewModel

    private val group = ToggleGroup()

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        viewModel.selectedOperation.bind(
            Bindings.createObjectBinding(
                { (group.selectedToggle as ImageOperationButton?)?.operation },
                group.selectedToggleProperty(),
            ),
        )
    }

    /** Builds the panes of [operations] once; [preselected] selects the first operation. */
    fun showOperations(operations: List<ImageOperation>, preselected: Boolean) {
        val panes = operations.groupBy { it.group }.map { (operationGroup, groupOperations) ->
            ImageOperationGroupPane().also { pane ->
                pane.id = "group-${operationGroup.id}"
                pane.group = operationGroup
                pane.buttons.setAll(groupOperations.map(::createButton))
            }
        }
        // A TitledPane is expanded by default, so every pane but the first one is closed here.
        panes.forEachIndexed { index, pane -> pane.isExpanded = index == 0 }
        pnlRoot.panes.setAll(panes)
        pnlRoot.expandedPane = panes.firstOrNull()
        if (preselected) group.toggles.firstOrNull()?.let(group::selectToggle)
    }

    private fun createButton(operation: ImageOperation): ImageOperationButton = ImageOperationButton().also {
        it.id = "operation-${operation.id}"
        it.operation = operation
        it.toggleGroup = group
    }
}
