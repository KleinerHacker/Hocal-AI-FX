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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.ReadOnlyIntegerProperty
import javafx.beans.property.ReadOnlyIntegerWrapper
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.control.TreeItem
import org.pcsoft.app.hocal.app.ui.util.ReentryGuard
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import java.util.HashMap
import java.util.ResourceBundle
import java.nio.file.Path

/**
 * View model of the project tree.
 *
 * Holds the model of the project, which the caller binds to [projectModel], the selected node, and the tree items that
 * only present the folders of the model. The project model is never exchanged; only the project inside it
 * is. Items are matched with the models by object identity, never by value. While the component is on screen the
 * view model listens to the project model and keeps the items in step.
 *
 * The view model owns the whole selection logic: it writes [selectedFolder] itself on a choice of the user, falls
 * back to the project root if the selection is no longer part of the tree, and ignores selection events that the
 * update of the items causes.
 */
class ProjectTreeViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private val rootItemWrapper = ReadOnlyObjectWrapper<TreeItem<ProjectTreeNode>?>(this, "rootItem")
    private val selectedItemWrapper = ReadOnlyObjectWrapper<TreeItem<ProjectTreeNode>?>(this, "selectedItem")
    private val revisionWrapper = ReadOnlyIntegerWrapper(this, "revision")

    /**
     * The selected node, the project model for the root; writable from outside. A node that is not part of the
     * tree is replaced by the project root on writing.
     */
    val selectedFolder: ObjectProperty<ProjectContainerModel?> =
        object : SimpleObjectProperty<ProjectContainerModel?>(this@ProjectTreeViewModel, "selectedFolder") {
            override fun set(newValue: ProjectContainerModel?) {
                super.set(validSelection(newValue))
            }
        }

    /**
     * Root item of the tree; read-only. It is `null` only until [bind] was called and is the same item for the
     * whole life of the view model afterwards.
     */
    val rootItem: ReadOnlyObjectProperty<TreeItem<ProjectTreeNode>?> = rootItemWrapper.readOnlyProperty

    /** The item that belongs to [selectedFolder], `null` if nothing is selected; derived and read-only. */
    val selectedItem: ReadOnlyObjectProperty<TreeItem<ProjectTreeNode>?> = selectedItemWrapper.readOnlyProperty

    /**
     * Counts the completed updates of tree and selection, every trigger exactly once; the view restores its
     * selection from [selectedItem] on it.
     */
    val revision: ReadOnlyIntegerProperty = revisionWrapper.readOnlyProperty

    /**
     * The model of the project, the root of the tree; written from outside, the caller binds it. It is taken once,
     * when it gets its value: the tree is built and the project root is selected. The model itself is never
     * exchanged, only the project inside it.
     */
    val projectModel: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "projectModel")

    /**
     * The name of the project, shown as the text of the project root; written from outside, the caller binds it. The
     * project has no name of its own: it is the name of its file. Empty or `null` shows the default text.
     */
    val projectName: StringProperty = SimpleStringProperty(this, "projectName")

    /** Whether the project has unsaved changes, which the project root shows by an asterisk; written from outside, the caller binds it. */
    val modified: BooleanProperty = SimpleBooleanProperty(this, "modified")

    /** Whether "New" and "Rename" of the context menu must not be used; written from outside. */
    val changeDisabled: BooleanProperty = SimpleBooleanProperty(this, "changeDisabled")

    /** Whether "Paste" of the context menu must not be used; written from outside. */
    val pasteDisabled: BooleanProperty = SimpleBooleanProperty(this, "pasteDisabled")

    /** Whether "Delete" of the context menu must not be used; written from outside. */
    val deleteDisabled: BooleanProperty = SimpleBooleanProperty(this, "deleteDisabled")

    /** `true` while no folder is selected: the project root can neither be renamed, cut, copied nor deleted. */
    val noFolderSelected: BooleanBinding =
        Bindings.createBooleanBinding({ selectedFolder.get() !is ProjectFolderModel }, selectedFolder)

    /** `true` while "Rename" is disabled. */
    val renameEntryDisabled: BooleanBinding = changeDisabled.or(noFolderSelected)

    /** `true` while "Delete" is disabled. */
    val deleteEntryDisabled: BooleanBinding = deleteDisabled.or(noFolderSelected)

    /** Whether nothing may be moved by dragging; written from outside. */
    val moveDisabled: BooleanProperty = SimpleBooleanProperty(this, "moveDisabled")

    /** Asks the caller for the files of a folder that is dragged. */
    val onDragOut: ObjectProperty<EventHandler<DragOutEvent>?> = SimpleObjectProperty(this, "onDragOut")

    /** Whether no files may be dropped from outside; written from outside. */
    val importDisabled: BooleanProperty = SimpleBooleanProperty(this, "importDisabled")

    /** What the caller does when files from outside are dropped onto a node. */
    val onDropFiles: ObjectProperty<EventHandler<FilesDropEvent>?> = SimpleObjectProperty(this, "onDropFiles")

    /** What the caller does when a folder is dropped onto a node. */
    val onMoveFolder: ObjectProperty<EventHandler<FolderMoveEvent>?> = SimpleObjectProperty(this, "onMoveFolder")

    /** What the caller does when media are dropped onto a node. */
    val onMoveMedia: ObjectProperty<EventHandler<MediaMoveEvent>?> = SimpleObjectProperty(this, "onMoveMedia")

    /** What the caller does on "New" of the context menu. */
    val onNewFolder: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onNewFolder")

    /** What the caller does on "Rename" of the context menu. */
    val onRenameFolder: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onRenameFolder")

    /** What the caller does on "Cut" of the context menu. */
    val onCutFolder: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onCutFolder")

    /** What the caller does on "Copy" of the context menu. */
    val onCopyFolder: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onCopyFolder")

    /** What the caller does on "Paste" of the context menu. */
    val onPaste: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onPaste")

    /** What the caller does on "Delete" of the context menu. */
    val onDeleteFolder: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onDeleteFolder")

    /** What the caller does on "Properties" of the context menu. */
    val onShowProperties: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onShowProperties")

    private val items = HashMap<ProjectContainerModel, TreeItem<ProjectTreeNode>>()
    private lateinit var project: ProjectContainerModel
    private lateinit var root: TreeItem<ProjectTreeNode>
    private var registered = false
    private var shown = false
    private val syncGuard = ReentryGuard()

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { runOnFxThread { sync() } }

    init {
        selectedFolder.addListener { _, _, _ -> syncGuard.tryRun { publish() } }
        projectModel.addListener { _, _, model -> if (model != null) attach(model) }
    }

    /**
     * Takes the model of the project, builds the tree and selects the project root. Registers at the model at once
     * if the component is already on screen.
     */
    private fun attach(model: ProjectContainerModel) {
        project = model
        root = newItem(model).also { it.isExpanded = true }
        rebuild()
        // The root is handed to the tree view after its children are complete, so the view receives the finished
        // tree at once. Then the project root becomes the selection, which publishes it.
        rootItemWrapper.set(root)
        selectedFolder.set(model)
        if (shown) register()
    }

    /**
     * The component came on screen: registers at the model and builds the items from its current state, because
     * the model may have changed while the component was hidden.
     */
    fun onShow() {
        runOnFxThread {
            if (!shown) {
                shown = true
                register()
                sync()
            }
        }
    }

    /** The component left the screen: releases the registration at the model. */
    fun onHide() {
        runOnFxThread {
            shown = false
            unregister()
        }
    }

    /**
     * Whether the folder of [source] can be dropped onto [target]: not onto itself, not onto a node below it and not
     * onto the node it lies in already.
     */
    fun canDropFolder(source: TreeItem<ProjectTreeNode>, target: TreeItem<ProjectTreeNode>): Boolean =
        target !== source.parent && generateSequence(target) { it.parent }.none { it === source }

    /** Whether media can be dropped onto [target]: not onto the selected node, whose media they are. */
    fun canDropMedia(target: TreeItem<ProjectTreeNode>): Boolean = target.value.model !== selectedFolder.get()

    /** Hands the drop of [folder] onto [target] to the caller. */
    fun moveFolder(folder: ProjectFolderModel, target: ProjectContainerModel) {
        onMoveFolder.get()?.handle(FolderMoveEvent(folder, target))
    }

    /** Hands the drop of the dragged media onto [target] to the caller. */
    fun moveMedia(target: ProjectContainerModel) {
        onMoveMedia.get()?.handle(MediaMoveEvent(target))
    }

    /** The files that stand for [folder] outside of the application, as the caller answers. */
    fun dragOutFiles(folder: ProjectFolderModel): List<Path> =
        DragOutEvent(emptyList(), folder).also { onDragOut.get()?.handle(it) }.files

    /** Hands the drop of [files] from outside onto [target] to the caller. */
    fun dropFiles(files: List<Path>, target: ProjectContainerModel) {
        onDropFiles.get()?.handle(FilesDropEvent(files, target))
    }

    /**
     * The user chose [item] in the tree; `null` clears the choice. Choices made while the items are being updated
     * are echoes of that update and are ignored.
     */
    fun userSelected(item: TreeItem<ProjectTreeNode>?) {
        syncGuard.tryRun { selectedFolder.set(item?.value?.model) }
    }

    private fun register() {
        if (!registered && ::project.isInitialized) {
            project.addListener(modelListener)
            registered = true
        }
    }

    private fun unregister() {
        if (registered) {
            project.removeListener(modelListener)
            registered = false
        }
    }

    /** The single fallback rule: a node that is not part of the tree becomes the project root. */
    private fun validSelection(candidate: ProjectContainerModel?): ProjectContainerModel? =
        if (candidate != null && !items.containsKey(candidate)) project else candidate

    private fun publish() {
        selectedItemWrapper.set(selectedFolder.get()?.let { items[it] })
        revisionWrapper.set(revisionWrapper.get() + 1)
    }

    /**
     * Rebuilds the model -> item map and the children of the root from the current state of the project model.
     * The map is built from scratch while walking down the model, so the items of folders that no longer exist
     * are not carried along. `items` (the old map) is read meanwhile by `syncChildren` to find the items that can
     * be kept.
     */
    private fun rebuild() {
        val next = HashMap<ProjectContainerModel, TreeItem<ProjectTreeNode>>()
        next[project] = root
        syncChildren(root, next)
        items.clear()
        items.putAll(next)
    }

    /**
     * Brings the tree items in line with the current state of the project model.
     *
     * The tree items are only a picture of the model. This method never builds the picture from scratch if it can
     * avoid it: an item that still belongs to the same model object is kept, so that its expanded state (and the
     * selection that points at it) survives a change somewhere else in the project. The root item is always the
     * same, because the project model is never exchanged.
     */
    private fun sync() {
        // While the items are changed, the tree view fires selection events of its own (a removed child). They
        // are no choice of the user. The guard makes `userSelected` and the `selectedFolder` listener skip them,
        // so the selection is corrected once at the end of this method and not on the way.
        syncGuard.runGuarded {
            rebuild()
            // A selected folder that is gone from the tree falls back to the project root (for instance after the
            // project inside the model was exchanged). The setter applies the rule under the guard,
            // so it is not published twice.
            selectedFolder.set(selectedFolder.get())
        }
        // Exactly one notification per update, outside of the guard: `selectedItem` is set first, then `revision`
        // counts up. The view restores its selection from it, which the `children.setAll` of the update may have
        // cleared in the tree view.
        publish()
    }

    private fun newItem(model: ProjectContainerModel): TreeItem<ProjectTreeNode> =
        TreeItem(ProjectTreeNode(model, projectName, resources.getString("component.projectTree.root"), modified))

    private fun syncChildren(
        parent: TreeItem<ProjectTreeNode>,
        next: HashMap<ProjectContainerModel, TreeItem<ProjectTreeNode>>,
    ) {
        val desired = parent.value.model.folderModels.map { model ->
            val existing = items[model]
            val item = if (existing != null && existing.parent === parent) existing else newItem(model)
            next[model] = item
            item
        }
        val children = parent.children
        val same = children.size == desired.size && desired.indices.all { children[it] === desired[it] }
        if (!same) children.setAll(desired)
        desired.forEach { syncChildren(it, next) }
    }
}
