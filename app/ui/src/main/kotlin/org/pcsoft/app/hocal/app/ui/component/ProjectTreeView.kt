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
import javafx.beans.InvalidationListener
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.image.ImageView
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.util.ReentryGuard
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Shows the items of the view model in the tree, reports the choice of the user to the view model and applies the
 * selected item of the view model to the tree. The registration at the project model follows the screen state of the
 * component.
 */
class ProjectTreeView : FxmlView<ProjectTreeViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var treProject: TreeView<ProjectTreeNode>

    @InjectViewModel
    private lateinit var viewModel: ProjectTreeViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    // Guards against the echo of the own selection into the tree.
    private val selectionGuard = ReentryGuard()

    private val closedIcon by lazy { HocalIcons.image(ICON_CLOSED, ICON_SOURCE_SIZE) }
    private val openIcon by lazy { HocalIcons.image(ICON_OPEN, ICON_SOURCE_SIZE) }

    /** Called by the FXML loader; wires the tree to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        treProject.setCellFactory { Cell() }
        treProject.rootProperty().bind(viewModel.rootItem)

        treProject.selectionModel.selectedItemProperty().addListener { _, _, item ->
            selectionGuard.tryRun { viewModel.userSelected(item) }
        }
        viewModel.revision.addListener { _, _, _ -> applySelection() }

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }

    private fun applySelection() {
        val target = viewModel.selectedItem.get()
        selectionGuard.runGuarded {
            val model = treProject.selectionModel
            if (target == null) {
                model.clearSelection()
            } else if (model.selectedItem !== target) {
                model.select(target)
            }
        }
    }

    private fun iconView(expanded: Boolean): ImageView =
        ImageView(if (expanded) openIcon else closedIcon).apply {
            fitWidth = ICON_SIZE
            fitHeight = ICON_SIZE
            isPreserveRatio = true
            isSmooth = true
            userData = if (expanded) ICON_OPEN else ICON_CLOSED
        }

    /** Cell of one node: the label of the node and an icon that follows the expanded state of its item. */
    private inner class Cell : TreeCell<ProjectTreeNode>() {
        private var tracked: TreeItem<ProjectTreeNode>? = null
        private val expandedListener = InvalidationListener { updateIcon() }

        override fun updateItem(item: ProjectTreeNode?, empty: Boolean) {
            super.updateItem(item, empty)
            tracked?.expandedProperty()?.removeListener(expandedListener)
            tracked = null
            textProperty().unbind()
            if (empty || item == null) {
                text = null
                graphic = null
            } else {
                textProperty().bind(item.label)
                tracked = treeItem?.also { it.expandedProperty().addListener(expandedListener) }
                updateIcon()
            }
        }

        private fun updateIcon() {
            val current = treeItem
            if (current != null && !isEmpty) graphic = iconView(current.isExpanded)
        }
    }

    private companion object {
        const val ICON_CLOSED = "folder"
        const val ICON_OPEN = "folder-open"
        const val ICON_SOURCE_SIZE = 32
        const val ICON_SIZE = 16.0
    }
}
