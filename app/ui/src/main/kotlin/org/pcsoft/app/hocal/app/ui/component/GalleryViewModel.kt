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

import java.nio.file.Path
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.event.ActionEvent
import javafx.event.EventHandler
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel

/**
 * View model of the gallery.
 *
 * Holds the container written from outside and its own list of tiles, which mirrors the media lying directly in
 * that container. The tiles follow this list, never the list of the model, so the long-lived model sees a
 * listener only between [onShow] and [onHide]; the registration moves when the container is exchanged. A model
 * wraps its medium for good and is equal to itself only, so the lists are compared with `==`.
 *
 * The user selects tiles: [select] and [clearSelection] change [selection], which a caller may bind in both directions.
 * The selection holds only media that are shown; exchanging the container clears it, and a medium that leaves the
 * container leaves the selection too.
 */
class GalleryViewModel : ViewModel {

    /** The container whose media are shown (project root or folder); writable from outside, `null` for none. */
    val folder: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "folder")

    /** What happens when the user chooses "Export" in the context menu of the tiles; handed in from outside, `null` for nothing. */
    val onExport: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onExport")

    /** What happens when the user chooses "Delete" in the context menu of the tiles; handed in from outside, `null` for nothing. */
    val onDelete: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onDelete")

    /** What happens when the user chooses "Rename" in the context menu of the tiles; handed in from outside. */
    val onRename: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onRename")

    /** `true` while "Rename" of the context menu of the tiles must not be used; handed in from outside. */
    val renameDisabled: BooleanProperty = SimpleBooleanProperty(this, "renameDisabled")

    /** What happens when the user chooses "Cut" in the context menu of the tiles; handed in from outside. */
    val onCut: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onCut")

    /** What happens when the user chooses "Copy" in the context menu of the tiles; handed in from outside. */
    val onCopy: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onCopy")

    /** What happens when the user chooses "Paste" in the context menu of the tiles; handed in from outside. */
    val onPaste: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onPaste")

    /** `true` while "Paste" of the context menu of the tiles must not be used; handed in from outside. */
    val pasteDisabled: BooleanProperty = SimpleBooleanProperty(this, "pasteDisabled")

    /** Factor the layout size of every tile is scaled by; handed in from outside. */
    val tileScale: DoubleProperty = SimpleDoubleProperty(this, "tileScale", AppearanceSettings.DEFAULT_TILE_SCALE)

    /** Factor a tile is zoomed by while the mouse is over it; handed in from outside. */
    val hoverZoom: DoubleProperty = SimpleDoubleProperty(this, "hoverZoom", AppearanceSettings.DEFAULT_HOVER_ZOOM)

    /** When the previews of videos move; handed in from outside. */
    val videoPreviewMode: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "videoPreviewMode", VideoPreviewMode.HOVER)

    /** `true` while "Export" of the context menu of the tiles must not be used; handed in from outside. */
    val exportDisabled: BooleanProperty = SimpleBooleanProperty(this, "exportDisabled")

    /** `true` while "Delete" of the context menu of the tiles must not be used; handed in from outside. */
    val deleteDisabled: BooleanProperty = SimpleBooleanProperty(this, "deleteDisabled")

    /** Asks the caller for the files of the media that are dragged; handed in from outside, `null` for none. */
    val onDragOut: ObjectProperty<EventHandler<DragOutEvent>?> = SimpleObjectProperty(this, "onDragOut")

    /** `true` while no files may be dropped from outside; handed in from outside. */
    val importDisabled: BooleanProperty = SimpleBooleanProperty(this, "importDisabled")

    /** What happens when files from outside are dropped onto the gallery; handed in from outside, `null` for nothing. */
    val onDropFiles: ObjectProperty<EventHandler<FilesDropEvent>?> = SimpleObjectProperty(this, "onDropFiles")

    /** What happens when the user double clicks the tile of an image; handed in from outside, `null` for nothing. */
    val onActivate: ObjectProperty<EventHandler<MediaActivateEvent>?> = SimpleObjectProperty(this, "onActivate")

    /** `true` while the media must not be dragged; handed in from outside. */
    val moveDisabled: BooleanProperty = SimpleBooleanProperty(this, "moveDisabled")

    /** The files that stand for the selected media outside of the application, as the caller answers. */
    fun dragOutFiles(): List<Path> = DragOutEvent(selection.toList(), null).also { onDragOut.get()?.handle(it) }.files

    /** The media shown, one tile each, in the order of the container. */
    val items: ObservableList<ProjectMediaModel> = FXCollections.observableArrayList()

    /** `true` while there is no container or it holds no media; derived from [items]. */
    val empty: BooleanBinding = Bindings.isEmpty(items)

    /** The selected media; written by [select] and [clearSelection] and from outside, and only ever holds media of [items]. */
    val selection: ListProperty<ProjectMediaModel> = SimpleListProperty(this, "selection", FXCollections.observableArrayList())

    private var shown = false

    // The medium a range selection starts from: the one chosen last without Shift.
    private var anchor: ProjectMediaModel? = null
    private var registeredAt: ObservableList<ProjectMediaModel>? = null

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { runOnFxThread { resync() } }

    init {
        folder.addListener { _, _, _ ->
            selection.clear()
            anchor = null
            follow()
        }
    }

    /**
     * The user clicked the tile of [medium].
     *
     * Without a modifier the medium becomes the only selected one. With [toggle] (Ctrl) it is added to the selection or,
     * if it is selected already, removed from it. With [range] (Shift) all media between the last one chosen without
     * Shift and [medium] become the selection, or are added to it together with [toggle]. A medium that is not shown is
     * ignored.
     */
    fun select(medium: ProjectMediaModel, toggle: Boolean, range: Boolean) {
        val index = items.indexOf(medium)
        if (index < 0) return
        if (range) {
            val from = anchor?.let(items::indexOf)?.takeIf { it >= 0 } ?: index
            val span = items.subList(minOf(from, index), maxOf(from, index) + 1).toList()
            if (toggle) selection.addAll(span.filter { it !in selection }) else selection.setAll(span)
            return
        }
        anchor = medium
        if (!toggle) {
            selection.setAll(listOf(medium))
        } else if (!selection.remove(medium)) {
            selection.add(medium)
        }
    }

    /** Clears the selection. */
    fun clearSelection() {
        selection.clear()
        anchor = null
    }

    /** The component came on screen: registers at the media of the container and takes over its current state. */
    fun onShow() {
        runOnFxThread {
            shown = true
            follow()
        }
    }

    /** The component left the screen: releases the registration at the media of the container. */
    fun onHide() {
        runOnFxThread {
            shown = false
            unregister()
        }
    }

    /** Moves the registration to the current container, while shown, and takes over its current state. */
    private fun follow() {
        unregister()
        if (shown) register()
        resync()
    }

    private fun register() {
        val list = folder.get()?.mediaModels ?: return
        list.addListener(modelListener)
        registeredAt = list
    }

    private fun unregister() {
        registeredAt?.removeListener(modelListener)
        registeredAt = null
    }

    private fun resync() {
        val source = folder.get()?.mediaModels ?: emptyList<ProjectMediaModel>()
        if (items != source) {
            items.setAll(source)
            selection.retainAll(items)
            if (anchor !in items) anchor = null
        }
    }
}
