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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import javafx.event.EventHandler
import org.pcsoft.app.hocal.video.VideoRange
import java.time.Duration

/** View model of [VideoTimeline]: the shown position and what is marked. */
class VideoTimelineViewModel : ViewModel {
    /** Where the video stands. */
    val position: ObjectProperty<Duration> = SimpleObjectProperty(this, "position", Duration.ZERO)

    /** How long the video plays, `null` if not known. */
    val duration: ObjectProperty<Duration?> = SimpleObjectProperty(this, "duration")

    /** Called when the user asks for another position. */
    val onSeek: ObjectProperty<EventHandler<VideoSeekEvent>?> = SimpleObjectProperty(this, "onSeek")

    private val startWrapper = ReadOnlyObjectWrapper<Duration?>(this, "start")

    /** Where the start mark is, alone or as the start of the [range]; `null` without one. */
    val start: ReadOnlyObjectProperty<Duration?> = startWrapper.readOnlyProperty

    private val rangeWrapper = ReadOnlyObjectWrapper<VideoRange?>(this, "range")

    /** The marked range, `null` while there is none. */
    val range: ReadOnlyObjectProperty<VideoRange?> = rangeWrapper.readOnlyProperty

    init {
        // A change listener, so the same length told again, when a video is opened again, keeps the marks.
        duration.addListener { _, _, _ -> clearMarks() }
    }

    /** Marks [time]: the start of a new range or the end of the one that has a start only. */
    fun mark(time: Duration) {
        val single = startWrapper.get()
        if (rangeWrapper.get() != null || single == null) {
            rangeWrapper.set(null)
            startWrapper.set(time)
        } else if (time != single) {
            val range = VideoRange(minOf(single, time), maxOf(single, time))
            startWrapper.set(range.start)
            rangeWrapper.set(range)
        }
    }

    /** Removes a start mark that has no end. */
    fun dropSingleMark() {
        if (rangeWrapper.get() == null) startWrapper.set(null)
    }

    private fun clearMarks() {
        rangeWrapper.set(null)
        startWrapper.set(null)
    }
}
