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
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.ReadOnlyStringWrapper
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Label
import javafx.scene.control.TableCell
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.layout.Pane
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.util.window
import org.pcsoft.app.hocal.app.util.toFileSize
import org.pcsoft.app.hocal.fx.model.MediaCategory
import org.pcsoft.app.hocal.fx.model.TypeStatistics
import java.net.URL
import java.util.ResourceBundle

/** View of the window of the folder properties; binds the labels and tables to the view model. */
class FolderPropertiesWindowView : FxmlView<FolderPropertiesWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: Pane

    @FXML
    private lateinit var lblFolders: Label

    @FXML
    private lateinit var lblMedia: Label

    @FXML
    private lateinit var lblCurrentSize: Label

    @FXML
    private lateinit var lblVersions: Label

    @FXML
    private lateinit var lblTotalSize: Label

    @FXML
    private lateinit var tblCurrent: TableView<TypeStatistics>

    @FXML
    private lateinit var colCurrentType: TableColumn<TypeStatistics, MediaCategory>

    @FXML
    private lateinit var colCurrentCount: TableColumn<TypeStatistics, String>

    @FXML
    private lateinit var colCurrentSize: TableColumn<TypeStatistics, String>

    @FXML
    private lateinit var tblVersions: TableView<TypeStatistics>

    @FXML
    private lateinit var colVersionType: TableColumn<TypeStatistics, MediaCategory>

    @FXML
    private lateinit var colVersionCount: TableColumn<TypeStatistics, String>

    @FXML
    private lateinit var colVersionSize: TableColumn<TypeStatistics, String>

    @InjectViewModel
    private lateinit var viewModel: FolderPropertiesWindowViewModel

    /** Called by the FXML loader; wires the controls to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        lblFolders.textProperty().bind(viewModel.folderCount)
        lblMedia.textProperty().bind(viewModel.mediaCount)
        lblCurrentSize.textProperty().bind(viewModel.currentSize)
        lblVersions.textProperty().bind(viewModel.versionCount)
        lblTotalSize.textProperty().bind(viewModel.totalSize)

        val bundle = requireNotNull(resources) { "The view is loaded with the bundle of the application" }
        show(colCurrentType, colCurrentCount, colCurrentSize, bundle)
        show(colVersionType, colVersionCount, colVersionSize, bundle)
        tblCurrent.itemsProperty().bind(viewModel.currentTypes)
        tblVersions.itemsProperty().bind(viewModel.versionTypes)
    }

    private fun show(
        type: TableColumn<TypeStatistics, MediaCategory>,
        count: TableColumn<TypeStatistics, String>,
        size: TableColumn<TypeStatistics, String>,
        bundle: ResourceBundle,
    ) {
        type.setCellValueFactory { ReadOnlyObjectWrapper(it.value.category) }
        type.setCellFactory { CategoryCell(bundle) }
        count.setCellValueFactory { ReadOnlyStringWrapper(it.value.count.toString()) }
        size.setCellValueFactory { ReadOnlyStringWrapper(it.value.size.toFileSize()) }
    }

    @FXML
    private fun onClose() {
        pnlRoot.window?.hide()
    }

    // The kind of the media of a row, as its icon and its name.
    private class CategoryCell(private val bundle: ResourceBundle) : TableCell<TypeStatistics, MediaCategory>() {
        private val icon = HocalIcon()

        override fun updateItem(item: MediaCategory?, empty: Boolean) {
            super.updateItem(item, empty)
            if (item == null || empty) {
                text = null
                graphic = null
                return
            }
            val key = item.name.lowercase()
            icon.name = "media-$key"
            graphic = icon
            text = bundle.getString("window.folderProperties.type.$key")
        }
    }
}
