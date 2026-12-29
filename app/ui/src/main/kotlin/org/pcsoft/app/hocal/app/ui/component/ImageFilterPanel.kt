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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.event.EventHandler
import javafx.scene.image.Image
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import java.util.ResourceBundle

/**
 * The panel of the image filters (Component, View, ViewModel): the filters by group, below them the settings of the
 * selected filter and the button that applies it. No filter is selected at first.
 *
 * Applying computes a new picture from [image] and reports it to [onApply]; [image] is not changed by the component.
 * Its content lives in `ImageFilterPanelView.fxml`.
 *
 * @param filters The filters in the order they are shown; only tests and demos pass it.
 * @param runtime Applies the filters; only tests pass it.
 */
class ImageFilterPanel(
    filters: List<ImageFilter> = ImageFilter.standard(),
    runtime: FilterRuntime = FilterRuntime.shared,
) : VBox() {
    private val viewModel: ImageFilterPanelViewModel

    private val view: ImageFilterPanelView

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        val tuple = FluentViewLoader.fxmlView(ImageFilterPanelView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        viewModel.runtime = runtime
        view = tuple.codeBehind
        view.showFilters(filters)
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /**
     * The id of the open group of filters, `null` while all groups are closed. Writing the id of a group opens it, any
     * other value closes all.
     */
    var expandedGroup: String?
        get() = view.expandedGroup
        set(value) {
            view.expandedGroup = value
        }

    /** The property of [selectedFilter]. */
    val selectedFilterProperty: ReadOnlyObjectProperty<ImageFilter?> get() = viewModel.selectedFilter.readOnlyProperty

    /** The filter the user has chosen; `null` before a choice. */
    val selectedFilter: ImageFilter? get() = selectedFilterProperty.get()

    /** The picture the filters are applied to; written from outside, without one nothing can be applied. */
    val imageProperty: ObjectProperty<Image?> get() = viewModel.image

    /** Value of [imageProperty]. */
    var image: Image?
        get() = imageProperty.get()
        set(value) = imageProperty.set(value)

    /** What happens when the user applies a filter, in an FXML file written as `onApply="#method"`. */
    val onApplyProperty: ObjectProperty<EventHandler<ImageEditEvent>?> get() = viewModel.onApply

    /** Value of [onApplyProperty]; the setter is the way an FXML file reaches the property. */
    var onApply: EventHandler<ImageEditEvent>?
        get() = onApplyProperty.get()
        set(value) = onApplyProperty.set(value)
}
