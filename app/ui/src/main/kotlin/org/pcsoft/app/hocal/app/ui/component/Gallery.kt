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
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerProperty
import java.util.ResourceBundle

/**
 * The gallery of the media of one container (Component, View, ViewModel).
 *
 * The component owns no project state: [folderProperty] is written from outside with the project root or a folder,
 * and it shows one tile per medium that lies directly in that container; media of sub folders are not shown. Its
 * content lives in `GalleryView.fxml`; the integration happens via the component as a node.
 */
class Gallery : BorderPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and its registration would be lost.
    private val tuple: ViewTuple<GalleryView, GalleryViewModel>
    private val viewModel: GalleryViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(GalleryView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
    }

    /** The container whose media are shown; written from outside, `null` shows the hint. The component never copies its data. */
    fun folderProperty(): ObjectProperty<ProjectContainerProperty?> = viewModel.folder
}
