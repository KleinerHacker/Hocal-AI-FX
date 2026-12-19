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

import javafx.beans.InvalidationListener
import javafx.beans.Observable
import javafx.beans.property.ListProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.fx.model.project.ProjectPartProperty
import java.util.IdentityHashMap

/**
 * The property models of the entries of one list field, in the order of the list. A model is assigned
 * to its entry by identity and kept as long as that entry stays in the list.
 *
 * @property property the list property of the field.
 */
internal class ModelList<T : Any, M : ProjectPartProperty<T>>(
    val property: ListProperty<T>,
    private val factory: () -> M,
) {

    private var entriesOfObject: List<*> = emptyList<T>()

    private inner class Entry(var element: T, val model: M) : InvalidationListener {

        override fun invalidated(observable: Observable) {
            val value = model.get()
            if (value != null && value !== element) replace(this, value) else onEntryChange()
        }
    }

    /** Reports a change inside an entry to the owning model. */
    var onEntryChange: () -> Unit = {}

    private var entries = IdentityHashMap<T, Entry>()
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
        val next = IdentityHashMap<T, Entry>()
        val ordered = current().map { element ->
            next.getOrPut(element) { entries[element] ?: create(element) }.model
        }
        entries.forEach { (element, entry) ->
            if (next[element] !== entry) entry.model.removeListener(entry)
        }
        entries = next
        if (ordered.size != mutableModels.size || ordered.indices.any { ordered[it] !== mutableModels[it] }) {
            mutableModels.setAll(ordered)
        }
        next.values.forEach { if (it.model.get() !== it.element) it.model.set(it.element) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun current(): List<T> = entriesOfObject as List<T>

    private fun create(element: T): Entry {
        val model = factory()
        model.set(element)
        return Entry(element, model).also { model.addListener(it) }
    }

    /** An entry model got another object: that object takes the place of the former one in the list. */
    private fun replace(entry: Entry, value: T) {
        val list = property.get()
        val index = list.indexOfFirst { it === entry.element }
        entries.remove(entry.element)
        entry.element = value
        if (entries.containsKey(value)) entry.model.removeListener(entry) else entries[value] = entry
        list[index] = value
    }
}
