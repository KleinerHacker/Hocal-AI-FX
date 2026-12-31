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

package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.layout.Pane
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the content of the export collision alert: a list of the files that exist already. The list shows every file,
 * with a scroll bar once there are more than [MAX_ROWS]. It cannot be selected and cannot be focused: its cells ignore
 * the mouse, so only the scroll bar and the wheel work, and it takes no part in the focus traversal.
 */
class ExportCollisionDialogView : FxmlView<ExportCollisionDialogViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var lstFiles: ListView<String>

    @InjectViewModel
    private lateinit var viewModel: ExportCollisionDialogViewModel

    /** Called by the FXML loader; wires the list to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        Bindings.bindContent(lstFiles.items, viewModel.fileNames)
        lstFiles.setCellFactory {
            object : ListCell<String>() {
                init {
                    isMouseTransparent = true
                    isFocusTraversable = false
                }

                override fun updateItem(item: String?, empty: Boolean) {
                    super.updateItem(item, empty)
                    text = if (empty) null else item
                }
            }
        }
        // As high as its rows up to MAX_ROWS (plus the border), then the scroll bar takes over.
        lstFiles.prefHeightProperty().bind(
            Bindings.createDoubleBinding(
                { minOf(viewModel.fileNames.size, MAX_ROWS) * lstFiles.fixedCellSize + BORDER },
                viewModel.fileNames,
            ),
        )
    }

    internal companion object {
        /** The number of rows the list shows before it scrolls. */
        const val MAX_ROWS = 8

        private const val BORDER = 2.0
    }
}
