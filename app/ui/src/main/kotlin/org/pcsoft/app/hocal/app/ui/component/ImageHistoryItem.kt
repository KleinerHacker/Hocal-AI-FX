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
import javafx.scene.layout.HBox
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.util.ResourceBundle

/**
 * One version of a history (Component, View, ViewModel): its thumbnail or the icon of its type, see [EntryThumbnail],
 * its name and below it in small how long ago it was created, for instance "3 hours ago". A tooltip on that line names the exact time.
 * A version without a name is named after what produced it.
 *
 * The component owns no version: [entryProperty] is written from outside and may be exchanged at any time, `null` shows
 * nothing. While on screen it brings the age up to date again and again, at the rate of [refreshIntervalProperty].
 * Of the content of the version only the thumbnail is read. Its content lives in `ImageHistoryItemView.fxml`.
 */
class ImageHistoryItem : HBox() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and the age would stand still.
    private val tuple: ViewTuple<ImageHistoryItemView, ImageHistoryItemViewModel>
    private val viewModel: ImageHistoryItemViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(ImageHistoryItemView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The version shown; written from outside, `null` shows nothing. */
    val entryProperty: ObjectProperty<HistoryEntryModel?> get() = viewModel.entry

    /** Value of [entryProperty]. */
    var entry: HistoryEntryModel?
        get() = entryProperty.get()
        set(value) = entryProperty.set(value)

    /** How often the age is brought up to date; written from outside, 30 seconds at first. */
    val refreshIntervalProperty: ObjectProperty<Duration> get() = viewModel.refreshInterval

    /** Value of [refreshIntervalProperty]. */
    var refreshInterval: Duration
        get() = refreshIntervalProperty.get()
        set(value) = refreshIntervalProperty.set(value)

    /** When the preview of a video moves; written from outside, [VideoPreviewMode.HOVER] at first. */
    val videoPreviewModeProperty: ObjectProperty<VideoPreviewMode> get() = viewModel.videoPreviewMode

    /** Whether the mouse is over the row that shows this item; written from outside. */
    val hoveredProperty: BooleanProperty get() = viewModel.hovered
}
