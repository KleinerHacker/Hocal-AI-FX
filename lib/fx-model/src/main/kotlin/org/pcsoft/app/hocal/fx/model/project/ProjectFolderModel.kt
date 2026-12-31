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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.property.*
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.fx.model.internal.ModelList
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import java.util.*

/**
 * The model of a [ProjectFolder]: the fixed wrapper of one folder.
 *
 * @param folder the wrapped folder.
 */
class ProjectFolderModel internal constructor(folder: ProjectFolder) :
    ProjectPartModel<ProjectFolder>(folder), ProjectContainerModel {

    private val fields = BeanFields<ProjectFolder> { fireChanged() }

    /** Property of [ProjectFolder.id]. */
    val idProperty: ObjectProperty<UUID?> = SimpleObjectProperty()

    /** Property of [ProjectFolder.name]. */
    val nameProperty: StringProperty = SimpleStringProperty()

    override val foldersProperty: ListProperty<ProjectFolder> = SimpleListProperty()

    private val folderList = ModelList(foldersProperty, ::ProjectFolderModel)

    override val folderModels: ObservableList<ProjectFolderModel> = folderList.models

    override val mediaProperty: ListProperty<ProjectMedia> = SimpleListProperty()

    private val mediaList = ModelList(mediaProperty, ::ProjectMediaModel)

    override val mediaModels: ObservableList<ProjectMediaModel> = mediaList.models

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
        fields.rebind(folder)
    }

    override fun refresh() = fields.refresh()
}
