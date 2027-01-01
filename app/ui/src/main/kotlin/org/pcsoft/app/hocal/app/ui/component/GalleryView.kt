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
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.application.Platform
import javafx.beans.binding.DoubleBinding
import javafx.collections.ListChangeListener
import javafx.css.PseudoClass
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.Node
import javafx.event.ActionEvent
import javafx.scene.input.ClipboardContent
import javafx.scene.input.TransferMode
import javafx.scene.control.ContextMenu
import javafx.scene.control.Label
import javafx.scene.control.MenuItem
import javafx.scene.control.ScrollBar
import javafx.scene.control.ScrollPane
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.DragEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.FlowPane
import org.pcsoft.app.hocal.app.ui.util.showingBinding
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.net.URL
import java.util.HashMap
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Shows one [GalleryItem] per medium of the view model in a flow layout that wraps at the width of a vertically
 * scrolling pane, or the hint while there is nothing to show. Every medium keeps its item as long as it is in the
 * list. The registration at the model follows the screen state of the component. The layout size of a tile is
 * [ITEM_WIDTH] x [ITEM_HEIGHT] times the tile scale of the view model.
 *
 * A click on a tile selects it (Ctrl toggles it, Shift selects the range), a click on empty space clears the
 * selection, and a right click on a tile opens the context menu of the FXML for the selection; every tile shows whether it is in the selection of the view model through a binding.
 *
 * Dragging a tile drags the selection; a tile outside of it becomes the selection first. Pressing a selected tile keeps
 * the selection, so several media can be dragged; the click on it without a drag makes it the only selected one.
 *
 * Image files dragged in from outside are accepted on the whole gallery while it shows a container; its border marks it.
 */
class GalleryView : FxmlView<GalleryViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var scrMedia: ScrollPane

    @FXML
    private lateinit var flwMedia: FlowPane

    @FXML
    private lateinit var lblEmpty: Label

    @FXML
    private lateinit var mnuTile: ContextMenu

    @FXML
    private lateinit var mniExport: MenuItem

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
    private lateinit var viewModel: GalleryViewModel

    // Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
    private lateinit var showing: BooleanBinding

    private val tiles = HashMap<ProjectMediaModel, GalleryItem>()

    // The layout size of every tile, following the scale of the view model.
    private lateinit var tileWidth: DoubleBinding
    private lateinit var tileHeight: DoubleBinding

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        tileWidth = viewModel.tileScale.multiply(ITEM_WIDTH)
        tileHeight = viewModel.tileScale.multiply(ITEM_HEIGHT)

        // The list belongs to the view model, so this listener needs no screen state.
        viewModel.items.addListener(ListChangeListener { syncTiles() })

        mniExport.disableProperty().bind(viewModel.exportDisabled)
        mniDelete.disableProperty().bind(viewModel.deleteDisabled)
        val nothingSelected = Bindings.isEmpty(viewModel.selection)
        mniCut.disableProperty().bind(nothingSelected)
        mniCopy.disableProperty().bind(nothingSelected)
        mniPaste.disableProperty().bind(viewModel.pasteDisabled)
        mniRename.disableProperty().bind(viewModel.renameDisabled.or(Bindings.size(viewModel.selection).isNotEqualTo(1)))

        scrMedia.visibleProperty().bind(viewModel.empty.not())
        scrMedia.managedProperty().bind(scrMedia.visibleProperty())
        lblEmpty.visibleProperty().bind(viewModel.empty)
        lblEmpty.managedProperty().bind(lblEmpty.visibleProperty())

        // The tiles consume their own clicks, so what reaches the scroll pane hit empty space; its scroll bars are no space.
        scrMedia.addEventHandler(MouseEvent.MOUSE_PRESSED) {
            if (it.button == MouseButton.PRIMARY && !it.isOnScrollBar()) {
                flwMedia.requestFocus()
                viewModel.clearSelection()
            }
        }

        acceptFiles()

        showing = pnlRoot.showingBinding()
        showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
    }

    // Files from outside can be dropped anywhere onto the gallery; they belong to the shown container.
    private fun acceptFiles() {
        pnlRoot.addEventHandler(DragEvent.DRAG_OVER) { event ->
            if (!canDrop(event)) return@addEventHandler
            // Copied into the project; "move" could make their source delete them.
            event.acceptTransferModes(TransferMode.COPY)
            pnlRoot.pseudoClassStateChanged(DROP_TARGET, true)
            event.consume()
        }
        pnlRoot.addEventHandler(DragEvent.DRAG_EXITED) { pnlRoot.pseudoClassStateChanged(DROP_TARGET, false) }
        pnlRoot.addEventHandler(DragEvent.DRAG_DROPPED) { event ->
            pnlRoot.pseudoClassStateChanged(DROP_TARGET, false)
            val target = viewModel.folder.get()
            if (target == null || !canDrop(event)) return@addEventHandler
            val drop = FilesDropEvent(event.dragboard.droppedFiles(), target)
            // Later, so the drag has ended when the caller opens a dialog.
            Platform.runLater { viewModel.onDropFiles.get()?.handle(drop) }
            event.isDropCompleted = true
            event.consume()
        }
    }

    private fun canDrop(event: DragEvent): Boolean =
        viewModel.folder.get() != null && !viewModel.importDisabled.get() && event.dragboard.hasSupportedFiles()

    /** The entry "Export" of the context menu of the tiles; hands over to the handler the caller wrote. */
    @FXML
    private fun onTileExport(event: ActionEvent) {
        viewModel.onExport.get()?.handle(event)
    }

    /** The entry "Rename" of the context menu of the tiles; hands over to the handler the caller wrote. */
    @FXML
    private fun onTileRename(event: ActionEvent) {
        viewModel.onRename.get()?.handle(event)
    }

    /** The entry "Cut" of the context menu of the tiles; hands over to the handler the caller wrote. */
    @FXML
    private fun onTileCut(event: ActionEvent) {
        viewModel.onCut.get()?.handle(event)
    }

    /** The entry "Copy" of the context menu of the tiles; hands over to the handler the caller wrote. */
    @FXML
    private fun onTileCopy(event: ActionEvent) {
        viewModel.onCopy.get()?.handle(event)
    }

    /** The entry "Paste" of the context menu of the tiles; hands over to the handler the caller wrote. */
    @FXML
    private fun onTilePaste(event: ActionEvent) {
        viewModel.onPaste.get()?.handle(event)
    }

    /** The entry "Delete" of the context menu of the tiles; hands over to the handler the caller wrote. */
    @FXML
    private fun onTileDelete(event: ActionEvent) {
        viewModel.onDelete.get()?.handle(event)
    }

    /** Brings the children of the flow pane in step with the items: adds, removes and reorders the tiles. */
    private fun syncTiles() {
        val items = viewModel.items
        val current = items.toHashSet()
        val removed = tiles.keys.filter { it !in current }
        for (medium in removed) {
            tiles.remove(medium)?.let {
                it.selectedProperty.unbind()
                it.selectedProperty.set(false)
                it.mediaProperty.set(null)
            }
        }
        val wanted = items.map { medium ->
            tiles.getOrPut(medium) {
                GalleryItem().also {
                    it.prefWidthProperty().bind(tileWidth)
                    it.prefHeightProperty().bind(tileHeight)
                    it.minWidthProperty().bind(tileWidth)
                    it.minHeightProperty().bind(tileHeight)
                    it.maxWidthProperty().bind(tileWidth)
                    it.maxHeightProperty().bind(tileHeight)
                    it.hoverZoomProperty.bind(viewModel.hoverZoom)
                    it.videoPreviewModeProperty.bind(viewModel.videoPreviewMode)
                    it.mediaProperty.set(medium)
                    it.selectedProperty.bind(Bindings.createBooleanBinding({ medium in viewModel.selection }, viewModel.selection))
                    it.addEventHandler(ContextMenuEvent.CONTEXT_MENU_REQUESTED) { event -> showContextMenu(it, medium, event) }
                    it.addEventHandler(MouseEvent.MOUSE_PRESSED) { event ->
                        if (event.button == MouseButton.PRIMARY) {
                            val modified = event.isShortcutDown || event.isShiftDown
                            // The keyboard follows: the shortcuts act on the media now, not on the folder tree.
                            flwMedia.requestFocus()
                            // A press on a selected tile may start the drag of the whole selection.
                            if (modified || medium !in viewModel.selection) {
                                viewModel.select(medium, toggle = event.isShortcutDown, range = event.isShiftDown)
                            }
                            event.consume()
                        }
                    }
                    it.addEventHandler(MouseEvent.MOUSE_CLICKED) { event ->
                        val plain = !event.isShortcutDown && !event.isShiftDown && event.isStillSincePress
                        if (event.button == MouseButton.PRIMARY && plain) {
                            viewModel.select(medium, toggle = false, range = false)
                            if (event.clickCount == 2) activate(medium)
                        }
                    }
                    it.addEventHandler(MouseEvent.DRAG_DETECTED) { event -> startDrag(it, medium, event) }
                }
            }
        }
        val same = flwMedia.children.size == wanted.size && wanted.indices.all { flwMedia.children[it] === wanted[it] }
        if (!same) flwMedia.children.setAll(wanted)
    }

    // Only an image can be opened, decided by the extension of its current version like the thumbnail does.
    private fun activate(medium: ProjectMediaModel) {
        if (!ImageFiles.isImageExtension(medium.historyModels.lastOrNull()?.extension.orEmpty())) return
        viewModel.onActivate.get()?.handle(MediaActivateEvent(medium))
    }

    private fun startDrag(tile: GalleryItem, medium: ProjectMediaModel, event: MouseEvent) {
        // While moving is forbidden, the media can still be dragged out of the application.
        val movable = !viewModel.moveDisabled.get()
        if (event.button != MouseButton.PRIMARY || (!movable && viewModel.onDragOut.get() == null)) return
        if (medium !in viewModel.selection) viewModel.select(medium, toggle = false, range = false)
        val content = ClipboardContent()
        content[DragFormats.OWN] = viewModel.selection.size
        if (movable) content[DragFormats.MEDIA] = viewModel.selection.size
        content.putDraggedOut(viewModel.dragOutFiles())
        tile.startDragAndDrop(TransferMode.COPY, TransferMode.MOVE).setContent(content)
        event.consume()
    }

    // The menu acts on the selection: a tile outside of it becomes the selection first. It opens at the mouse.
    private fun showContextMenu(tile: GalleryItem, medium: ProjectMediaModel, event: ContextMenuEvent) {
        flwMedia.requestFocus()
        if (medium !in viewModel.selection) viewModel.select(medium, toggle = false, range = false)
        mnuTile.hide()
        mnuTile.show(tile, event.screenX, event.screenY)
        event.consume()
    }

    // Whether the click hit a scroll bar of the scroll pane or something inside one.
    private fun MouseEvent.isOnScrollBar(): Boolean {
        var node = target as? Node
        while (node != null && node !== scrMedia) {
            if (node is ScrollBar) return true
            node = node.parent
        }
        return false
    }

    internal companion object {
        private val DROP_TARGET: PseudoClass = PseudoClass.getPseudoClass("drop-target")

        /** Width of a tile at the scale 1.0. */
        const val ITEM_WIDTH = 132.0

        /** Height of a tile at the scale 1.0. */
        const val ITEM_HEIGHT = 142.0
    }
}
