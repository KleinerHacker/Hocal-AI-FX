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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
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
    val folderProperty: ObjectProperty<ProjectContainerModel?> get() = viewModel.folder

    /**
     * The selected media of the shown container. The user changes it with the mouse and the caller may change it too, for
     * instance to select all; the caller keeps it in step with `bindContentBidirectional`. It is cleared when the
     * container is exchanged, and a medium that leaves the container leaves it too.
     */
    val selectedMediaProperty: ListProperty<ProjectMediaModel> get() = viewModel.selection

    /**
     * What happens when the user chooses "Export" in the context menu of the tiles, like `onAction` of a button; written
     * from outside, in an FXML file as `onExport="#method"`. The menu opens on a right click on a tile (defined in
     * `GalleryView.fxml`); a tile that is not selected becomes the only selected one first, so the menu always acts on the
     * selection, which the caller reads from [selectedMediaProperty].
     */
    val onExportProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onExport

    /** Value of [onExportProperty]; the setter is the way an FXML file reaches the property. */
    var onExport: EventHandler<ActionEvent>?
        get() = onExportProperty.get()
        set(value) = onExportProperty.set(value)

    /**
     * What happens when the user chooses "Rename" in the context menu of the tiles; the entry is disabled unless exactly
     * one medium is selected.
     */
    val onRenameProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onRename

    /** Value of [onRenameProperty]; the setter is the way an FXML file reaches the property. */
    var onRename: EventHandler<ActionEvent>?
        get() = onRenameProperty.get()
        set(value) = onRenameProperty.set(value)

    /** Whether "Rename" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    val renameDisabledProperty: BooleanProperty get() = viewModel.renameDisabled

    /**
     * What happens when the user chooses "Cut" in the context menu of the tiles; like [onExportProperty], the menu acts
     * on the selection. "Cut" and "Copy" are disabled without a selection.
     */
    val onCutProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onCut

    /** Value of [onCutProperty]; the setter is the way an FXML file reaches the property. */
    var onCut: EventHandler<ActionEvent>?
        get() = onCutProperty.get()
        set(value) = onCutProperty.set(value)

    /** What happens when the user chooses "Copy" in the context menu of the tiles, like [onCutProperty]. */
    val onCopyProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onCopy

    /** Value of [onCopyProperty]; the setter is the way an FXML file reaches the property. */
    var onCopy: EventHandler<ActionEvent>?
        get() = onCopyProperty.get()
        set(value) = onCopyProperty.set(value)

    /** What happens when the user chooses "Paste" in the context menu of the tiles, like [onCutProperty]. */
    val onPasteProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onPaste

    /** Value of [onPasteProperty]; the setter is the way an FXML file reaches the property. */
    var onPaste: EventHandler<ActionEvent>?
        get() = onPasteProperty.get()
        set(value) = onPasteProperty.set(value)

    /** Whether "Paste" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    val pasteDisabledProperty: BooleanProperty get() = viewModel.pasteDisabled

    /**
     * Asks for the files of the media the user starts to drag, so they can be dropped outside of the application;
     * written from outside, in an FXML file as `onDragOut="#method"`.
     */
    val onDragOutProperty: ObjectProperty<EventHandler<DragOutEvent>?> get() = viewModel.onDragOut

    /** Value of [onDragOutProperty]; the setter is the way an FXML file reaches the property. */
    var onDragOut: EventHandler<DragOutEvent>?
        get() = onDragOutProperty.get()
        set(value) = onDragOutProperty.set(value)

    /** Whether no files may be dropped from outside; written from outside, the caller binds it. */
    val importDisabledProperty: BooleanProperty get() = viewModel.importDisabled

    /** What happens when the user drops files from outside onto the gallery; written like [onExportProperty]. */
    val onDropFilesProperty: ObjectProperty<EventHandler<FilesDropEvent>?> get() = viewModel.onDropFiles

    /** Value of [onDropFilesProperty]; the setter is the way an FXML file reaches the property. */
    var onDropFiles: EventHandler<FilesDropEvent>?
        get() = onDropFilesProperty.get()
        set(value) = onDropFilesProperty.set(value)

    /**
     * What happens when the user double clicks the tile of an image or a video, which asks to open it; written like
     * [onExportProperty]. A tile of another kind of medium reports nothing.
     */
    val onActivateProperty: ObjectProperty<EventHandler<MediaActivateEvent>?> get() = viewModel.onActivate

    /** Value of [onActivateProperty]; the setter is the way an FXML file reaches the property. */
    var onActivate: EventHandler<MediaActivateEvent>?
        get() = onActivateProperty.get()
        set(value) = onActivateProperty.set(value)

    /** Whether the media must not be dragged; written from outside, the caller binds it. */
    val moveDisabledProperty: BooleanProperty get() = viewModel.moveDisabled

    /** Factor the layout size of every tile is scaled by; written from outside, 1.0 at first. */
    val tileScaleProperty: DoubleProperty get() = viewModel.tileScale

    /** Factor a tile is zoomed by while the mouse is over it; written from outside, 1.25 at first. */
    val hoverZoomProperty: DoubleProperty get() = viewModel.hoverZoom

    /** When the previews of videos move; written from outside, [VideoPreviewMode.HOVER] at first. */
    val videoPreviewModeProperty: ObjectProperty<VideoPreviewMode> get() = viewModel.videoPreviewMode

    /** Whether "Export" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    val exportDisabledProperty: BooleanProperty get() = viewModel.exportDisabled

    /** Whether "Delete" of the context menu of the tiles is disabled; written from outside, the caller binds it. */
    val deleteDisabledProperty: BooleanProperty get() = viewModel.deleteDisabled

    /** What happens when the user chooses "Delete" in the context menu of the tiles; written like [onExportProperty]. */
    val onDeleteProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onDelete

    /** Value of [onDeleteProperty]; the setter is the way an FXML file reaches the property. */
    var onDelete: EventHandler<ActionEvent>?
        get() = onDeleteProperty.get()
        set(value) = onDeleteProperty.set(value)
}
