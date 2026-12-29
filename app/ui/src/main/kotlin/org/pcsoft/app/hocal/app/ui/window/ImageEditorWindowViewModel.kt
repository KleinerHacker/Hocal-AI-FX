/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEdit
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import java.io.IOException
import java.io.InputStream
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * View model of [ImageEditorWindow]: the edited medium, what follows from it and the one place that stores an edit.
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

    /** `true` while the project is saved, loaded or changed by an operation; no edit can be stored then. */
    val editingLocked: BooleanBinding = ProjectManager.savingProperty
        .or(ProjectManager.importingProperty)
        .or(ProjectManager.loadingProperty)
        .or(ProjectManager.movingProperty)

    /**
     * The one place that stores an edit: the result of every tool and filter becomes the newest version of the medium,
     * from which the shown picture and the history list follow. It is called on the FX thread.
     *
     * @return the message for the user if the edit could not be stored, otherwise `null`.
     */
    fun store(edit: ImageEdit): String? {
        val medium = checkNotNull(media.get()) { "The window has no medium" }
        if (medium.historyModels.size >= ProjectFileFormat.HISTORY_MAX_SIZE) {
            return message("window.imageEditor.error.full", ProjectFileFormat.HISTORY_MAX_SIZE)
        }
        return try {
            ProjectManager.addHistoryEntry(medium, edit.name, edit.content, edit.data)
            null
        } catch (exception: IOException) {
            message("window.imageEditor.error.store", exception.message.orEmpty())
        }
    }

    private fun decoded(entry: HistoryEntryModel): Image =
        ProjectManager.resolveContent(entry).use(ImageFiles::read)
            // An empty stream is the plain way to a picture in the state of an error.
            ?: Image(InputStream.nullInputStream())

    private fun message(key: String, argument: Any?): String = MessageFormat.format(resources.getString(key), argument)
}
