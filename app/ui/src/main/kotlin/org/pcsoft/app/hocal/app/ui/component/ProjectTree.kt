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

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.ObjectProperty
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerProperty
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import java.util.ResourceBundle

/**
 * The tree of the folders of a project (Component, View, ViewModel).
 *
 * The project itself is the root of the tree, below it only folders are shown, never media files. The component
 * owns no data: it presents the property model of the project passed once to the constructor (the property model
 * itself is never exchanged, only the project inside it), and [selectedFolderProperty] carries the selected node in
 * both directions. Its content lives in `ProjectTreeView.fxml`; the integration happens via the component as a node.
 *
 * @param project the property model of the project; it is the root of the tree
 */
class ProjectTree(project: ProjectProperty) : BorderPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and its registration would be lost.
    private val tuple: ViewTuple<ProjectTreeView, ProjectTreeViewModel>
    private val viewModel: ProjectTreeViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(ProjectTreeView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        viewModel.bind(project)
    }

    /**
     * The selected node: the [ProjectProperty] for the project root, a folder model otherwise. Writing it from
     * outside selects the node.
     */
    fun selectedFolderProperty(): ObjectProperty<ProjectContainerProperty?> = viewModel.selectedFolder
}
