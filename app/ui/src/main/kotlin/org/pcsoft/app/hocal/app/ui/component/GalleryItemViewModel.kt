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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel

/**
 * View model of the gallery item.
 *
 * Holds the medium written from outside. The name and the current version are derived from it: observables that follow
 * the current medium and move along when it is exchanged. They hold the model weakly, so nothing has to be
 * registered or released along with the screen state. Whether the tile is selected is written from outside.
 */
class GalleryItemViewModel : ViewModel {

    /** The medium shown; writable from outside, `null` for none. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** Whether the tile is selected; writable and bindable from outside, the tile shows it as a frame. */
    val selected: BooleanProperty = SimpleBooleanProperty(this, "selected")

    /** Factor the item is zoomed by while the mouse is over it; handed in from outside. */
    val hoverZoom: DoubleProperty = SimpleDoubleProperty(this, "hoverZoom", AppearanceSettings.DEFAULT_HOVER_ZOOM)

    /** When the preview of a video moves; handed in from outside. */
    val videoPreviewMode: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "videoPreviewMode", VideoPreviewMode.HOVER)

    /** The name of the current medium as stored; `null` if there is no medium or it has no name. */
    val name: ObservableValue<String> = media.flatMap<String> { it?.nameProperty }

    /** The current version of the medium, its last history entry; `null` if there is no medium or it has no history. */
    val entry: ObservableValue<HistoryEntryModel?> = media.flatMap { medium ->
        val history = requireNotNull(medium).historyModels
        Bindings.createObjectBinding({ history.lastOrNull() }, history)
    }
}
