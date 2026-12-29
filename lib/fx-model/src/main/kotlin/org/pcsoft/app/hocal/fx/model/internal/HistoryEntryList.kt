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

package org.pcsoft.app.hocal.fx.model.internal

import javafx.beans.Observable
import javafx.beans.binding.ListBinding
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel

/**
 * A read-only list of versions that is computed from [sources] and follows them. It reports a change only if other
 * versions are in it than before; most changes of a project, a new name for instance, leave it as it is.
 *
 * @param sources what the list depends on; whoever changes something else it depends on calls [invalidate].
 * @param compute the versions, in their order.
 */
internal class HistoryEntryList(
    vararg sources: Observable,
    private val compute: () -> List<HistoryEntryModel>,
) : ListBinding<HistoryEntryModel>() {

    private var current: ObservableList<HistoryEntryModel> = FXCollections.emptyObservableList()

    init {
        bind(*sources)
    }

    // The binding reports every other list object as a change. A model is equal to itself only.
    override fun computeValue(): ObservableList<HistoryEntryModel> {
        val entries = compute()
        if (entries != current) {
            current = FXCollections.unmodifiableObservableList(FXCollections.observableArrayList(entries))
        }
        return current
    }
}
