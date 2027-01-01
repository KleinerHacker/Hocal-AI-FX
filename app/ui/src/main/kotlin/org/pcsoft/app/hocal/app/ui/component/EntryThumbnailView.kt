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
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.ProgressIndicator
import javafx.scene.control.Tooltip
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.component.provider.thumbnail.AnimatableThumbnail
import org.pcsoft.app.hocal.app.ui.component.provider.thumbnail.ThumbnailRenderer
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Shows either the node the renderer of the thumbnail builds or the icon of the view model, in a label that carries its
 * tooltip, and the progress indicator over it; the registration at the `ProjectManager` follows the screen state of the component.
 */
class EntryThumbnailView : FxmlView<EntryThumbnailViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: StackPane

    @FXML
    private lateinit var pnlContent: StackPane

    @FXML
    private lateinit var lblType: Label

    @FXML
    private lateinit var imgType: HocalIcon

    @FXML
    private lateinit var prgPending: ProgressIndicator

    @FXML
    private lateinit var tipUnsupported: Tooltip

    @InjectViewModel
    private lateinit var viewModel: EntryThumbnailViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    private var renderers: List<ThumbnailRenderer> = emptyList()

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // The icon node offers no property to bind, so its name is written.
        viewModel.icon.subscribe { name -> imgType.name = name }
        lblType.tooltipProperty().bind(viewModel.unsupported.map { if (it) tipUnsupported else null })
        viewModel.thumbnail.addListener { _, _, _ -> showContent() }
        prgPending.visibleProperty().bind(viewModel.pending)
        prgPending.maxWidthProperty().bind(viewModel.indicatorSize)
        prgPending.maxHeightProperty().bind(viewModel.indicatorSize)

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }

    /** Takes the renderers of the component, once, before it is shown. */
    internal fun bindRenderers(renderers: List<ThumbnailRenderer>) {
        this.renderers = renderers
        showContent()
    }

    private fun showContent() {
        val thumbnail = viewModel.thumbnail.value
        val node = thumbnail?.let { renderers.firstOrNull { renderer -> renderer.type == it.type }?.createNode(it) }
        // The binding holds the node only weakly from the side of the view model, so a dropped one is collected.
        (node as? AnimatableThumbnail)?.animatedProperty?.bind(viewModel.animated)
        pnlContent.children.setAll(node ?: lblType)
    }
}
