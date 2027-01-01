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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.Node
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.util.isInView
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`). Shows the picture of the view model; the animation follows the screen
 * state of the component.
 */
class VideoPreviewView : FxmlView<VideoPreviewViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: StackPane

    @FXML
    private lateinit var picFrame: PictureView

    @InjectViewModel
    private lateinit var viewModel: VideoPreviewViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the animation would go on.
    private lateinit var showing: BooleanBinding

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        picFrame.imageProperty.bind(viewModel.frame)
        val root: Node = pnlRoot
        viewModel.inView = { root.isInView() }
        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }
}
