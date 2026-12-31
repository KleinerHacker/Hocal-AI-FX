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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.value.ObservableBooleanValue
import javafx.scene.control.ScrollPane
import javafx.scene.image.Image
import java.util.ResourceBundle

/**
 * A picture that can be zoomed (Component, View, ViewModel).
 *
 * The picture is shown in the middle while it is smaller than the view, else the view scrolls. `Ctrl` + mouse wheel
 * zooms between 50 % and 200 %, the wheel alone scrolls. The caller offers the same steps with [zoomIn] and [zoomOut] and
 * the way back to 100 % with [resetZoom]; how far a step goes is the [zoomStep]. Zooming scales what is shown, never the
 * picture itself. A picture that could not be loaded is shown as the icon "content cannot be displayed".
 *
 * Tools are joined through [interaction]; the view knows none of them. Its content lives in `ZoomImageViewView.fxml`.
 */
class ZoomImageView : ScrollPane() {
    private val viewModel: ZoomImageViewViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        val tuple = FluentViewLoader.fxmlView(ZoomImageViewView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The picture shown; written from outside, `null` shows nothing. */
    val imageProperty: ObjectProperty<Image?> get() = viewModel.image

    /** Value of [imageProperty]. */
    var image: Image?
        get() = imageProperty.get()
        set(value) = imageProperty.set(value)

    /** The zoom factor, 1.0 for 100 %; a written value is limited to the range from 0.5 to 2.0. */
    val zoomProperty: DoubleProperty get() = viewModel.zoom

    /** Value of [zoomProperty]. */
    var zoom: Double
        get() = zoomProperty.get()
        set(value) = zoomProperty.set(value)

    /**
     * By how much one step changes the zoom, 0.1 for 10 %. The steps count from 100 %, so 100 % is always one of them;
     * the first and the last one are the limits of the zoom.
     */
    val zoomStepProperty: DoubleProperty get() = viewModel.zoomStep

    /** Value of [zoomStepProperty]. */
    var zoomStep: Double
        get() = zoomStepProperty.get()
        set(value) = zoomStepProperty.set(value)

    /** `true` while the largest zoom is reached, so [zoomIn] changes nothing. */
    val zoomInDisabledProperty: ObservableBooleanValue get() = viewModel.zoomInDisabled

    /** `true` while the smallest zoom is reached, so [zoomOut] changes nothing. */
    val zoomOutDisabledProperty: ObservableBooleanValue get() = viewModel.zoomOutDisabled

    /** `true` while the picture is shown at 100 %, so [resetZoom] changes nothing. */
    val resetZoomDisabledProperty: ObservableBooleanValue get() = viewModel.resetZoomDisabled

    /** What draws over the picture and takes the mouse on it; written from outside, `null` for nothing. */
    val interactionProperty: ObjectProperty<ImageInteraction?> get() = viewModel.interaction

    /** Value of [interactionProperty]. */
    var interaction: ImageInteraction?
        get() = interactionProperty.get()
        set(value) = interactionProperty.set(value)

    /** Moves the zoom to the next larger step, like the wheel does; it stays at 200 %. */
    fun zoomIn() = viewModel.zoomIn()

    /** Moves the zoom to the next smaller step, like the wheel does; it stays at 50 %. */
    fun zoomOut() = viewModel.zoomOut()

    /** Shows the picture at 100 % again. */
    fun resetZoom() = viewModel.resetZoom()
}
