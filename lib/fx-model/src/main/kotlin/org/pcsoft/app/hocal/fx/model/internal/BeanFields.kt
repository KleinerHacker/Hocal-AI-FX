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

import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.Property
import javafx.beans.property.StringProperty
import javafx.beans.property.adapter.JavaBeanBooleanPropertyBuilder
import javafx.beans.property.adapter.JavaBeanIntegerPropertyBuilder
import javafx.beans.property.adapter.JavaBeanObjectPropertyBuilder
import javafx.beans.property.adapter.JavaBeanStringPropertyBuilder
import org.pcsoft.app.hocal.fx.model.project.ProjectPartProperty

/**
 * The field properties of one property model and their connection to the object behind it.
 *
 * A property model declares its field properties itself and registers every one of them here once, in the
 * order the fields are declared. A field is resolved by its name through the builders of
 * `javafx.beans.property.adapter`; a wrong name only fails when an object is bound. Every write through a
 * field property reaches the plain object and is reported to the owning model. Reading the plain object
 * ([rebind], [refresh]) is quiet towards it.
 *
 * @param B type of the wrapped object.
 * @param fireEvent reports a change on the owning model.
 */
internal class BeanFields<B : Any>(private val fireEvent: () -> Unit) {

    private val fields = mutableListOf<BeanField>()
    private var bean: B? = null
    private var quiet = 0

    /** Ties [property] to the `String` field [name]; it holds `null` while no object is bound. */
    fun string(property: StringProperty, name: String) {
        fields += ValueField(this, property, null) {
            JavaBeanStringPropertyBuilder.create().bean(it).name(name).build()
        }
    }

    /** Ties [property] to the `Int` field [name]; it holds `0` while no object is bound. */
    fun integer(property: IntegerProperty, name: String) {
        fields += ValueField<Number>(this, property, 0) {
            JavaBeanIntegerPropertyBuilder.create().bean(it).name(name).build()
        }
    }

    /** Ties [property] to the `Boolean` field [name]; it holds `false` while no object is bound. */
    fun boolean(property: BooleanProperty, name: String) {
        fields += ValueField(this, property, false) {
            JavaBeanBooleanPropertyBuilder.create().bean(it).name(name).build()
        }
    }

    /** Ties [property] to the object field [name], whose type has no property model of its own. */
    fun <T> reference(property: Property<T>, name: String) {
        fields += ValueField(this, property, null) { objectAdapter(it, name) }
    }

    /** Ties [property] to the list field [name], whose entries have no property model of their own. */
    fun <T> list(property: ListProperty<T>, name: String) {
        fields += ListField(this, property, null) { objectAdapter(it, name) }
    }

    /** Ties the list property of [models] to the list field [name] and keeps the entry models up to date. */
    fun <T : Any, M : ProjectPartProperty<T>> modelList(models: ModelList<T, M>, name: String) {
        models.onEntryChange = ::report
        fields += ListField(this, models.property, models) { objectAdapter(it, name) }
    }

    /**
     * Ties [property], the property model of a nested object, to the field [name]. [refreshNested] has to
     * be the `refresh` of that model.
     */
    fun <T : Any> model(property: ObjectProperty<T?>, name: String, refreshNested: () -> Unit) {
        fields += ModelField(this, property, refreshNested) { objectAdapter(it, name) }
    }

    /** Binds all fields to [target] and reads them; does nothing if [target] is the bound object already. */
    fun rebind(target: B?) {
        if (target === bean) return
        bean = target
        quietly {
            fields.forEach {
                it.attach(target)
                it.read()
            }
        }
    }

    /** Reads all fields again and reports exactly once on the owning model. */
    fun refresh() {
        quietly { fields.forEach { it.read() } }
        report()
    }

    /** Reports a change on the owning model, unless the plain object is being read right now. */
    fun report() {
        if (quiet == 0) fireEvent()
    }

    private fun quietly(action: () -> Unit) {
        quiet++
        try {
            action()
        } finally {
            quiet--
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> objectAdapter(target: Any, name: String): Property<T> =
        JavaBeanObjectPropertyBuilder.create().bean(target).name(name).build() as Property<T>
}
