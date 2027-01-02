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
import javafx.collections.ObservableList
import javafx.scene.Node
import javafx.scene.control.TitledPane
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoOperationGroup
import java.util.ResourceBundle

/**
 * One pane of a panel of video operations (Component, View, ViewModel): the title of its group and the buttons of the
 * operations. Its content lives in `VideoOperationGroupPaneView.fxml`.
 */
class VideoOperationGroupPane : TitledPane() {
    private val viewModel: VideoOperationGroupPaneViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(VideoOperationGroupPaneView::class.java)
            .resourceBundle(ResourceBundle.getBundle("messages/bundle"))
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The group whose name the pane shows. */
    var group: VideoOperationGroup?
        get() = viewModel.group.get()
        set(value) = viewModel.group.set(value)

    /** The buttons of the operations, in the order they are shown. */
    val buttons: ObservableList<Node> get() = viewModel.buttons
}
