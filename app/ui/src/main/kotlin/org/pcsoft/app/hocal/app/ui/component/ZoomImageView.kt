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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.scene.control.ScrollPane
import javafx.scene.image.Image
import java.util.ResourceBundle

/**
 * A picture that can be zoomed (Component, View, ViewModel).
 *
 * The picture is shown in the middle while it is smaller than the view, else the view scrolls. `Ctrl` + mouse wheel
 * zooms in steps between 50 % and 200 %, the wheel alone scrolls. Zooming scales what is shown, never the picture
 * itself. A picture that could not be loaded is shown as the icon "content cannot be displayed".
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

    /** What draws over the picture and takes the mouse on it; written from outside, `null` for nothing. */
    val interactionProperty: ObjectProperty<ImageInteraction?> get() = viewModel.interaction

    /** Value of [interactionProperty]. */
    var interaction: ImageInteraction?
        get() = interactionProperty.get()
        set(value) = interactionProperty.set(value)
}
