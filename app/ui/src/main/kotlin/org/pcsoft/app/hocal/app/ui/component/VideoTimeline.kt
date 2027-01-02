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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.event.EventHandler
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.video.VideoRange
import java.time.Duration

/**
 * The timeline of a video (Component, View, ViewModel): a slider that shows the position and asks for another one, with
 * a range the user marks on it. A drag asks once, when it is released.
 *
 * With the shortcut key - Ctrl, on macOS the command key - a click marks instead of seeking: the first one the start of
 * the range, the second one its end, in whatever order they lie. A further one removes the range and marks a new start. A
 * start without an end is removed again if the component loses the focus or the user moves the slider. Another length,
 * that is another video, removes every mark.
 *
 * Its content lives in `VideoTimelineView.fxml`.
 */
class VideoTimeline : StackPane() {
    private val viewModel: VideoTimelineViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(VideoTimelineView::class.java).root(this).load().viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** Where the video stands; written from outside. */
    val positionProperty: ObjectProperty<Duration> get() = viewModel.position

    /** How long the video plays, `null` if not known; written from outside. */
    val durationProperty: ObjectProperty<Duration?> get() = viewModel.duration

    /** The marked range, `null` while there is none; a single mark is no range. */
    val rangeProperty: ReadOnlyObjectProperty<VideoRange?> get() = viewModel.range

    /** Value of [rangeProperty]. */
    val range: VideoRange? get() = rangeProperty.get()

    /** Called when the user asks for another position. */
    var onSeek: EventHandler<VideoSeekEvent>?
        get() = viewModel.onSeek.get()
        set(value) = viewModel.onSeek.set(value)
}
