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

package org.pcsoft.app.hocal.fx.model.internal

import javafx.beans.InvalidationListener
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.beans.property.ListProperty
import org.pcsoft.app.hocal.fx.model.project.ProjectPartModel
import java.util.IdentityHashMap

/**
 * The models of the entries of one list field, in the order of the list. A model is assigned to its entry by
 * identity, wraps that entry for good and is kept as long as the entry stays in the list; an entry replaced by
 * another object gets a new model.
 *
 * @property property the list property of the field.
 * @param factory creates the model of an entry.
 */
internal class ModelList<T : Any, M : ProjectPartModel<T>>(
    val property: ListProperty<T>,
    private val factory: (T) -> M,
) {

    private var entriesOfObject: List<*> = emptyList<T>()

    /** Reports a change inside an entry to the owning model. */
    var onEntryChange: () -> Unit = {}

    private val entryListener = InvalidationListener { onEntryChange() }
    private var entries = IdentityHashMap<T, M>()
    private val mutableModels: ObservableList<M> = FXCollections.observableArrayList()

    /** Read-only list of the entry models. */
    val models: ObservableList<M> = FXCollections.unmodifiableObservableList(mutableModels)

    /** Takes [view], the view onto the list of the wrapped object, as the list the models follow. */
    fun connect(view: List<*>) {
        entriesOfObject = view
    }

    /** Runs [readList], brings the models up to date and reads again those whose entry stayed in the list. */
    fun readAgain(readList: () -> Unit) {
        val known = mutableModels.toList()
        readList()
        sync()
        val kept = IdentityHashMap<M, Unit>()
        mutableModels.forEach { kept[it] = Unit }
        known.filter(kept::containsKey).forEach { it.refresh() }
    }

    /** Creates, keeps and drops models according to the entries of the list. */
    fun sync() {
        val next = IdentityHashMap<T, M>()
        val ordered = current().map { element ->
            next.getOrPut(element) { entries[element] ?: create(element) }
        }
        entries.forEach { (element, model) ->
            if (next[element] !== model) model.removeListener(entryListener)
        }
        entries = next
        if (ordered.size != mutableModels.size || ordered.indices.any { ordered[it] !== mutableModels[it] }) {
            mutableModels.setAll(ordered)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun current(): List<T> = entriesOfObject as List<T>

    private fun create(element: T): M = factory(element).also { it.addListener(entryListener) }
}
