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

import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import org.pcsoft.app.hocal.fx.model.internal.BeanFields
import org.pcsoft.app.hocal.model.project.ProjectInfo
import java.time.Instant

/**
 * The model of a [ProjectInfo]: the fixed wrapper of one info object.
 *
 * @param info the wrapped info object.
 */
class ProjectInfoModel internal constructor(info: ProjectInfo) : ProjectPartModel<ProjectInfo>(info) {

    private val fields = BeanFields<ProjectInfo> { fireChanged() }

    /** Property of [ProjectInfo.created]. */
    val createdProperty: ObjectProperty<Instant?> = SimpleObjectProperty()

    /** Property of [ProjectInfo.modified]. */
    val modifiedProperty: ObjectProperty<Instant?> = SimpleObjectProperty()

    /** Value of [createdProperty]. */
    var created: Instant?
        get() = createdProperty.get()
        set(value) = createdProperty.set(value)

    /** Value of [modifiedProperty]. */
    var modified: Instant?
        get() = modifiedProperty.get()
        set(value) = modifiedProperty.set(value)

    init {
        fields.reference(createdProperty, "created")
        fields.reference(modifiedProperty, "modified")
        fields.rebind(info)
    }

    override fun refresh() = fields.refresh()
}
