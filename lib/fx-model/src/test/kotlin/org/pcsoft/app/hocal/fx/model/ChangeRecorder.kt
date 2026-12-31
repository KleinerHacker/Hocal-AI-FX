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

package org.pcsoft.app.hocal.fx.model

import javafx.beans.Observable
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.Property
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * Counts the changes a view would see, one counter per watched property: every property gets a binding
 * on the text form of its value, the way a bound control hangs on it. The model objects are data
 * classes, so the text form covers the nested objects as well.
 */
internal class ChangeRecorder {

    private val counts = linkedMapOf<String, Int>()

    // The observable holds its bindings weakly only, so they are kept here.
    private val bindings = mutableListOf<StringBinding>()

    /** Puts [observable] under observation as [name]. */
    fun watch(name: String, observable: ObservableValue<*>) {
        val binding = Bindings.createStringBinding({ observable.value?.toString() ?: "null" }, observable)
        binding.addListener { _, _, _ -> counts[name] = counts.getValue(name) + 1 }
        counts[name] = 0
        bindings += binding
        binding.get()
    }

    /**
     * Puts [model], which is no observable value, under observation as [name]; [describe] gives the plain object
     * whose text form the view would show.
     */
    fun watch(name: String, model: Observable, describe: () -> Any?) {
        val binding = Bindings.createStringBinding({ describe()?.toString() ?: "null" }, model)
        binding.addListener { _, _, _ -> counts[name] = counts.getValue(name) + 1 }
        counts[name] = 0
        bindings += binding
        binding.get()
    }

    /** Sets every counter back to zero. */
    fun reset() = counts.keys.forEach { counts[it] = 0 }

    /** Number of changes counted for the property watched as [name]. */
    fun countOf(name: String): Int = counts.getValue(name)

    /** Fails unless every watched property reported a change. */
    fun assertAllFired() {
        val silent = counts.filterValues { it == 0 }.keys
        assertTrue(silent.isEmpty()) { "No change on: ${silent.joinToString()}" }
    }

    /** Fails if any watched property reported a change. */
    fun assertNoneFired() {
        val noisy = counts.filterValues { it > 0 }.keys
        assertTrue(noisy.isEmpty()) { "Unexpected change on: ${noisy.joinToString()}" }
    }

    /**
     * Proves one field: it is read from the plain object, and writes through the property and through a
     * binding reach the plain object and every watched property.
     *
     * @param property the field property.
     * @param read reads the field of the plain object.
     * @param first a value differing from the initial one.
     * @param second a value differing from [first].
     */
    fun <T> assertField(property: Property<T>, read: () -> Any?, first: T, second: T) {
        assertEquals(read(), property.value)

        reset()
        property.value = first
        assertEquals(first, read())
        assertAllFired()

        val source = SimpleObjectProperty(second)
        reset()
        @Suppress("UNCHECKED_CAST")
        property.bind(source as ObservableValue<out T>)
        assertEquals(second, read())
        assertAllFired()

        reset()
        source.set(first)
        assertEquals(first, read())
        assertAllFired()
        property.unbind()
    }
}

/**
 * Counts the invalidations of an observable.
 */
internal class Counter(observable: Observable) {

    /** Number of invalidations received. */
    var count = 0
        private set

    init {
        observable.addListener { count++ }
    }
}
