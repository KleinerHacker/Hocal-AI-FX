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
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.animation.ScaleTransition
import javafx.scene.control.Label
import javafx.scene.layout.Region
import javafx.scene.layout.StackPane
import javafx.util.Duration
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Hands the current version of the medium to the thumbnail and shows the name of the view model in the label laid over
 * it; a frame over both shows that the tile is selected. A tile without a medium shows no thumbnail at all. All of them follow
 * weak bindings, so nothing is registered at the long-lived model that would have to be released.
 *
 * While the mouse is over the tile it is scaled up around its center by the hover zoom of the view model and drawn
 * above its neighbours, without changing its place in the flow layout; it shrinks back when the mouse leaves.
 */
class GalleryItemView : FxmlView<GalleryItemViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: StackPane

    @FXML
    private lateinit var thbMedia: EntryThumbnail

    @FXML
    private lateinit var lblName: Label

    @FXML
    private lateinit var rgnSelection: Region

    @InjectViewModel
    private lateinit var viewModel: GalleryItemViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        thbMedia.entryProperty.bind(viewModel.entry)
        thbMedia.videoPreviewModeProperty.bind(viewModel.videoPreviewMode)
        // The name lies over the thumbnail, so the tile says whether the mouse is over it.
        thbMedia.hoveredProperty.bind(pnlRoot.hoverProperty())
        thbMedia.visibleProperty().bind(viewModel.media.isNotNull())
        lblName.textProperty().bind(viewModel.name)
        rgnSelection.visibleProperty().bind(viewModel.selected)

        initializeZoom()
    }

    private fun initializeZoom() {
        val zoom = ScaleTransition(Duration.millis(ZOOM_MILLIS), pnlRoot)
        // Drawn above the neighbours while it is larger than its place; `viewOrder` leaves the order of the flow layout alone.
        zoom.setOnFinished { if (!pnlRoot.isHover) pnlRoot.viewOrder = 0.0 }
        pnlRoot.hoverProperty().addListener { _, _, hover ->
            val scale = if (hover) viewModel.hoverZoom.get() else 1.0
            if (hover) pnlRoot.viewOrder = -1.0
            zoom.stop()
            zoom.toX = scale
            zoom.toY = scale
            zoom.playFromStart()
        }
    }

    internal companion object {
        /** Duration of the scaling in milliseconds. */
        const val ZOOM_MILLIS = 120.0
    }
}
