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
import javafx.beans.InvalidationListener
import javafx.application.Platform
import javafx.beans.binding.BooleanBinding
import javafx.css.PseudoClass
import javafx.event.ActionEvent
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.ContextMenu
import javafx.scene.control.MenuItem
import javafx.scene.control.SelectionMode
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.image.ImageView
import javafx.scene.input.ClipboardContent
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.DragEvent
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.input.TransferMode
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.util.ReentryGuard
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Shows the items of the view model in the tree, reports the choice of the user to the view model and applies the
 * selected item of the view model to the tree. The registration at the project model follows the screen state of the
 * component. A right click on a node selects it and opens the context menu of the FXML for it.
 *
 * A folder can be dragged onto another node, and the media the gallery drags can be dropped onto a node as well. A node
 * that can take what is dragged is highlighted; the drop is handed to the view model in a later step of the FX thread,
 * so a question of the caller does not run inside of the drag gesture.
 */
class ProjectTreeView : FxmlView<ProjectTreeViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var treProject: TreeView<ProjectTreeNode>

    @FXML
    private lateinit var mnuFolder: ContextMenu

    @FXML
    private lateinit var mniNew: MenuItem

    @FXML
    private lateinit var mniRename: MenuItem

    @FXML
    private lateinit var mniCut: MenuItem

    @FXML
    private lateinit var mniCopy: MenuItem

    @FXML
    private lateinit var mniPaste: MenuItem

    @FXML
    private lateinit var mniDelete: MenuItem

    @InjectViewModel
    private lateinit var viewModel: ProjectTreeViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    // Guards against the echo of the own selection into the tree.
    private val selectionGuard = ReentryGuard()

    // The node whose folder is dragged, `null` while nothing of this tree is dragged.
    private var dragged: TreeItem<ProjectTreeNode>? = null

    private val closedIcon by lazy { HocalIcons.image(ICON_CLOSED, ICON_SOURCE_SIZE) }
    private val openIcon by lazy { HocalIcons.image(ICON_OPEN, ICON_SOURCE_SIZE) }

    /** Called by the FXML loader; wires the tree to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        treProject.selectionModel.selectionMode = SelectionMode.SINGLE
        treProject.setCellFactory { Cell() }
        mniNew.disableProperty().bind(viewModel.changeDisabled)
        mniRename.disableProperty().bind(viewModel.renameEntryDisabled)
        mniCut.disableProperty().bind(viewModel.noFolderSelected)
        mniCopy.disableProperty().bind(viewModel.noFolderSelected)
        mniPaste.disableProperty().bind(viewModel.pasteDisabled)
        mniDelete.disableProperty().bind(viewModel.deleteEntryDisabled)
        obeyShortcuts()
        treProject.rootProperty().bind(viewModel.rootItem)

        treProject.selectionModel.selectedItemProperty().addListener { _, _, item ->
            selectionGuard.tryRun { viewModel.userSelected(item) }
        }
        viewModel.revision.addListener { _, _, _ -> applySelection() }

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }

    // While the tree has the focus, the shortcuts of its menu act on the selected node. The key is used up also while its
    // entry is disabled, so it never reaches what the window registers for the media.
    private fun obeyShortcuts() {
        val entries = listOf(mniRename, mniCut, mniCopy, mniPaste, mniDelete)
        treProject.addEventFilter(KeyEvent.KEY_PRESSED) { event ->
            val entry = entries.firstOrNull { it.accelerator.match(event) } ?: return@addEventFilter
            if (!entry.isDisable) entry.fire()
            event.consume()
        }
    }

    /** The entry "New" of the context menu; hands over to the handler the caller wrote, like the entries below. */
    @FXML
    private fun onNewEntry(event: ActionEvent) {
        viewModel.onNewFolder.get()?.handle(event)
    }

    @FXML
    private fun onRenameEntry(event: ActionEvent) {
        viewModel.onRenameFolder.get()?.handle(event)
    }

    @FXML
    private fun onCutEntry(event: ActionEvent) {
        viewModel.onCutFolder.get()?.handle(event)
    }

    @FXML
    private fun onCopyEntry(event: ActionEvent) {
        viewModel.onCopyFolder.get()?.handle(event)
    }

    @FXML
    private fun onPasteEntry(event: ActionEvent) {
        viewModel.onPaste.get()?.handle(event)
    }

    @FXML
    private fun onDeleteEntry(event: ActionEvent) {
        viewModel.onDeleteFolder.get()?.handle(event)
    }

    @FXML
    private fun onPropertiesEntry(event: ActionEvent) {
        viewModel.onShowProperties.get()?.handle(event)
    }

    // The menu acts on the selection, so the node under the mouse becomes it first. It opens at the mouse.
    private fun showContextMenu(cell: TreeCell<ProjectTreeNode>, event: ContextMenuEvent) {
        val item = cell.treeItem
        if (cell.isEmpty || item == null) return
        treProject.selectionModel.select(item)
        mnuFolder.hide()
        mnuFolder.show(cell, event.screenX, event.screenY)
        event.consume()
    }

    private fun startFolderDrag(cell: TreeCell<ProjectTreeNode>, event: MouseEvent) {
        val item = cell.treeItem ?: return
        val folder = item.value?.model as? ProjectFolderModel ?: return
        // While moving is forbidden, the folder can still be dragged out of the application.
        val movable = !viewModel.moveDisabled.get()
        if (event.button != MouseButton.PRIMARY || (!movable && viewModel.onDragOut.get() == null)) return
        dragged = item
        val content = ClipboardContent()
        content[DragFormats.OWN] = folder.name.orEmpty()
        if (movable) content[DragFormats.FOLDER] = folder.name.orEmpty()
        content.putDraggedOut(viewModel.dragOutFiles(folder))
        cell.startDragAndDrop(TransferMode.COPY, TransferMode.MOVE).setContent(content)
        event.consume()
    }

    private fun canDrop(cell: TreeCell<ProjectTreeNode>, event: DragEvent): Boolean {
        val target = cell.treeItem ?: return false
        if (cell.isEmpty) return false
        val board = event.dragboard
        if (!board.isOwn()) return !viewModel.importDisabled.get() && board.hasSupportedFiles()
        if (viewModel.moveDisabled.get()) return false
        return when {
            board.hasContent(DragFormats.FOLDER) -> dragged?.let { viewModel.canDropFolder(it, target) } == true
            board.hasContent(DragFormats.MEDIA) -> viewModel.canDropMedia(target)
            else -> false
        }
    }

    private fun dragOver(cell: TreeCell<ProjectTreeNode>, event: DragEvent) {
        val accepted = canDrop(cell, event)
        // Files from outside are copied into the project; "move" could make their source delete them.
        if (accepted) event.acceptTransferModes(if (event.dragboard.isOwn()) TransferMode.MOVE else TransferMode.COPY)
        cell.pseudoClassStateChanged(DROP_TARGET, accepted)
        event.consume()
    }

    private fun drop(cell: TreeCell<ProjectTreeNode>, event: DragEvent) {
        val accepted = canDrop(cell, event)
        if (accepted) {
            val target = cell.treeItem.value.model
            val folder = dragged?.value?.model as? ProjectFolderModel
            val media = event.dragboard.hasContent(DragFormats.MEDIA)
            val files = if (event.dragboard.isOwn()) emptyList() else event.dragboard.droppedFiles()
            Platform.runLater {
                when {
                    files.isNotEmpty() -> viewModel.dropFiles(files, target)
                    media -> viewModel.moveMedia(target)
                    else -> folder?.let { viewModel.moveFolder(it, target) }
                }
            }
        }
        event.isDropCompleted = accepted
        event.consume()
    }

    private fun applySelection() {
        val target = viewModel.selectedItem.get()
        // A node selected from outside has to be visible, for instance a folder that was moved into a closed one.
        generateSequence(target?.parent) { it.parent }.forEach { it.isExpanded = true }
        selectionGuard.runGuarded {
            val model = treProject.selectionModel
            if (target == null) {
                model.clearSelection()
            } else if (model.selectedItem !== target) {
                model.select(target)
            }
        }
    }

    private fun iconView(expanded: Boolean): ImageView =
        ImageView(if (expanded) openIcon else closedIcon).apply {
            fitWidth = ICON_SIZE
            fitHeight = ICON_SIZE
            isPreserveRatio = true
            isSmooth = true
            userData = if (expanded) ICON_OPEN else ICON_CLOSED
        }

    /** Cell of one node: the label of the node and an icon that follows the expanded state of its item. */
    private inner class Cell : TreeCell<ProjectTreeNode>() {
        private var tracked: TreeItem<ProjectTreeNode>? = null
        private val expandedListener = InvalidationListener { updateIcon() }

        init {
            addEventHandler(ContextMenuEvent.CONTEXT_MENU_REQUESTED) { showContextMenu(this, it) }
            setOnDragDetected { startFolderDrag(this, it) }
            setOnDragOver { dragOver(this, it) }
            setOnDragExited { pseudoClassStateChanged(DROP_TARGET, false) }
            setOnDragDropped { drop(this, it) }
            setOnDragDone { dragged = null }
        }

        override fun updateItem(item: ProjectTreeNode?, empty: Boolean) {
            super.updateItem(item, empty)
            tracked?.expandedProperty()?.removeListener(expandedListener)
            tracked = null
            textProperty().unbind()
            pseudoClassStateChanged(DROP_TARGET, false)
            if (empty || item == null) {
                text = null
                graphic = null
            } else {
                textProperty().bind(item.label)
                tracked = treeItem?.also { it.expandedProperty().addListener(expandedListener) }
                updateIcon()
            }
        }

        private fun updateIcon() {
            val current = treeItem
            if (current != null && !isEmpty) graphic = iconView(current.isExpanded)
        }
    }

    private companion object {
        val DROP_TARGET: PseudoClass = PseudoClass.getPseudoClass("drop-target")
        const val ICON_CLOSED = "folder"
        const val ICON_OPEN = "folder-open"
        const val ICON_SOURCE_SIZE = 32
        const val ICON_SIZE = 16.0
    }
}
