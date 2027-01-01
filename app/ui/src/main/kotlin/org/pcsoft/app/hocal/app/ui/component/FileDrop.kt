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

import javafx.scene.input.ClipboardContent
import javafx.event.Event
import javafx.event.EventType
import javafx.scene.input.Dragboard
import org.pcsoft.app.hocal.app.util.MediaFiles
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import java.nio.file.Path

/**
 * The user dropped files from outside of the application, which asks the caller to import them. At least one of them is
 * a supported medium; the others are handed over as well, so the caller can name them.
 *
 * @property files everything that was dropped, in the order of the drop
 * @property target the project root or the folder they belong to
 */
class FilesDropEvent(val files: List<Path>, val target: ProjectContainerModel) : Event(TYPE) {

    /** The type of this event. */
    companion object {
        /** Type of a [FilesDropEvent]. */
        @JvmField
        val TYPE: EventType<FilesDropEvent> = EventType(Event.ANY, "HOCAL_FILES_DROP")
    }
}

/** The files the dragboard carries, empty if it carries none. */
internal fun Dragboard.droppedFiles(): List<Path> = if (hasFiles()) files.map { it.toPath() } else emptyList()

/** Whether the application dragged the content itself. */
internal fun Dragboard.isOwn(): Boolean =
    hasContent(DragFormats.OWN) || hasContent(DragFormats.FOLDER) || hasContent(DragFormats.MEDIA)

/** Whether the dragboard comes from outside and at least one of its files can be imported. */
internal fun Dragboard.hasSupportedFiles(): Boolean = !isOwn() && droppedFiles().any(MediaFiles::isSupported)

/** Puts the files that stand for the dragged thing outside of the application onto the dragboard, if there are any. */
internal fun ClipboardContent.putDraggedOut(files: List<Path>) {
    if (files.isNotEmpty()) putFiles(files.map { it.toFile() })
}
