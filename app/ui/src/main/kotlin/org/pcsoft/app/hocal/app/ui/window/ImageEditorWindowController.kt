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

import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.ImageEditorWindowStatus
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEdit
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import java.io.IOException
import java.io.InputStream
import java.nio.file.Path
import java.util.UUID

/**
 * Controller of [ImageEditorWindow]: the one place that queues, computes and stores an edit of an image, reads the
 * pictures of the versions and keeps the state of the window in its file. It shows nothing; a failure is handed to the
 * caller as an [ImageEditFailure]. The view model owns it.
 *
 * Has to be used on the FX thread.
 */
internal class ImageEditorWindowController {

    private var statusStore = StatusStore(AppHome.statusFile)

    /** Sets the file the state of the window is kept in; without it that of [AppHome] is used. */
    fun useFiles(statusFile: Path) {
        statusStore = StatusStore(statusFile)
    }

    /** The stored state of the window. */
    fun loadStatus(): ImageEditorWindowStatus = statusStore.loadImageEditorWindow()

    /** Stores the state of the window. */
    fun saveStatus(status: ImageEditorWindowStatus) {
        statusStore.save(status)
    }

    /**
     * The picture of the version [entry]. Content that cannot be decoded gives a picture in the state of an error.
     */
    fun image(entry: HistoryEntryModel): Image =
        ProjectManager.resolveContent(entry).use(ImageFiles::read)
            // An empty stream is the plain way to a picture in the state of an error.
            ?: Image(InputStream.nullInputStream())

    /**
     * Queues [request] for [medium]. It is computed from the newest version the medium has when its turn comes, and its
     * result becomes the next version. It goes on if the window is closed.
     *
     * @param onFailure gets why the edit could not be stored; called on the FX thread
     */
    fun edit(medium: ProjectMediaModel, request: ImageEditRequest, onFailure: (ImageEditFailure) -> Unit) {
        if (isFull(medium)) return fail(ImageEditFailure.Full, onFailure)
        val id = checkNotNull(medium.id)
        var content = ByteArray(0)
        var picture: Image? = null
        var edit: ImageEdit? = null
        var refused: ImageEditFailure? = null
        AsyncTasks.submit(
            asyncTask(request.kind, TaskPriority.LOW, medium.name.orEmpty(), request.name, tag = id) {
                // A medium that was moved has a new model, so it is found by its id; a removed one drops the task.
                asyncUiStep(cancellable = true) {
                    content = ProjectManager.resolveContent(current(id).historyModels.last()).use { it.readAllBytes() }
                }
                asyncStep(cancellable = true) { picture = decoded(content) }
                request.addTo(this, { checkNotNull(picture) }) { edit = it }
                asyncUiStep { refused = store(current(id), checkNotNull(edit)) }
                asyncDone { failure ->
                    val problem = failure?.let { ImageEditFailure.NotStored(it.message.orEmpty()) } ?: refused
                    problem?.let { fail(it, onFailure) }
                }
            },
        )
    }

    private fun current(id: UUID): ProjectMediaModel =
        checkNotNull(ProjectManager.findMedium(id)) { "The medium is no part of the project" }

    private fun isFull(medium: ProjectMediaModel): Boolean =
        medium.historyModels.size >= ProjectFileFormat.HISTORY_MAX_SIZE

    // Why the edit could not be stored, otherwise null.
    private fun store(medium: ProjectMediaModel, edit: ImageEdit): ImageEditFailure? {
        if (isFull(medium)) return ImageEditFailure.Full
        return try {
            ProjectManager.addHistoryEntry(medium, edit.name, edit.content, edit.data)
            null
        } catch (exception: IOException) {
            ImageEditFailure.NotStored(exception.message.orEmpty())
        }
    }

    private fun decoded(content: ByteArray): Image =
        checkNotNull(ImageFiles.read(content.inputStream())) { "The content cannot be read as a picture" }

    private fun fail(failure: ImageEditFailure, onFailure: (ImageEditFailure) -> Unit) {
        failedEdits++
        onFailure(failure)
    }

    companion object {
        /** How many edits failed since the application started; a waiting close does not go on behind one. */
        var failedEdits: Int = 0
            private set
    }
}
