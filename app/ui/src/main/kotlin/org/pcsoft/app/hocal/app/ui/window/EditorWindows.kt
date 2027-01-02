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

package org.pcsoft.app.hocal.app.ui.window

import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.stage.Window
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.ui.util.isVideo
import org.pcsoft.app.hocal.app.ui.util.mediaBelow
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.Project
import java.nio.file.Path
import java.util.UUID

/**
 * The editor windows that are open, at most one per medium, held by the main window: an [ImageEditorWindow] for an image,
 * a [VideoEditorWindow] for a video.
 *
 * While at least one window is open, it follows the project: a medium that is moved keeps its window, which is given the
 * new model of it; a medium that leaves the project closes its window at once; a project that replaces the open one
 * closes all windows. The project is looked at once the change that is made is complete, because a moved medium is
 * missing from the project for a moment.
 *
 * It belongs to the FX thread.
 *
 * @param statusFile the file the editor windows remember their state in
 */
internal class EditorWindows(private val statusFile: Path) {
    // Keyed by the id of the medium, which stays when it moves; its model does not.
    private val windows = LinkedHashMap<UUID, EditorWindow>()

    // The project the open windows belong to.
    private var project: Project? = null

    private var followPending = false

    // Kept as a field: it is added to and removed from the project again.
    private val projectListener = InvalidationListener { followLater() }

    /** Whether at least one editor window is open. */
    val any: Boolean get() = windows.isNotEmpty()

    /** Whether one of [media] is open in an editor window. */
    fun isOpen(media: Collection<ProjectMediaModel>): Boolean = media.any { it.id in windows }

    /**
     * Shows the editor window of [medium] over [anchor], of the kind its current version is. A medium that is open already gets no second window: its window
     * is restored if it is minimized, brought to the front and focused.
     */
    fun open(medium: ProjectMediaModel, anchor: Window) {
        val id = checkNotNull(medium.id) { "The medium has no id" }
        windows[id]?.let { window ->
            window.isIconified = false
            window.toFront()
            window.requestFocus()
            return
        }
        val window = if (medium.isVideo) VideoEditorWindow(statusFile) else ImageEditorWindow(statusFile)
        window.media = medium
        window.addEventHandler(WindowEvent.WINDOW_HIDDEN) { forget(id) }
        if (windows.isEmpty()) {
            project = ProjectManager.projectProperty.get()
            ProjectManager.projectProperty.addListener(projectListener)
        }
        windows[id] = window
        window.centerOver(anchor)
        window.show()
    }

    /** Closes every editor window; each remembers its state as when the user closes it. */
    fun closeAll() {
        windows.values.toList().forEach { it.hide() }
    }

    private fun forget(id: UUID) {
        windows.remove(id)
        if (windows.isEmpty()) {
            ProjectManager.projectProperty.removeListener(projectListener)
            project = null
        }
    }

    private fun followLater() {
        if (followPending) return
        followPending = true
        Platform.runLater {
            followPending = false
            follow()
        }
    }

    private fun follow() {
        if (windows.isEmpty()) return
        if (ProjectManager.projectProperty.get() !== project) return closeAll()
        val media = ProjectManager.projectProperty.mediaBelow().associateBy { it.id }
        windows.toList().forEach { (id, window) ->
            val medium = media[id]
            if (medium == null) {
                window.hide()
            } else if (window.media !== medium) {
                window.media = medium
            }
        }
    }
}
