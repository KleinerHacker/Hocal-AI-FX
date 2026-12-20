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
import javafx.collections.ListChangeListener
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.layout.BorderPane
import javafx.scene.layout.FlowPane
import org.pcsoft.app.hocal.app.ui.showingBinding
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaProperty
import java.net.URL
import java.util.IdentityHashMap
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Shows one [GalleryItem] per medium of the view model in a flow layout that wraps at the width of a vertically
 * scrolling pane, or the hint while there is nothing to show. Every medium keeps its item as long as it is in the
 * list. The registration at the model follows the screen state of the component.
 */
class GalleryView : FxmlView<GalleryViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var scrMedia: ScrollPane

    @FXML
    private lateinit var flwMedia: FlowPane

    @FXML
    private lateinit var lblEmpty: Label

    @InjectViewModel
    private lateinit var viewModel: GalleryViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    private val tiles = IdentityHashMap<ProjectMediaProperty, GalleryItem>()

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // The list belongs to the view model, so this listener needs no screen state.
        viewModel.items.addListener(ListChangeListener { syncTiles() })

        scrMedia.visibleProperty().bind(viewModel.empty.not())
        scrMedia.managedProperty().bind(scrMedia.visibleProperty())
        lblEmpty.visibleProperty().bind(viewModel.empty)
        lblEmpty.managedProperty().bind(lblEmpty.visibleProperty())

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }

    /** Brings the children of the flow pane in step with the items: adds, removes and reorders the tiles. */
    private fun syncTiles() {
        val items = viewModel.items
        val current = java.util.Collections.newSetFromMap(IdentityHashMap<ProjectMediaProperty, Boolean>())
        current.addAll(items)
        val removed = tiles.keys.filter { it !in current }
        for (medium in removed) {
            tiles.remove(medium)?.mediaProperty()?.set(null)
        }
        val wanted = items.map { medium ->
            tiles.getOrPut(medium) {
                GalleryItem().also {
                    it.setPrefSize(ITEM_WIDTH, ITEM_HEIGHT)
                    it.setMinSize(ITEM_WIDTH, ITEM_HEIGHT)
                    it.setMaxSize(ITEM_WIDTH, ITEM_HEIGHT)
                    it.mediaProperty().set(medium)
                }
            }
        }
        val same = flwMedia.children.size == wanted.size && wanted.indices.all { flwMedia.children[it] === wanted[it] }
        if (!same) flwMedia.children.setAll(wanted)
    }

    internal companion object {
        /** Width of every tile. */
        const val ITEM_WIDTH = 132.0

        /** Height of every tile. */
        const val ITEM_HEIGHT = 142.0
    }
}
