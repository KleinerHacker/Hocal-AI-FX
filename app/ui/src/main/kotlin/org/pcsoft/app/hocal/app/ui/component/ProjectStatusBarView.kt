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
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.layout.HBox
import org.controlsfx.control.StatusBar
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Binds the two labels to the texts of the view model. A running operation shows an indicator with its text, and the
 * background actions are handed to the queue button. The registration of the view model at the project follows the
 * screen state of the component.
 */
class ProjectStatusBarView : FxmlView<ProjectStatusBarViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: StatusBar

    @FXML
    private lateinit var lblTotal: Label

    @FXML
    private lateinit var lblFolder: Label

    @FXML
    private lateinit var boxJobs: HBox

    @FXML
    private lateinit var lblCurrent: Label

    @FXML
    private lateinit var btnQueue: TaskQueueButton

    @FXML
    private lateinit var lblGpuWarning: Label

    @FXML
    private lateinit var lblVideoWarning: Label

    @InjectViewModel
    private lateinit var viewModel: ProjectStatusBarViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    /** Called by the FXML loader; wires the labels to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblTotal.textProperty().bind(viewModel.totalText)
        lblFolder.textProperty().bind(viewModel.folderText)
        lblGpuWarning.visibleProperty().bind(viewModel.gpuAvailable.not())
        lblGpuWarning.managedProperty().bind(lblGpuWarning.visibleProperty())
        lblVideoWarning.visibleProperty().bind(viewModel.videoAvailable.not())
        lblVideoWarning.managedProperty().bind(lblVideoWarning.visibleProperty())
        // The bar names the running operation; a hidden node takes no room.
        boxJobs.visibleProperty().bind(viewModel.anyRunning)
        boxJobs.managedProperty().bind(viewModel.anyRunning)
        lblCurrent.textProperty().bind(viewModel.currentText)
        Bindings.bindContent(btnQueue.tasks, viewModel.tasks)
        btnQueue.onCancelProperty.bind(viewModel.onCancelTask)

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }
}
