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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.util.ResourceBundle

/**
 * The gallery of the media of one container (Component, View, ViewModel).
 *
 * The component owns no project state: [folderProperty] is written from outside with the project root or a folder,
 * and it shows one tile per medium that lies directly in that container; media of sub folders are not shown. The user
 * selects tiles with the mouse (click, Ctrl+click, Shift+click for a range, click on empty space clears); the
 * selection is [selectedMediaProperty]. The selected media can be dragged onto a node of a [ProjectTree], unless
 * [moveDisabledProperty] forbids it. Image files from outside can be dropped onto the gallery, which belong to the
 * shown container then, unless there is none or [importDisabledProperty] forbids it. Dragged media can be dropped
 * outside of the application as the files [onDragOutProperty] answers with, also while moving is forbidden. The size of the tiles and their zoom under the mouse are written from outside,
 * see [tileScaleProperty] and [hoverZoomProperty]. Its content lives in `GalleryView.fxml`; the integration happens via
 * the component as a node.
 */
class Gallery : BorderPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and its registration would be lost.
    private val tuple: ViewTuple<GalleryView, GalleryViewModel>
    private val viewModel: GalleryViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(GalleryView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
    }

    /** The container whose media are shown; written from outside, `null` shows the hint. The component never copies its data. */
    fun folderProperty(): ObjectProperty<ProjectContainerModel?> = viewModel.folder

    /**
     * The selected media of the shown container. The user changes it with the mouse and the caller may change it too, for
     * instance to select all; the caller keeps it in step with `bindContentBidirectional`. It is cleared when the
     * container is exchanged, and a medium that leaves the container leaves it too.
     */
    fun selectedMediaProperty(): ListProperty<ProjectMediaModel> = viewModel.selection

    /**
     * What happens when the user chooses "Export" in the context menu of the tiles, like `onAction` of a button; written
     * from outside, in an FXML file as `onExport="#method"`. The menu opens on a right click on a tile (defined in
     * `GalleryView.fxml`); a tile that is not selected becomes the only selected one first, so the menu always acts on the
     * selection, which the caller reads from [selectedMediaProperty].
     */
    fun onExportProperty(): ObjectProperty<EventHandler<ActionEvent>?> = viewModel.onExport

    /** Value of [onExportProperty]; the setter is the way an FXML file reaches the property. */
    var onExport: EventHandler<ActionEvent>?
        get() = viewModel.onExport.get()
        set(value) = viewModel.onExport.set(value)

    /**
     * What happens when the user chooses "Rename" in the context menu of the tiles; the entry is disabled unless exactly
     * one medium is selected.
     */
    fun onRenameProperty(): ObjectProperty<EventHandler<ActionEvent>?> = viewModel.onRename

    /** Value of [onRenameProperty]; the setter is the way an FXML file reaches the property. */
    var onRename: EventHandler<ActionEvent>?
        get() = viewModel.onRename.get()
        set(value) = viewModel.onRename.set(value)

    /** Whether "Rename" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    fun renameDisabledProperty(): BooleanProperty = viewModel.renameDisabled

    /**
     * What happens when the user chooses "Cut" in the context menu of the tiles; like [onExportProperty], the menu acts
     * on the selection. "Cut" and "Copy" are disabled without a selection.
     */
    fun onCutProperty(): ObjectProperty<EventHandler<ActionEvent>?> = viewModel.onCut

    /** Value of [onCutProperty]; the setter is the way an FXML file reaches the property. */
    var onCut: EventHandler<ActionEvent>?
        get() = viewModel.onCut.get()
        set(value) = viewModel.onCut.set(value)

    /** What happens when the user chooses "Copy" in the context menu of the tiles, like [onCutProperty]. */
    fun onCopyProperty(): ObjectProperty<EventHandler<ActionEvent>?> = viewModel.onCopy

    /** Value of [onCopyProperty]; the setter is the way an FXML file reaches the property. */
    var onCopy: EventHandler<ActionEvent>?
        get() = viewModel.onCopy.get()
        set(value) = viewModel.onCopy.set(value)

    /** What happens when the user chooses "Paste" in the context menu of the tiles, like [onCutProperty]. */
    fun onPasteProperty(): ObjectProperty<EventHandler<ActionEvent>?> = viewModel.onPaste

    /** Value of [onPasteProperty]; the setter is the way an FXML file reaches the property. */
    var onPaste: EventHandler<ActionEvent>?
        get() = viewModel.onPaste.get()
        set(value) = viewModel.onPaste.set(value)

    /** Whether "Paste" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    fun pasteDisabledProperty(): BooleanProperty = viewModel.pasteDisabled

    /**
     * Asks for the files of the media the user starts to drag, so they can be dropped outside of the application;
     * written from outside, in an FXML file as `onDragOut="#method"`.
     */
    fun onDragOutProperty(): ObjectProperty<EventHandler<DragOutEvent>?> = viewModel.onDragOut

    /** Value of [onDragOutProperty]; the setter is the way an FXML file reaches the property. */
    var onDragOut: EventHandler<DragOutEvent>?
        get() = viewModel.onDragOut.get()
        set(value) = viewModel.onDragOut.set(value)

    /** Whether no files may be dropped from outside; written from outside, the caller binds it. */
    fun importDisabledProperty(): BooleanProperty = viewModel.importDisabled

    /** What happens when the user drops files from outside onto the gallery; written like [onExportProperty]. */
    fun onDropFilesProperty(): ObjectProperty<EventHandler<FilesDropEvent>?> = viewModel.onDropFiles

    /** Value of [onDropFilesProperty]; the setter is the way an FXML file reaches the property. */
    var onDropFiles: EventHandler<FilesDropEvent>?
        get() = viewModel.onDropFiles.get()
        set(value) = viewModel.onDropFiles.set(value)

    /** Whether the media must not be dragged; written from outside, the caller binds it. */
    fun moveDisabledProperty(): BooleanProperty = viewModel.moveDisabled

    /** Factor the layout size of every tile is scaled by; written from outside, 1.0 at first. */
    fun tileScaleProperty(): DoubleProperty = viewModel.tileScale

    /** Factor a tile is zoomed by while the mouse is over it; written from outside, 1.25 at first. */
    fun hoverZoomProperty(): DoubleProperty = viewModel.hoverZoom

    /** Whether "Export" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    fun exportDisabledProperty(): BooleanProperty = viewModel.exportDisabled

    /** Whether "Delete" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    fun deleteDisabledProperty(): BooleanProperty = viewModel.deleteDisabled

    /** What happens when the user chooses "Delete" in the context menu of the tiles; written like [onExportProperty]. */
    fun onDeleteProperty(): ObjectProperty<EventHandler<ActionEvent>?> = viewModel.onDelete

    /** Value of [onDeleteProperty]; the setter is the way an FXML file reaches the property. */
    var onDelete: EventHandler<ActionEvent>?
        get() = viewModel.onDelete.get()
        set(value) = viewModel.onDelete.set(value)
}
