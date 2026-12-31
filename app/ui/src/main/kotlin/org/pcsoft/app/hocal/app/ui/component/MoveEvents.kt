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
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel

/**
 * The user dropped a folder of the project tree onto another node, which asks the caller to move it there.
 *
 * @property folder the dragged folder
 * @property target the project root or the folder it was dropped onto
 */
class FolderMoveEvent(val folder: ProjectFolderModel, val target: ProjectContainerModel) : Event(TYPE) {

    /** The type of this event. */
    companion object {
        /** Type of a [FolderMoveEvent]. */
        @JvmField
        val TYPE: EventType<FolderMoveEvent> = EventType(Event.ANY, "HOCAL_FOLDER_MOVE")
    }
}

/**
 * The user dropped the dragged media onto a node of the project tree, which asks the caller to move its selected media
 * there.
 *
 * @property target the project root or the folder they were dropped onto
 */
class MediaMoveEvent(val target: ProjectContainerModel) : Event(TYPE) {

    /** The type of this event. */
    companion object {
        /** Type of a [MediaMoveEvent]. */
        @JvmField
        val TYPE: EventType<MediaMoveEvent> = EventType(Event.ANY, "HOCAL_MEDIA_MOVE")
    }
}
