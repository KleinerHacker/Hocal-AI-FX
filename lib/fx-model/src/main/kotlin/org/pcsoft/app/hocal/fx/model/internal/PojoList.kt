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

import javafx.collections.ModifiableObservableListBase

/**
 * Observable view onto a list of the plain model. It holds no entries itself: every read and write goes
 * to the source list. The source can be exchanged without a change event if the entries are equal.
 * Without a source the view is empty and drops what is added to it.
 */
internal class PojoList<T> : ModifiableObservableListBase<T>() {

    private var source: MutableList<T>? = null

    /** The entries as last reported, to recognize writes made on the source past this view. */
    private var known: List<T> = emptyList()

    override val size: Int
        get() = source?.size ?: 0

    override fun get(index: Int): T = source.orEmpty()[index]

    override fun add(index: Int, element: T) {
        if (source != null) super.add(index, element)
    }

    override fun set(index: Int, element: T): T = if (source == null) element else super.set(index, element)

    /** Copies [col] first, so that the view can be assigned to itself. */
    override fun setAll(col: MutableCollection<out T>): Boolean = super.setAll(ArrayList(col))

    override fun doAdd(index: Int, element: T) {
        backing().add(index, element)
        remember()
    }

    override fun doSet(index: Int, element: T): T = backing().set(index, element).also { remember() }

    override fun doRemove(index: Int): T = backing().removeAt(index).also { remember() }

    /** Makes the entries those of [entries], reporting nothing if they are the same instances already. */
    fun takeOver(entries: List<T>) {
        if (!sameEntries(this, entries)) setAll(ArrayList(entries))
    }

    /** Takes [newSource] as source and reports a change if its entries differ from the known ones. */
    fun read(newSource: MutableList<T>?) {
        source = newSource
        val before = known
        remember()
        if (before == known) return
        beginChange()
        nextReplace(0, known.size, before)
        endChange()
    }

    private fun backing(): MutableList<T> = source ?: throw IndexOutOfBoundsException("No list is wrapped")

    private fun remember() {
        known = ArrayList(source.orEmpty())
    }
}
