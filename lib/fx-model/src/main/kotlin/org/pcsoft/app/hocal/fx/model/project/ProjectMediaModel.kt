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
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.util.*

/**
 * The model of a [ProjectMedia]: the fixed wrapper of one media file.
 *
 * @param media the wrapped media file.
 */
class ProjectMediaModel internal constructor(media: ProjectMedia) : ProjectPartModel<ProjectMedia>(media) {

    private val fields = BeanFields<ProjectMedia> { fireChanged() }

    /** Property of [ProjectMedia.id]. */
    val idProperty: ObjectProperty<UUID?> = SimpleObjectProperty()

    /** Property of [ProjectMedia.name]. */
    val nameProperty: StringProperty = SimpleStringProperty()

    /** Property of [ProjectMedia.history]; a view onto the list of the wrapped object. */
    val historyProperty: ListProperty<HistoryEntry> = SimpleListProperty()

    private val historyList = ModelList(historyProperty, ::HistoryEntryModel)

    /** Read-only models of the history, in the same order. */
    val historyModels: ObservableList<HistoryEntryModel> = historyList.models

    /** Value of [idProperty]. */
    var id: UUID?
        get() = idProperty.get()
        set(value) = idProperty.set(value)

    /** Value of [nameProperty]. The JVM name differs, because `getName` is the name of the property itself. */
    var name: String?
        @JvmName("getMediaName") get() = nameProperty.get()
        @JvmName("setMediaName") set(value) = nameProperty.set(value)

    /** Value of [historyProperty]; assigning writes the entries into the list of the wrapped object. */
    var history: List<HistoryEntry>
        get() = historyProperty.get()
        set(value) {
            historyProperty.setAll(ArrayList(value))
        }

    init {
        fields.reference(idProperty, "id")
        fields.string(nameProperty, "name")
        fields.modelList(historyList, "history")
        fields.rebind(media)
    }

    override fun refresh() = fields.refresh()
}
