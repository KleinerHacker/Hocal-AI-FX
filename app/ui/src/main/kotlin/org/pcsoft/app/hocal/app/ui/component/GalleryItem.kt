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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.util.ResourceBundle

/**
 * The content of one tile of the gallery (Component, View, ViewModel): the thumbnail of the current version of a
 * medium, see [EntryThumbnail], filling the whole item, and the name of the medium laid over its lower edge at the
 * bottom left.
 *
 * The component owns no medium: [mediaProperty] is written from outside and may be exchanged at any time, which
 * is how the gallery hands a medium to it; `null` leaves the item empty. [selectedProperty] is written from outside
 * as well, and so is [hoverZoomProperty]. Its content lives in
 * `GalleryItemView.fxml`; the integration happens via the component as a node.
 */
class GalleryItem : StackPane() {
    private val viewModel: GalleryItemViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(GalleryItemView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
    }

    /** The medium shown; written from outside, `null` shows nothing. The component never copies its data. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** Whether the item is selected; written from outside, the item shows it as a coloured frame over its content. */
    val selectedProperty: BooleanProperty get() = viewModel.selected

    /** Factor the item is zoomed by while the mouse is over it; written from outside, 1.25 at first. */
    val hoverZoomProperty: DoubleProperty get() = viewModel.hoverZoom

    /** When the preview of a video moves, the mouse over the tile counting; written from outside. */
    val videoPreviewModeProperty: ObjectProperty<VideoPreviewMode> get() = viewModel.videoPreviewMode
}
