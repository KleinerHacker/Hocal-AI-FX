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
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoOperation
import java.util.ResourceBundle

/**
 * The button of one video filter (Component, View, ViewModel): a large icon over the name of the filter. Pressing it
 * does nothing yet. Its content lives in `VideoFilterButtonView.fxml`.
 */
class VideoFilterButton : VBox() {
    private val viewModel: VideoFilterButtonViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(VideoFilterButtonView::class.java)
            .resourceBundle(ResourceBundle.getBundle("messages/bundle"))
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The operation the button stands for. */
    var operation: VideoOperation?
        get() = viewModel.operation.get()
        set(value) = viewModel.operation.set(value)
}
