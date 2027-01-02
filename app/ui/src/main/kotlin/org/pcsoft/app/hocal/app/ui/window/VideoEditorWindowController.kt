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
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.TrimVideoController
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoEdit
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.VideoEditRequest
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ContentTooLargeException
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.StagedContent
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoRange
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.util.UUID

/**
 * Controller of [VideoEditorWindow]: it gives the content of the versions to the player, queues, computes and stores an
 * edit of a video, cancels background actions and keeps the state of the window in its file. It shows nothing; a failure
 * is handed to the caller as a [VideoEditFailure]. The view model owns it.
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

    /**
     * Queues the trim of [medium] to [range], see [edit].
     *
     * @param name what the new version is called
     * @param onFailure gets why the video could not be trimmed; called on the FX thread
     */
    fun trim(medium: ProjectMediaModel, range: VideoRange, name: String, onFailure: (VideoEditFailure) -> Unit) {
        val tools = ProjectManager.videoTools ?: return fail(VideoEditFailure.Failed(""), onFailure)
        edit(medium, TrimVideoController(tools).request(range, name), onFailure)
    }

    /**
     * Queues [request] for [medium] with medium priority. It is computed from the newest version the medium has when its
     * turn comes, and its result becomes the next version. It goes on if the window is closed.
     *
     * @param onFailure gets why the edit could not be stored; called on the FX thread
     */
    fun edit(medium: ProjectMediaModel, request: VideoEditRequest, onFailure: (VideoEditFailure) -> Unit) {
        if (isFull(medium)) return fail(VideoEditFailure.Full, onFailure)
        val id = checkNotNull(medium.id)
        AsyncTasks.submit(
            asyncTask(request.kind, TaskPriority.MEDIUM, medium.name.orEmpty(), request.name, tag = id) {
                // A medium that was moved has a new model, so it is found by its id; a removed one drops the task.
                val source = asyncUiStep { ProjectManager.contentSource(current(id).historyModels.last()) }
                val edit = request.asyncApply(this, source)
                val content = asyncUiStep { ProjectManager.stageContent() }
                try {
                    // The work runs in a process of its own: a more important task stops it and it starts again later.
                    asyncStep(pausable = false) { edit.write(content::write) }
                    asyncUiStep(cancellable = false) { store(current(id), edit, content) }
                } finally {
                    content.discard()
                }
            }.asyncDone { result ->
                val problem = result.fold({ it }, ::failureOf)
                problem?.let { fail(it, onFailure) }
            },
        )
    }

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) {
        AsyncTasks.cancel(id)
    }

    private fun current(id: UUID): ProjectMediaModel =
        checkNotNull(ProjectManager.findMedium(id)) { "The medium is no part of the project" }

    private fun isFull(medium: ProjectMediaModel): Boolean =
        medium.historyModels.size >= ProjectFileFormat.HISTORY_MAX_SIZE

    // Why the edit could not be stored, otherwise null.
    private fun store(medium: ProjectMediaModel, edit: VideoEdit, content: StagedContent): VideoEditFailure? {
        if (isFull(medium)) return VideoEditFailure.Full
        ProjectManager.addHistoryEntry(medium, edit.name, content, edit.extension, edit.data)
        return null
    }

    private fun failureOf(error: Throwable): VideoEditFailure {
        logger.warn("The video cannot be edited", error)
        return when (error) {
            is ContentTooLargeException -> VideoEditFailure.TooLarge
            else -> VideoEditFailure.Failed(error.message.orEmpty())
        }
    }

    private fun fail(failure: VideoEditFailure, onFailure: (VideoEditFailure) -> Unit) {
        failedEdits++
        onFailure(failure)
    }

    companion object {
        /** How many edits failed since the application started; a waiting close does not go on behind one. */
        var failedEdits: Int = 0
            private set

        private val logger = LoggerFactory.getLogger(VideoEditorWindowController::class.java)
    }
}
