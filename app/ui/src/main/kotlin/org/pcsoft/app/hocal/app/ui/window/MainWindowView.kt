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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.control.MenuItem
import javafx.scene.control.SplitPane
import javafx.scene.control.Tooltip
import javafx.scene.image.ImageView
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the main window content; wires its controls and components to the view model.
 *
 * The menu and the toolbar present the same actions of the view model. The tree, the gallery and the status bar take
 * their model as constructor argument, so they are created here in code and not through the FXML.
 */
class MainWindowView : FxmlView<MainWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var splMain: SplitPane

    @FXML
    private lateinit var mniNew: MenuItem

    @FXML
    private lateinit var mniOpen: MenuItem

    @FXML
    private lateinit var mniSave: MenuItem

    @FXML
    private lateinit var mniSaveAs: MenuItem

    @FXML
    private lateinit var mniExit: MenuItem

    @FXML
    private lateinit var mniExport: MenuItem

    @FXML
    private lateinit var mniImport: MenuItem

    @FXML
    private lateinit var btnOpen: Button

    @FXML
    private lateinit var btnSave: Button

    @FXML
    private lateinit var btnExport: Button

    @FXML
    private lateinit var btnImport: Button

    @InjectViewModel
    private lateinit var viewModel: MainWindowViewModel

    /** Called by the FXML loader; shows the actions and builds the components as soon as the regions exist. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        with(viewModel) {
            present(mniNew, newAction)
            present(mniOpen, openAction)
            present(mniSave, saveAction)
            present(mniSaveAs, saveAsAction)
            present(mniExit, exitAction)
            present(mniExport, exportAction)
            present(mniImport, importAction)
            present(btnOpen, openAction)
            present(btnSave, saveAction)
            present(btnExport, exportAction)
            present(btnImport, importAction)
        }

        // The tree owns the selection while the user works with it; the view model keeps the one selection of the
        // window, which the gallery shows and the status bar counts.
        val tree = ProjectTree(viewModel.project)
        tree.selectedFolderProperty().bindBidirectional(viewModel.selectedFolder)
        val gallery = Gallery()
        gallery.folderProperty().bind(viewModel.selectedFolder)
        splMain.items.setAll(tree, gallery)
        // The tree keeps its width when the window grows; the gallery takes the room.
        SplitPane.setResizableWithParent(tree, false)
        pnlRoot.bottom = ProjectStatusBar(viewModel.project, viewModel.selectedFolder)
    }

    private fun present(item: MenuItem, action: MainWindowAction) {
        item.textProperty().bind(action.text)
        item.graphic = icon(action)
        item.accelerator = action.accelerator
        item.disableProperty().bind(action.disabled)
        item.setOnAction { action.run() }
    }

    private fun present(button: Button, action: MainWindowAction) {
        button.graphic = icon(action)
        button.tooltip = Tooltip().also { it.textProperty().bind(action.text) }
        button.disableProperty().bind(action.disabled)
        button.setOnAction { action.run() }
    }

    /** The icons are stored at 32 px and shown at 16 px, so they stay sharp on screens of a high resolution. */
    private fun icon(action: MainWindowAction): ImageView =
        ImageView(HocalIcons.image(action.icon, ICON_FILE_SIZE)).also {
            it.fitWidth = ICON_SIZE
            it.fitHeight = ICON_SIZE
            it.isPreserveRatio = true
            it.isSmooth = true
        }

    private companion object {
        const val ICON_FILE_SIZE = 32
        const val ICON_SIZE = 16.0
    }
}
