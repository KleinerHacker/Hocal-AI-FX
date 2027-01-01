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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.ContentSource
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

    /** All unfinished tasks; the status bar lists those of the medium. */
    val tasks: ObservableList<TaskInfo> get() = AsyncTasks.tasks

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) = controller.cancelTask(id)

    internal fun useFiles(statusFile: Path) = controller.useFiles(statusFile)

    internal fun loadStatus(): VideoEditorWindowStatus = controller.loadStatus()

    internal fun saveStatus(status: VideoEditorWindowStatus) = controller.saveStatus(status)
}
