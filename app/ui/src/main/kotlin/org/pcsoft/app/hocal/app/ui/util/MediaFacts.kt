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

package org.pcsoft.app.hocal.app.ui.util

import javafx.beans.binding.Bindings
import javafx.beans.value.ObservableValue
import javafx.collections.ObservableList
import javafx.collections.transformation.FilteredList
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.util.function.Predicate

/**
 * The sizes in bytes of all versions of the medium of this value, the oldest first; they follow its history. Without a
 * medium there is no value.
 */
internal fun ObservableValue<ProjectMediaModel?>.versionSizes(): ObservableValue<List<Long>> = flatMap { medium ->
    val history = requireNotNull(medium).historyModels
    Bindings.createObjectBinding({ history.map(ProjectManager::contentSize) }, history)
}

/**
 * The tasks of this list that work on the medium of [media], those tagged with its id. Without a medium there are none.
 * The list follows both.
 */
internal fun ObservableList<TaskInfo>.ofMedium(media: ObservableValue<ProjectMediaModel?>): FilteredList<TaskInfo> =
    FilteredList(this).also { own ->
        own.predicateProperty().bind(
            media.map { medium ->
                val id = requireNotNull(medium).id
                Predicate<TaskInfo> { it.tag == id }
            }.orElse(Predicate { false }),
        )
    }
