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

package org.pcsoft.app.hocal.fx.model.project.history

import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import org.pcsoft.app.hocal.fx.model.ThumbnailState
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.fx.model.project.ProjectPartModel
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import java.time.Instant
import java.util.*

/**
 * The model of a [HistoryEntry]: the fixed wrapper of one history entry.
 *
 * @param entry the wrapped history entry.
 */
class HistoryEntryModel internal constructor(entry: HistoryEntry) : ProjectPartModel<HistoryEntry>(entry) {

    private val fields = BeanFields<HistoryEntry> { fireChanged() }

    /** Property of [HistoryEntry.id]. */
    val idProperty: ObjectProperty<UUID?> = SimpleObjectProperty()

    /** Property of [HistoryEntry.extension]. */
    val extensionProperty: StringProperty = SimpleStringProperty()

    /** Property of [HistoryEntry.created]. */
    val createdProperty: ObjectProperty<Instant?> = SimpleObjectProperty()

    /** Property of [HistoryEntry.data]. */
    val dataProperty: ObjectProperty<HistoryEntryData?> = SimpleObjectProperty()

    /** Property of [HistoryEntry.name]. */
    val nameProperty: StringProperty = SimpleStringProperty()

    private val thumbnailStateWrapper = ReadOnlyObjectWrapper(this, "thumbnailState", ThumbnailState.MISSING)

    /**
     * Where the thumbnail of the version stands, kept up to date by the `ProjectManager`; read-only. It is no field of
     * the entry: it is not saved, and its change reports nothing on the model.
     */
    val thumbnailStateProperty: ReadOnlyObjectProperty<ThumbnailState> = thumbnailStateWrapper.readOnlyProperty

    /** Value of [thumbnailStateProperty]; written by this module only. */
    var thumbnailState: ThumbnailState
        get() = thumbnailStateProperty.get()
        internal set(value) = thumbnailStateWrapper.set(value)

    /** Value of [idProperty]. */
    var id: UUID?
        get() = idProperty.get()
        set(value) = idProperty.set(value)

    /** Value of [extensionProperty]. */
    var extension: String?
        get() = extensionProperty.get()
        set(value) = extensionProperty.set(value)

    /** Value of [createdProperty]. */
    var created: Instant?
        get() = createdProperty.get()
        set(value) = createdProperty.set(value)

    /** Value of [dataProperty]. */
    var data: HistoryEntryData?
        get() = dataProperty.get()
        set(value) = dataProperty.set(value)

    /** Value of [nameProperty]. */
    var name: String?
        @JvmName("getEntryName") get() = nameProperty.get()
        @JvmName("setEntryName") set(value) = nameProperty.set(value)

    init {
        fields.reference(idProperty, "id")
        fields.string(extensionProperty, "extension")
        fields.reference(createdProperty, "created")
        fields.reference(dataProperty, "data")
        fields.string(nameProperty, "name")
        fields.rebind(entry)
    }

    override fun refresh() = fields.refresh()
}
