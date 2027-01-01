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
import javafx.beans.property.ObjectProperty
import javafx.event.EventHandler
import javafx.scene.control.Accordion
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import java.util.ResourceBundle

/**
 * The panel of the image filters (Component, View, ViewModel): one [ImageOperationGroupPane] per group, one
 * [ImageFilterButton] per filter. At most one group is open, the first one at first.
 *
 * Pressing a button reports the filter to [onOpenFilter]; the component itself computes nothing and leaves [image] as it
 * is. Without a picture the buttons are disabled, unless [requiresImage] says otherwise. Its content lives in `ImageFilterPanelView.fxml`.
 *
 * @param filters The filters in the order they are shown; only tests pass it.
 */
class ImageFilterPanel(filters: List<ImageFilter<*>> = ImageFilter.standard()) : Accordion() {
    private val viewModel: ImageFilterPanelViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        val tuple = FluentViewLoader.fxmlView(ImageFilterPanelView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        tuple.codeBehind.showFilters(filters)
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /**
     * The id of the open group of filters, `null` while all groups are closed. Writing the id of a group opens it, any
     * other value closes all.
     */
    var expandedGroup: String?
        get() = panes.firstOrNull { it.isExpanded }?.let { (it as ImageOperationGroupPane).group?.id }
        set(value) {
            val pane = panes.firstOrNull { (it as ImageOperationGroupPane).group?.id == value }
            panes.forEach { it.isExpanded = it === pane }
            expandedPane = pane
        }

    /**
     * Whether a filter can only be chosen with an [image], `true` at first. Without it the buttons are enabled at any
     * time, as in the video window, whose filters do nothing yet.
     */
    var requiresImage: Boolean
        get() = viewModel.requiresImage.get()
        set(value) = viewModel.requiresImage.set(value)

    /** The picture the filters are applied to; written from outside, without one no filter can be chosen. */
    val imageProperty: ObjectProperty<Image?> get() = viewModel.image

    /** Value of [imageProperty]. */
    var image: Image?
        get() = imageProperty.get()
        set(value) = imageProperty.set(value)

    /** What happens when the user chooses a filter, in an FXML file written as `onOpenFilter="#method"`. */
    val onOpenFilterProperty: ObjectProperty<EventHandler<ImageFilterEvent>?> get() = viewModel.onOpenFilter

    /** Value of [onOpenFilterProperty]; the setter is the way an FXML file reaches the property. */
    var onOpenFilter: EventHandler<ImageFilterEvent>?
        get() = onOpenFilterProperty.get()
        set(value) = onOpenFilterProperty.set(value)
}
