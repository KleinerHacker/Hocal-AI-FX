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
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Path

/**
 * The user starts to drag media or a folder, which asks the caller for the files that stand for them outside of the
 * application. The handler answers in [files] at once; without an answer nothing can be dropped outside.
 *
 * @property media the dragged media, empty for a folder
 * @property folder the dragged folder, `null` for media
 */
class DragOutEvent(val media: List<ProjectMediaModel>, val folder: ProjectFolderModel?) : Event(TYPE) {

    /** The files of the dragged media or the directory of the dragged folder, written by the handler. */
    var files: List<Path> = emptyList()

    /** The type of this event. */
    companion object {
        /** Type of a [DragOutEvent]. */
        @JvmField
        val TYPE: EventType<DragOutEvent> = EventType(Event.ANY, "HOCAL_DRAG_OUT")
    }
}
