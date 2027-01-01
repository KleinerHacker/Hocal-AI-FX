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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.scene.layout.BorderPane
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.util.ResourceBundle

/**
 * The history of one medium (Component, View, ViewModel): every version as an [ImageHistoryItem], the newest one at the
 * top.
 *
 * The user can select a version; the selection is only marked and reported. The component owns no medium:
 * [mediaProperty] is written from outside, `null` shows nothing. Its content lives in `ImageHistoryPanelView.fxml`.
 */
class ImageHistoryPanel : BorderPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and its registration would be lost.
    private val tuple: ViewTuple<ImageHistoryPanelView, ImageHistoryPanelViewModel>
    private val viewModel: ImageHistoryPanelViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(ImageHistoryPanelView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The medium whose history is shown; written from outside. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** Value of [mediaProperty]. */
    var media: ProjectMediaModel?
        get() = mediaProperty.get()
        set(value) = mediaProperty.set(value)

    /** How often the age of the versions is brought up to date; written from outside, 30 seconds at first. */
    val refreshIntervalProperty: ObjectProperty<Duration> get() = viewModel.refreshInterval

    /** Value of [refreshIntervalProperty]. */
    var refreshInterval: Duration
        get() = refreshIntervalProperty.get()
        set(value) = refreshIntervalProperty.set(value)

    /** When the previews of videos move; written from outside, [VideoPreviewMode.HOVER] at first. */
    val videoPreviewModeProperty: ObjectProperty<VideoPreviewMode> get() = viewModel.videoPreviewMode

    /** The property of [selectedEntry]. */
    val selectedEntryProperty: ReadOnlyObjectProperty<HistoryEntryModel?> get() = viewModel.selectedEntry.readOnlyProperty

    /** The version the user has selected; `null` without a selection. */
    val selectedEntry: HistoryEntryModel? get() = selectedEntryProperty.get()
}
