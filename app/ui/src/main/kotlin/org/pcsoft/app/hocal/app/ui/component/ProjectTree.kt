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

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.StringProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler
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
 *
 * A right click on a node selects it and opens the context menu of the folders; a click beside the nodes opens none.
 * A folder can be dragged onto another node, and the media of a [Gallery] can be dropped onto a node, unless
 * [moveDisabledProperty] forbids it; a folder cannot go onto itself, below itself or where it lies, and media not onto
 * the selected node. Image files from outside can be dropped onto a node too, unless [importDisabledProperty] forbids it.
 * A dragged folder can be dropped outside of the application as the directory [onDragOutProperty] answers with.
 * The component changes nothing itself: every entry is handed to the caller, which acts on the selected node. The
 * project root can neither be renamed, cut, copied nor deleted, so these entries are disabled for it; "New", "Paste"
 * and "Delete" follow [changeDisabledProperty], [pasteDisabledProperty] and [deleteDisabledProperty] as well.
 *
 * While the tree has the focus, F2, Ctrl+X, Ctrl+C, Ctrl+V and Delete do what "Rename", "Cut", "Copy", "Paste" and
 * "Delete" of the menu do for the selected node; the keys go no further, also while their entry is disabled.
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
    val projectProperty: ObjectProperty<ProjectContainerModel?> get() = viewModel.projectModel

    /**
     * The name of the project, shown as the text of the project root; written from outside, the caller binds it. The
     * project has no name of its own, so the caller hands in the name of its file. Without a name the root shows the
     * default text.
     */
    val projectNameProperty: StringProperty get() = viewModel.projectName

    /**
     * Whether the project has unsaved changes; written from outside, the caller binds it. The text of the project root
     * shows it by an asterisk behind the name.
     */
    val modifiedProperty: BooleanProperty get() = viewModel.modified

    /**
     * The selected node: the project model for the project root, a folder model otherwise. Writing it from
     * outside selects the node.
     */
    val selectedFolderProperty: ObjectProperty<ProjectContainerModel?> get() = viewModel.selectedFolder

    /**
     * Asks for the files of the folder the user starts to drag, so it can be dropped outside of the application;
     * written from outside, like [onNewFolderProperty].
     */
    val onDragOutProperty: ObjectProperty<EventHandler<DragOutEvent>?> get() = viewModel.onDragOut

    /** Value of [onDragOutProperty]; the setter is the way an FXML file reaches the property. */
    var onDragOut: EventHandler<DragOutEvent>?
        get() = onDragOutProperty.get()
        set(value) = onDragOutProperty.set(value)

    /** Whether no files may be dropped from outside; written from outside, the caller binds it. */
    val importDisabledProperty: BooleanProperty get() = viewModel.importDisabled

    /**
     * What happens when the user drops files from outside onto a node; written from outside, like [onNewFolderProperty].
     */
    val onDropFilesProperty: ObjectProperty<EventHandler<FilesDropEvent>?> get() = viewModel.onDropFiles

    /** Value of [onDropFilesProperty]; the setter is the way an FXML file reaches the property. */
    var onDropFiles: EventHandler<FilesDropEvent>?
        get() = onDropFilesProperty.get()
        set(value) = onDropFilesProperty.set(value)

    /** Whether nothing may be moved by dragging; written from outside, the caller binds it. */
    val moveDisabledProperty: BooleanProperty get() = viewModel.moveDisabled

    /** What happens when the user drops a folder onto a node; written from outside, like [onNewFolderProperty]. */
    val onMoveFolderProperty: ObjectProperty<EventHandler<FolderMoveEvent>?> get() = viewModel.onMoveFolder

    /** Value of [onMoveFolderProperty]; the setter is the way an FXML file reaches the property. */
    var onMoveFolder: EventHandler<FolderMoveEvent>?
        get() = onMoveFolderProperty.get()
        set(value) = onMoveFolderProperty.set(value)

    /** What happens when the user drops media onto a node; written from outside, like [onNewFolderProperty]. */
    val onMoveMediaProperty: ObjectProperty<EventHandler<MediaMoveEvent>?> get() = viewModel.onMoveMedia

    /** Value of [onMoveMediaProperty]; the setter is the way an FXML file reaches the property. */
    var onMoveMedia: EventHandler<MediaMoveEvent>?
        get() = onMoveMediaProperty.get()
        set(value) = onMoveMediaProperty.set(value)

    /** Whether "New" and "Rename" of the context menu are disabled; written from outside, the caller binds it. */
    val changeDisabledProperty: BooleanProperty get() = viewModel.changeDisabled

    /** Whether "Paste" of the context menu is disabled; written from outside, the caller binds it. */
    val pasteDisabledProperty: BooleanProperty get() = viewModel.pasteDisabled

    /** Whether "Delete" of the context menu is disabled; written from outside, the caller binds it. */
    val deleteDisabledProperty: BooleanProperty get() = viewModel.deleteDisabled

    /** What happens when the user chooses "New" in the context menu of the folders; written from outside. */
    val onNewFolderProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onNewFolder

    /** Value of [onNewFolderProperty]; the setter is the way an FXML file reaches the property. */
    var onNewFolder: EventHandler<ActionEvent>?
        get() = onNewFolderProperty.get()
        set(value) = onNewFolderProperty.set(value)

    /** What happens when the user chooses "Rename" in the context menu of the folders; written from outside. */
    val onRenameFolderProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onRenameFolder

    /** Value of [onRenameFolderProperty]; the setter is the way an FXML file reaches the property. */
    var onRenameFolder: EventHandler<ActionEvent>?
        get() = onRenameFolderProperty.get()
        set(value) = onRenameFolderProperty.set(value)

    /** What happens when the user chooses "Cut" in the context menu of the folders; written from outside. */
    val onCutFolderProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onCutFolder

    /** Value of [onCutFolderProperty]; the setter is the way an FXML file reaches the property. */
    var onCutFolder: EventHandler<ActionEvent>?
        get() = onCutFolderProperty.get()
        set(value) = onCutFolderProperty.set(value)

    /** What happens when the user chooses "Copy" in the context menu of the folders; written from outside. */
    val onCopyFolderProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onCopyFolder

    /** Value of [onCopyFolderProperty]; the setter is the way an FXML file reaches the property. */
    var onCopyFolder: EventHandler<ActionEvent>?
        get() = onCopyFolderProperty.get()
        set(value) = onCopyFolderProperty.set(value)

    /** What happens when the user chooses "Paste" in the context menu of the folders; written from outside. */
    val onPasteProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onPaste

    /** Value of [onPasteProperty]; the setter is the way an FXML file reaches the property. */
    var onPaste: EventHandler<ActionEvent>?
        get() = onPasteProperty.get()
        set(value) = onPasteProperty.set(value)

    /** What happens when the user chooses "Delete" in the context menu of the folders; written from outside. */
    val onDeleteFolderProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onDeleteFolder

    /** Value of [onDeleteFolderProperty]; the setter is the way an FXML file reaches the property. */
    var onDeleteFolder: EventHandler<ActionEvent>?
        get() = onDeleteFolderProperty.get()
        set(value) = onDeleteFolderProperty.set(value)

    /** What happens when the user chooses "Properties" in the context menu of the folders; written from outside. */
    val onShowPropertiesProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onShowProperties

    /** Value of [onShowPropertiesProperty]; the setter is the way an FXML file reaches the property. */
    var onShowProperties: EventHandler<ActionEvent>?
        get() = onShowPropertiesProperty.get()
        set(value) = onShowPropertiesProperty.set(value)
}
