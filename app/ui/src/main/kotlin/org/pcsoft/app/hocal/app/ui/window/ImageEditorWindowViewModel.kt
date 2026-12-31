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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.scene.image.Image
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
import java.text.MessageFormat
import java.util.ResourceBundle
import java.util.UUID

/**
 * View model of [ImageEditorWindow]: the edited medium, what follows from it and the one place that queues and stores an
 * edit.
 */
class ImageEditorWindowViewModel : ViewModel {

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** The medium that is edited; writable from outside. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** The title of the window: the name of the medium and of the application. */
    val title: ObservableValue<String> by lazy {
        media.flatMap { requireNotNull(it).nameProperty }.map { message("window.imageEditor.title", it) }
    }

    /**
     * The picture shown: the content of the newest version of the medium, so it changes with the history only. Content
     * that cannot be decoded gives a picture in the state of an error.
     */
    val image: ObservableValue<Image?> = media.flatMap {
        val history = requireNotNull(it).historyModels
        Bindings.createObjectBinding<Image?>({ decoded(history.last()) }, history)
    }

    /** `true` while a project is loaded; the media shown are about to go then. */
    val editingLocked: ReadOnlyBooleanProperty = ProjectManager.loadingProperty

    /** `true` while an edit of the medium waits or runs. */
    val editPending: BooleanBinding = Bindings.createBooleanBinding(
        {
            val id = media.get()?.id
            id != null && AsyncTasks.tasks.any { it.priority == TaskPriority.LOW && it.tag == id }
        },
        AsyncTasks.tasks,
        media,
    )

    /**
     * The one place that stores an edit: it queues [request] for the medium of the window. It is computed from the newest
     * version the medium has when its turn comes, and its result becomes the next version, from which the shown picture
     * and the history list follow. It goes on if the window is closed. It is called on the FX thread.
     *
     * @param report shows the message for the user if the edit could not be stored; called on the FX thread.
     */
    fun edit(request: ImageEditRequest, report: (String) -> Unit) {
        val medium = checkNotNull(media.get()) { "The window has no medium" }
        fullMessage(medium)?.let { return report(it) }
        val id = checkNotNull(medium.id)
        var content = ByteArray(0)
        var picture: Image? = null
        var edit: ImageEdit? = null
        var refused: String? = null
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
                    val message = failure?.let { message("window.imageEditor.error.store", it.message.orEmpty()) }
                    (message ?: refused)?.let(report)
                }
            },
        )
    }

    private fun current(id: UUID): ProjectMediaModel =
        checkNotNull(ProjectManager.findMedium(id)) { "The medium is no part of the project" }

    private fun fullMessage(medium: ProjectMediaModel): String? =
        if (medium.historyModels.size < ProjectFileFormat.HISTORY_MAX_SIZE) {
            null
        } else {
            message("window.imageEditor.error.full", ProjectFileFormat.HISTORY_MAX_SIZE)
        }

    // The message for the user if the edit could not be stored, otherwise null.
    private fun store(medium: ProjectMediaModel, edit: ImageEdit): String? = fullMessage(medium) ?: try {
        ProjectManager.addHistoryEntry(medium, edit.name, edit.content, edit.data)
        null
    } catch (exception: IOException) {
        message("window.imageEditor.error.store", exception.message.orEmpty())
    }

    private fun decoded(entry: HistoryEntryModel): Image =
        ProjectManager.resolveContent(entry).use(ImageFiles::read)
            // An empty stream is the plain way to a picture in the state of an error.
            ?: Image(InputStream.nullInputStream())

    private fun decoded(content: ByteArray): Image =
        checkNotNull(ImageFiles.read(content.inputStream())) { "The content cannot be read as a picture" }

    private fun message(key: String, argument: Any?): String = MessageFormat.format(resources.getString(key), argument)
}
