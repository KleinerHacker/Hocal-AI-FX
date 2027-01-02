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
import javafx.beans.value.ObservableBooleanValue
import javafx.beans.value.ObservableValue
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.TrimVideoTool
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoRange
import java.nio.file.Path
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * View model of [VideoEditorWindow]: the shown medium and what follows from it. The content of its versions and the
 * state file are the business of its [VideoEditorWindowController].
 */
class VideoEditorWindowViewModel : ViewModel {

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private val controller = VideoEditorWindowController()

    /** The video medium of the window; writable from outside. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** The title of the window: the name of the medium and of the application. */
    val title: ObservableValue<String> by lazy {
        media.flatMap { requireNotNull(it).nameProperty }
            .map { MessageFormat.format(resources.getString("window.videoEditor.title"), it) }
    }

    /**
     * The video shown: the content of the newest version of the medium. It is another object only if the newest version
     * is another one.
     */
    val source: ObservableValue<ContentSource?> = media.flatMap {
        val history = requireNotNull(it).historyModels
        Bindings.createObjectBinding<ContentSource?>({ controller.source(history.last()) }, history)
    }

    /** `true` while a project is loaded; the medium is about to go then. */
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

    /** `true` while the medium holds as many versions as it can. */
    val historyFull: ObservableBooleanValue by lazy {
        val versions = media.flatMap { Bindings.size(requireNotNull(it).historyModels) }
        Bindings.createBooleanBinding(
            { (versions.value?.toInt() ?: 0) >= ProjectFileFormat.HISTORY_MAX_SIZE },
            versions,
        )
    }

    /** All unfinished tasks; the status bar lists those of the medium. */
    val tasks: ObservableList<TaskInfo> get() = AsyncTasks.tasks

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) = controller.cancelTask(id)

    /**
     * Queues the trim of the medium of the window to [range], see [VideoEditorWindowController.trim]; the video and the
     * history list follow its result. It is called on the FX thread.
     *
     * @param report shows the message for the user if the video could not be trimmed; called on the FX thread.
     */
    fun trim(range: VideoRange, report: (String) -> Unit) {
        val medium = checkNotNull(media.get()) { "The window has no medium" }
        controller.trim(medium, range, resources.getString(TrimVideoTool.textKey)) { report(textOf(it)) }
    }

    private fun textOf(failure: VideoEditFailure): String = when (failure) {
        is VideoEditFailure.Full -> message("window.videoEditor.error.full", ProjectFileFormat.HISTORY_MAX_SIZE)
        is VideoEditFailure.TooLarge -> resources.getString("window.videoEditor.error.tooLarge")
        is VideoEditFailure.Failed -> message("window.videoEditor.error.trim", failure.reason)
    }

    private fun message(key: String, argument: Any?): String = MessageFormat.format(resources.getString(key), argument)

    internal fun useFiles(statusFile: Path) = controller.useFiles(statusFile)

    internal fun loadStatus(): VideoEditorWindowStatus = controller.loadStatus()

    internal fun saveStatus(status: VideoEditorWindowStatus) = controller.saveStatus(status)
}
