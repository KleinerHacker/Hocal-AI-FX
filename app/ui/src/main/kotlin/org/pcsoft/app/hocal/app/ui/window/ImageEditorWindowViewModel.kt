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
import javafx.collections.ObservableList
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.data.ImageEditorWindowStatus
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import java.nio.file.Path
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * View model of [ImageEditorWindow]: the edited medium and what follows from it. Edits, pictures and the state file are
 * the business of its [ImageEditorWindowController].
 */
class ImageEditorWindowViewModel : ViewModel {

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private val controller = ImageEditorWindowController()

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
        Bindings.createObjectBinding<Image?>({ controller.image(history.last()) }, history)
    }

    /** `true` while a project is loaded; the media shown are about to go then. */
    val editingLocked: ReadOnlyBooleanProperty = ProjectManager.loadingProperty

    /** `true` while an edit of the medium waits or runs. */
    val editPending: BooleanBinding = Bindings.createBooleanBinding(
        {
            val id = media.get()?.id
            id != null && AsyncTasks.tasks.any { it.priority == TaskPriority.MEDIUM && it.tag == id }
        },
        AsyncTasks.tasks,
        media,
    )

    /** Whether an OpenCL device runs the image filters. */
    val gpuAvailable: ReadOnlyBooleanProperty get() = FilterRuntime.shared.gpuAvailableProperty

    /** All unfinished tasks; the status bar lists those of the medium. */
    val tasks: ObservableList<TaskInfo> get() = AsyncTasks.tasks

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) = controller.cancelTask(id)

    /**
     * Queues [request] for the medium of the window, see [ImageEditorWindowController.edit]; the shown picture and the
     * history list follow its result. It is called on the FX thread.
     *
     * @param report shows the message for the user if the edit could not be stored; called on the FX thread.
     */
    fun edit(request: ImageEditRequest, report: (String) -> Unit) {
        val medium = checkNotNull(media.get()) { "The window has no medium" }
        controller.edit(medium, request) { report(textOf(it)) }
    }

    internal fun useFiles(statusFile: Path) = controller.useFiles(statusFile)

    internal fun loadStatus(): ImageEditorWindowStatus = controller.loadStatus()

    internal fun saveStatus(status: ImageEditorWindowStatus) = controller.saveStatus(status)

    private fun textOf(failure: ImageEditFailure): String = when (failure) {
        is ImageEditFailure.Full -> message("window.imageEditor.error.full", ProjectFileFormat.HISTORY_MAX_SIZE)
        is ImageEditFailure.NotStored -> message("window.imageEditor.error.store", failure.reason)
    }

    private fun message(key: String, argument: Any?): String = MessageFormat.format(resources.getString(key), argument)
}
