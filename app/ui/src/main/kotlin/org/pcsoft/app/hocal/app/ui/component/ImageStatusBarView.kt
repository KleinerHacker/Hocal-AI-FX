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
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.Separator
import java.net.URL
import java.util.ResourceBundle

/** View living in the component itself (`fx:root`); it binds the labels and the queue button to the view model. */
class ImageStatusBarView : FxmlView<ImageStatusBarViewModel>, Initializable {
    @FXML
    private lateinit var lblResolution: Label

    @FXML
    private lateinit var lblDuration: Label

    @FXML
    private lateinit var sepDuration: Separator

    @FXML
    private lateinit var lblSize: Label

    @FXML
    private lateinit var sepZoom: Separator

    @FXML
    private lateinit var lblZoom: Label

    @FXML
    private lateinit var lblGpuWarning: Label

    @FXML
    private lateinit var sepGpu: Separator

    @FXML
    private lateinit var lblHistory: Label

    @FXML
    private lateinit var lblTotalSize: Label

    @FXML
    private lateinit var sepTasks: Separator

    @FXML
    private lateinit var btnQueue: TaskQueueButton

    @InjectViewModel
    private lateinit var viewModel: ImageStatusBarViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblResolution.textProperty().bind(viewModel.resolutionText)
        lblDuration.textProperty().bind(viewModel.durationText)
        lblDuration.visibleProperty().bind(viewModel.video)
        lblDuration.managedProperty().bind(viewModel.video)
        sepDuration.visibleProperty().bind(viewModel.video)
        sepDuration.managedProperty().bind(viewModel.video)
        lblZoom.visibleProperty().bind(viewModel.video.not())
        lblZoom.managedProperty().bind(lblZoom.visibleProperty())
        sepZoom.visibleProperty().bind(lblZoom.visibleProperty())
        sepZoom.managedProperty().bind(lblZoom.visibleProperty())
        lblSize.textProperty().bind(viewModel.sizeText)
        lblZoom.textProperty().bind(viewModel.zoomText)
        lblHistory.textProperty().bind(viewModel.historyText)
        lblTotalSize.textProperty().bind(viewModel.totalSizeText)
        lblGpuWarning.visibleProperty().bind(viewModel.gpuAvailable.not())
        lblGpuWarning.managedProperty().bind(lblGpuWarning.visibleProperty())
        sepGpu.visibleProperty().bind(lblGpuWarning.visibleProperty())
        sepGpu.managedProperty().bind(lblGpuWarning.visibleProperty())
        Bindings.bindContent(btnQueue.tasks, viewModel.ownTasks)
        btnQueue.onCancelProperty.bind(viewModel.onCancelTask)
        sepTasks.visibleProperty().bind(btnQueue.visibleProperty())
        sepTasks.managedProperty().bind(btnQueue.visibleProperty())
    }
}
