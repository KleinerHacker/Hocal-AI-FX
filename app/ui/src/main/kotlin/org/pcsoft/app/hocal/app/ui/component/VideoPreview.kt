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
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.BooleanProperty
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.component.provider.thumbnail.AnimatableThumbnail
import org.pcsoft.app.hocal.app.util.AnimatedPicture

/**
 * The preview of a video (Component, View, ViewModel): the first picture at rest; while [animatedProperty] is set and the
 * component can be seen, all pictures in an endless loop, at the rate the preview was made with. The picture fills the
 * space like every thumbnail.
 *
 * Only a component that can be seen decodes more than the first picture: one that is off screen or scrolled out of view
 * holds no other. Its content lives in `VideoPreviewView.fxml`.
 */
class VideoPreview : StackPane(), AnimatableThumbnail {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and the animation would never stop.
    private val tuple: ViewTuple<VideoPreviewView, VideoPreviewViewModel>
    private val viewModel: VideoPreviewViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(VideoPreviewView::class.java)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The pictures of the preview; written from outside, `null` shows nothing. */
    var picture: AnimatedPicture?
        get() = viewModel.picture.get()
        set(value) = viewModel.picture.set(value)

    override val animatedProperty: BooleanProperty get() = viewModel.animated

    /** Value of [animatedProperty]. */
    var animated: Boolean
        get() = animatedProperty.get()
        set(value) = animatedProperty.set(value)
}
