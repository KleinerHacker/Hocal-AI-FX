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
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.ObjectProperty
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.ui.component.provider.preview.MediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.util.ResourceBundle

/**
 * The preview of one media file (Component, View, ViewModel).
 *
 * The component owns no medium: [mediaProperty] is written from outside, `null` leaves the preview empty, and the
 * same component may be bound to another medium at any time. The preview follows the extension of the current
 * version, the last entry of the history, through the first of the [providers] that handles it. Its content lives
 * in `MediaPreviewView.fxml`; the integration happens via the component as a node.
 *
 * @param providers the providers in the order they are asked; the last one has to handle every extension
 */
class MediaPreview(providers: List<MediaPreviewProvider> = MediaPreviewProvider.standard()) : BorderPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and its registration would be lost.
    private val tuple: ViewTuple<MediaPreviewView, MediaPreviewViewModel>
    private val viewModel: MediaPreviewViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(MediaPreviewView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        viewModel.bindMediaPreviewProviders(providers)
    }

    /** The medium shown; written from outside, `null` shows nothing. The component never copies its data. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** How a picture is laid into the space; written from outside, [PreviewFit.COVER] by default. */
    val fitProperty: ObjectProperty<PreviewFit> get() = viewModel.fit
}
