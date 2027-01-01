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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.StringProperty
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.component.provider.thumbnail.ThumbnailRenderer
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.util.ResourceBundle

/**
 * The thumbnail of one version (Component, View, ViewModel): the stored thumbnail filling the whole space, else the icon
 * of the type, with a progress indicator over it while the thumbnail is still being created. The preview of a video shows
 * its first picture and moves as [videoPreviewModeProperty] says.
 *
 * The component owns no version: [entryProperty] is written from outside and may be exchanged at any time, `null` shows
 * the icon of other types. It follows the thumbnails of the `ProjectManager` only while it is on screen and releases the
 * decoded thumbnail when it leaves the screen. Its content lives in `EntryThumbnailView.fxml`.
 *
 * @param renderers show the thumbnails, one for each kind; only a test replaces them.
 */
class EntryThumbnail(renderers: List<ThumbnailRenderer> = ThumbnailRenderer.standard) : StackPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and nothing would follow any more.
    private val tuple: ViewTuple<EntryThumbnailView, EntryThumbnailViewModel>
    private val viewModel: EntryThumbnailViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(EntryThumbnailView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        tuple.codeBehind.bindRenderers(renderers)
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The version shown; written from outside. */
    val entryProperty: ObjectProperty<HistoryEntryModel?> get() = viewModel.entry

    /** Value of [entryProperty]. */
    var entry: HistoryEntryModel?
        get() = entryProperty.get()
        set(value) = entryProperty.set(value)

    /**
     * The name of the icon of versions that are neither a picture nor a video; written from outside,
     * `media-unsupported` at first.
     */
    val otherIconProperty: StringProperty get() = viewModel.otherIcon

    /** Value of [otherIconProperty]. */
    var otherIcon: String
        get() = otherIconProperty.get()
        set(value) = otherIconProperty.set(value)

    /** Width and height of the progress indicator; written from outside, 48 at first. */
    val indicatorSizeProperty: DoubleProperty get() = viewModel.indicatorSize

    /** Value of [indicatorSizeProperty]. */
    var indicatorSize: Double
        get() = indicatorSizeProperty.get()
        set(value) = indicatorSizeProperty.set(value)

    /** When the preview of a video moves; written from outside, [VideoPreviewMode.HOVER] at first. */
    val videoPreviewModeProperty: ObjectProperty<VideoPreviewMode> get() = viewModel.videoPreviewMode

    /** Value of [videoPreviewModeProperty]. */
    var videoPreviewMode: VideoPreviewMode
        get() = videoPreviewModeProperty.get()
        set(value) = videoPreviewModeProperty.set(value)

    /**
     * Whether the mouse is over what shows the version; written from outside, because that may be more than this
     * component, a tile or a row of a list.
     */
    val hoveredProperty: BooleanProperty get() = viewModel.hovered

    /** Value of [hoveredProperty]. */
    var hovered: Boolean
        get() = hoveredProperty.get()
        set(value) = hoveredProperty.set(value)
}
