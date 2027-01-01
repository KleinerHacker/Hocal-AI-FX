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

import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.video.ContentSource
import java.nio.file.Path
import java.util.UUID

/**
 * Controller of [VideoEditorWindow]: it gives the content of the versions to the player, cancels background actions and
 * keeps the state of the window in its file. It shows nothing. The view model owns it.
 *
 * Has to be used on the FX thread.
 */
internal class VideoEditorWindowController {

    private var statusStore = StatusStore(AppHome.statusFile)

    // The version asked for last and its content.
    private var current: Pair<UUID, ContentSource>? = null

    /** Sets the file the state of the window is kept in; without it that of [AppHome] is used. */
    fun useFiles(statusFile: Path) {
        statusStore = StatusStore(statusFile)
    }

    /** The stored state of the window. */
    fun loadStatus(): VideoEditorWindowStatus = statusStore.loadVideoEditorWindow()

    /** Stores the state of the window. */
    fun saveStatus(status: VideoEditorWindowStatus) {
        statusStore.save(status)
    }

    /**
     * The content of the version [entry] for the player. Asked again for the same version it gives the same object, so
     * a medium that was moved - a new model with the same versions - does not restart the video.
     */
    fun source(entry: HistoryEntryModel): ContentSource {
        val id = checkNotNull(entry.id) { "The version has no id" }
        current?.let { (known, content) -> if (known == id) return content }
        return ProjectManager.contentSource(entry).also { current = id to it }
    }

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) {
        AsyncTasks.cancel(id)
    }
}
