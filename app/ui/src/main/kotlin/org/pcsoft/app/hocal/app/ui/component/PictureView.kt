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
import javafx.scene.image.Image
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit

/**
 * A picture laid into the space it gets (Component, View, ViewModel): as [fitProperty] says, [PreviewFit.COVER] shows
 * the centered part of the picture that has the proportions of the space, [PreviewFit.CONTAIN] the whole picture. The
 * picture follows the size of the component and every change of the two properties.
 *
 * The component asks for no size of its own, so the picture never keeps its parent from becoming smaller. It registers
 * nothing outside itself. Its content lives in `PictureViewView.fxml`.
 */
class PictureView : StackPane() {
    private val viewModel: PictureViewViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(PictureViewView::class.java)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The picture shown; written from outside, `null` shows nothing. */
    val imageProperty: ObjectProperty<Image?> get() = viewModel.image

    /** Value of [imageProperty]. */
    var image: Image?
        get() = imageProperty.get()
        set(value) = imageProperty.set(value)

    /** How the picture is laid into the space; written from outside, [PreviewFit.COVER] at first. */
    val fitProperty: ObjectProperty<PreviewFit> get() = viewModel.fit

    /** Value of [fitProperty]. */
    var fit: PreviewFit
        get() = fitProperty.get()
        set(value) = fitProperty.set(value)
}
