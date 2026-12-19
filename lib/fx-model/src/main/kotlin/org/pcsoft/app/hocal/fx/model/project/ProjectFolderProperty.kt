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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.property.*
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.fx.model.internal.ModelList
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import java.util.*

/**
 * The property model of a [ProjectFolder].
 */
class ProjectFolderProperty internal constructor() : ProjectPartProperty<ProjectFolder>(), ProjectContainerProperty {

    private val fields = BeanFields<ProjectFolder> { fireValueChangedEvent() }

    /** Property of [ProjectFolder.id]. */
    val idProperty: ObjectProperty<UUID?> = SimpleObjectProperty()

    /** Property of [ProjectFolder.name]. */
    val nameProperty: StringProperty = SimpleStringProperty()

    override val foldersProperty: ListProperty<ProjectFolder> = SimpleListProperty()

    private val folderList = ModelList(foldersProperty, ::ProjectFolderProperty)

    override val folderModels: ObservableList<ProjectFolderProperty> = folderList.models

    override val mediaProperty: ListProperty<ProjectMedia> = SimpleListProperty()

    private val mediaList = ModelList(mediaProperty, ::ProjectMediaProperty)

    override val mediaModels: ObservableList<ProjectMediaProperty> = mediaList.models

    /** Value of [idProperty]. */
    var id: UUID?
        get() = idProperty.get()
        set(value) = idProperty.set(value)

    /** Value of [nameProperty]. The JVM name differs, because `getName` is the name of the property itself. */
    var name: String?
        @JvmName("getFolderName") get() = nameProperty.get()
        @JvmName("setFolderName") set(value) = nameProperty.set(value)

    override var folders: List<ProjectFolder>
        get() = foldersProperty.get()
        set(value) {
            foldersProperty.setAll(ArrayList(value))
        }

    override var media: List<ProjectMedia>
        get() = mediaProperty.get()
        set(value) {
            mediaProperty.setAll(ArrayList(value))
        }

    init {
        fields.reference(idProperty, "id")
        fields.string(nameProperty, "name")
        fields.modelList(folderList, "folders")
        fields.modelList(mediaList, "media")
        addListener { fields.rebind(get()) }
        fields.rebind(get())
    }

    override fun refresh() = fields.refresh()
}
