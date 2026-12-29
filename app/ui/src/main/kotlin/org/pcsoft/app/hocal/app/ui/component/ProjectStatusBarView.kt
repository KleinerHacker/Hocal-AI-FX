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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.BooleanBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.layout.HBox
import org.controlsfx.control.PopOver
import org.controlsfx.control.StatusBar
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Binds the two labels to the texts of the view model. A running operation shows an indicator with its text; when several
 * run, the first is named and the others are counted (`+1`), and a click opens a popup with the list of all of them. The registration of the view model at the project follows
 * the screen state of the component.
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
    private lateinit var lblMore: Label

    @FXML
    private lateinit var popJobs: PopOver

    @FXML
    private lateinit var rowSaving: HBox

    @FXML
    private lateinit var rowImporting: HBox

    @FXML
    private lateinit var rowExporting: HBox

    @FXML
    private lateinit var lblGpuWarning: Label

    @InjectViewModel
    private lateinit var viewModel: ProjectStatusBarViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    /** The user clicked the running operation: the popup with the list of all running operations opens, or closes again. */
    @FXML
    private fun onJobsClicked() {
        if (popJobs.isShowing) popJobs.hide() else popJobs.show(boxJobs)
    }

    /** Called by the FXML loader; wires the labels to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblTotal.textProperty().bind(viewModel.totalText)
        lblFolder.textProperty().bind(viewModel.folderText)
        lblGpuWarning.visibleProperty().bind(viewModel.gpuAvailable.not())
        lblGpuWarning.managedProperty().bind(lblGpuWarning.visibleProperty())
        // The bar names the first running operation and counts the others; a hidden node takes no room.
        boxJobs.visibleProperty().bind(viewModel.anyRunning)
        boxJobs.managedProperty().bind(viewModel.anyRunning)
        lblCurrent.textProperty().bind(viewModel.currentText)
        lblMore.textProperty().bind(viewModel.moreText)
        lblMore.visibleProperty().bind(viewModel.moreVisible)
        lblMore.managedProperty().bind(viewModel.moreVisible)
        // The popup lists every running operation, one row each.
        for ((row, running) in listOf(rowSaving to viewModel.saving, rowImporting to viewModel.importing, rowExporting to viewModel.exporting)) {
            row.visibleProperty().bind(running)
            row.managedProperty().bind(running)
        }
        // A popup without a running operation would be empty, so it closes with the last one.
        viewModel.anyRunning.addListener { _, _, running -> if (!running) popJobs.hide() }

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }
}
