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
import javafx.beans.property.ListProperty
import javafx.beans.property.Property
import javafx.beans.property.ReadOnlyObjectWrapper
import org.pcsoft.app.hocal.fx.model.project.ProjectPartModel

/**
 * One registered field of [BeanFields].
 */
internal interface BeanField {

    /** Connects the field with [bean], or disconnects it for `null`. */
    fun attach(bean: Any?)

    /** Reads the value of the connected object into the property. */
    fun read()
}

/**
 * A field with a plain value. A bound property keeps the bound value and writes it into every object
 * attached to it. `null` is never written, because no field of the plain model accepts it.
 */
internal class ValueField<T>(
    private val owner: BeanFields<*>,
    private val property: Property<T>,
    private val empty: T?,
    private val adapterFactory: (Any) -> Property<T>,
) : BeanField {

    private var adapter: Property<T>? = null

    init {
        property.addListener {
            write(property.value)
            owner.report()
        }
    }

    override fun attach(bean: Any?) {
        adapter = bean?.let(adapterFactory)
    }

    override fun read() {
        if (property.isBound) {
            write(property.value)
            return
        }
        val target = adapter
        val value = if (target == null) empty else target.value
        // Equal values are not written, so that an exchange of the object stays quiet.
        if (property.value != value) property.value = value
    }

    private fun write(value: T?) {
        val target = adapter ?: return
        if (value != null && target.value !== value) target.value = value
    }
}

/**
 * A list field. The property holds an observable view onto the list of the plain object itself, and keeps
 * that view across exchanges of the object. A foreign list set on or bound to the property is written
 * into the list of the plain object entry by entry.
 */
internal class ListField<T>(
    private val owner: BeanFields<*>,
    private val property: ListProperty<T>,
    private val models: ModelList<*, *>?,
    private val adapterFactory: (Any) -> Property<MutableList<T>>,
) : BeanField {

    private var adapter: Property<MutableList<T>>? = null
    private val view = PojoList<T>()

    init {
        property.set(view)
        models?.connect(view)
        property.addListener(InvalidationListener {
            val value = property.get()
            if (value !== view) view.takeOver(value.orEmpty())
            if (value == null) property.set(view)
            models?.sync()
            owner.report()
        })
    }

    override fun attach(bean: Any?) {
        adapter = bean?.let(adapterFactory)
    }

    override fun read() {
        if (models == null) readList() else models.readAgain(::readList)
    }

    private fun readList() {
        view.read(adapter?.value)
        val value = property.get()
        when {
            value === view -> Unit
            property.isBound -> view.takeOver(value.orEmpty())
            !sameEntries(value, view) -> value.setAll(ArrayList(view))
        }
    }
}

/** Whether both lists hold the same instances in the same order. */
internal fun sameEntries(first: List<*>, second: List<*>): Boolean =
    first.size == second.size && first.indices.all { first[it] === second[it] }

/**
 * A field whose value has a model of its own. The field is read only: [holder] belongs to the owning model and
 * keeps the model of the nested object. Reading the field keeps that model while the plain object is the same
 * instance and refreshes it; another instance gets a new model.
 */
internal class ModelField<T : Any, M : ProjectPartModel<T>>(
    private val owner: BeanFields<*>,
    private val holder: ReadOnlyObjectWrapper<M?>,
    private val factory: (T) -> M,
    private val adapterFactory: (Any) -> Property<T>,
) : BeanField {

    private var adapter: Property<T>? = null

    // The same instance for the life of the field, so that it can be removed again.
    private val nestedListener = InvalidationListener { owner.report() }

    override fun attach(bean: Any?) {
        adapter = bean?.let(adapterFactory)
    }

    override fun read() {
        val value = adapter?.value
        val current = holder.get()
        if (current != null && current.pojo === value) {
            current.refresh()
            return
        }
        current?.removeListener(nestedListener)
        holder.set(value?.let(factory)?.also { it.addListener(nestedListener) })
    }
}
