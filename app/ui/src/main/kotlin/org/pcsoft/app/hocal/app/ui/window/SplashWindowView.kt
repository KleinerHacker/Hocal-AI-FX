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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.ProgressBar
import javafx.scene.layout.Pane
import javafx.scene.shape.Ellipse
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the splash; binds the status, moves the dots of the ring and runs the animation only while the splash is on
 * screen.
 */
class SplashWindowView : FxmlView<SplashWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var elpRing: Ellipse

    @FXML
    private lateinit var lblMessage: Label

    @FXML
    private lateinit var lblPercent: Label

    @FXML
    private lateinit var prgStartup: ProgressBar

    @InjectViewModel
    private lateinit var viewModel: SplashWindowViewModel

    // Kept as a field: a garbage collected binding stops notifying.
    private lateinit var showing: BooleanBinding

    override fun initialize(location: URL?, resources: ResourceBundle?) {
        // One phase moves every dot to the place of the next one, so the loop has no visible seam.
        elpRing.strokeDashOffsetProperty().bind(viewModel.ringPhase.multiply(-elpRing.strokeDashArray.sum()))

        lblMessage.textProperty().bind(viewModel.message)
        lblPercent.textProperty().bind(viewModel.percent)
        prgStartup.progressProperty().bind(viewModel.shownProgress)

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }
}
