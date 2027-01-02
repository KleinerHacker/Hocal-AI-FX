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

import javafx.event.Event
import javafx.event.EventType
import java.time.Duration

/**
 * The user wants the video to go to another position. The component seeks nothing itself.
 *
 * @property position where to go
 */
class VideoSeekEvent(val position: Duration) : Event(TYPE) {

    /** The type of this event. */
    companion object {
        /** Type of a [VideoSeekEvent]. */
        @JvmField
        val TYPE: EventType<VideoSeekEvent> = EventType(Event.ANY, "HOCAL_VIDEO_SEEK")
    }
}
