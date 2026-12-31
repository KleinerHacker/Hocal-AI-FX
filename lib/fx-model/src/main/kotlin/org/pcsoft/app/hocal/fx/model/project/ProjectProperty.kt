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

import javafx.beans.InvalidationListener
import javafx.beans.property.ListProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.fx.model.internal.ModelList
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * The holder of a [Project], the root of the model tree and the one object that is exchanged: "New" and a later
 * loading set another project into it. A change of any field anywhere in the tree reports on it to every
 * [InvalidationListener].
 *
 * @param project the project wrapped from the start.
 */
class ProjectProperty(project: Project) : SimpleObjectProperty<Project?>(project), ProjectContainerModel {

    private val fields = BeanFields<Project> { fireValueChangedEvent() }

    private val infoWrapper = ReadOnlyObjectWrapper<ProjectInfoModel?>()

    /** Model of [Project.info]; a new model after the info object was exchanged, `null` without a project. */
    val infoProperty: ReadOnlyObjectProperty<ProjectInfoModel?> = infoWrapper.readOnlyProperty

    override val foldersProperty: ListProperty<ProjectFolder> = SimpleListProperty()

    private val folderList = ModelList(foldersProperty, ::ProjectFolderModel)

    override val folderModels: ObservableList<ProjectFolderModel> = folderList.models

    override val mediaProperty: ListProperty<ProjectMedia> = SimpleListProperty()

    private val mediaList = ModelList(mediaProperty, ::ProjectMediaModel)

    override val mediaModels: ObservableList<ProjectMediaModel> = mediaList.models

    /** Value of [infoProperty]. */
    val info: ProjectInfoModel?
        get() = infoProperty.get()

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
        fields.model(infoWrapper, "info", ::ProjectInfoModel)
        fields.modelList(folderList, "folders")
        fields.modelList(mediaList, "media")
        // An invalidation listener: a change listener would miss the exchange against an equal object.
        addListener { fields.rebind(get()) }
        fields.rebind(get())
    }

    /**
     * Reads the whole tree again after it was written past this model and reports once on this model.
     */
    fun refresh() {
        fields.refresh()
    }
}
