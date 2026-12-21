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
import javafx.beans.binding.Bindings
import javafx.beans.property.DoubleProperty
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.SplitPane
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import java.net.URL
import java.util.ResourceBundle

/**
 * View of the main window content; connects the components with the view model.
 *
 * Menu, toolbar (icons included) and all components are defined in the FXML. The components get their model and the
 * selection by bindings that this view sets up in [initialize]; the model is the one project of the [ProjectManager],
 * the selection starts at its root.
 */
class MainWindowView : FxmlView<MainWindowViewModel>, Initializable {
    @FXML
    private lateinit var tree: ProjectTree

    @FXML
    private lateinit var gallery: Gallery

    @FXML
    private lateinit var statusBar: ProjectStatusBar

    @FXML
    private lateinit var splMain: SplitPane

    @InjectViewModel
    private lateinit var viewModel: MainWindowViewModel

    /**
     * The position of the divider between the project tree and the gallery, from `0.0` to `1.0`; the window reads it to
     * remember it and sets it when it restores the remembered state.
     */
    internal val dividerPosition: DoubleProperty
        get() = splMain.dividers[0].positionProperty()

    /** Called by the FXML loader; binds the components to the model of the project and to the selection. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        viewModel.projectFile.bind(ProjectManager.projectFileProperty)
        // The selection starts at the project root, which is the selection whenever no folder is chosen.
        viewModel.selectedFolder.set(ProjectManager.projectProperty)
        // The project first: the tree is built when it gets its model, and its selection needs that tree. The project
        // of the manager is the same object for the whole run, so the binding has no dependencies.
        val project = Bindings.createObjectBinding<ProjectContainerModel?>({ ProjectManager.projectProperty })
        tree.projectProperty().bind(project)
        statusBar.projectProperty().bind(project)
        // The tree owns the selection while the user works with it; the view model keeps the one selection of the
        // window, which the gallery shows and the status bar counts.
        tree.selectedFolderProperty().bindBidirectional(viewModel.selectedFolder)
        gallery.folderProperty().bind(viewModel.selectedFolder)
        statusBar.selectedFolderProperty().bind(viewModel.selectedFolder)
    }

    @FXML
    private fun onNew() {
        viewModel.newProject()
    }

    @FXML
    private fun onExit() {
        viewModel.exit()
    }
}
