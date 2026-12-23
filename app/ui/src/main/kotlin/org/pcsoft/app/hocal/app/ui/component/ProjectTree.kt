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
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.StringProperty
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import java.util.ResourceBundle

/**
 * The tree of the folders of a project (Component, View, ViewModel).
 *
 * The project itself is the root of the tree, below it only folders are shown, never media files. The component
 * owns no data: it presents the model of the project that the caller binds to [projectProperty] (the model
 * itself is never exchanged, only the project inside it), and [selectedFolderProperty] carries the selected node in
 * both directions. Its content lives in `ProjectTreeView.fxml`; the integration happens via the component as a node.
 */
class ProjectTree : BorderPane() {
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
    }

    /**
     * The model of the project, the root of the tree; written from outside, the caller binds it. The tree is built
     * when it gets its value.
     */
    fun projectProperty(): ObjectProperty<ProjectContainerModel?> = viewModel.projectModel

    /**
     * The name of the project, shown as the text of the project root; written from outside, the caller binds it. The
     * project has no name of its own, so the caller hands in the name of its file. Without a name the root shows the
     * default text.
     */
    fun projectNameProperty(): StringProperty = viewModel.projectName

    /**
     * Whether the project has unsaved changes; written from outside, the caller binds it. The text of the project root
     * shows it by an asterisk behind the name.
     */
    fun modifiedProperty(): BooleanProperty = viewModel.modified

    /**
     * The selected node: the project model for the project root, a folder model otherwise. Writing it from
     * outside selects the node.
     */
    fun selectedFolderProperty(): ObjectProperty<ProjectContainerModel?> = viewModel.selectedFolder
}
