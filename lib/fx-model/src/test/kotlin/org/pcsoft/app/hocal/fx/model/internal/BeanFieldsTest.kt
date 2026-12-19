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
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleStringProperty
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plain object with the field types no property model uses yet.
 */
class SampleBean(var count: Int = 7, var active: Boolean = true, var tags: MutableList<String> = mutableListOf("a"))

/**
 * Tests of [BeanFields] for the registrations no property model uses.
 */
class BeanFieldsTest {

    private var reports = 0
    private val fields = BeanFields<SampleBean> { reports++ }
    private val count: IntegerProperty = SimpleIntegerProperty()
    private val active: BooleanProperty = SimpleBooleanProperty()
    private val tags: ListProperty<String> = SimpleListProperty()

    init {
        fields.integer(count, "count")
        fields.boolean(active, "active")
        fields.list(tags, "tags")
    }

    /**
     * Use case: integer, boolean and plain list fields are read, written and reported.
     */
    @Test
    fun `fields are read and written`() {
        val bean = SampleBean()
        fields.rebind(bean)
        assertEquals(7, count.get())
        assertTrue(active.get())
        assertEquals(listOf("a"), tags.get())
        assertEquals(0, reports)

        count.set(1000)
        active.set(false)
        tags.add("b")
        assertEquals(1000, bean.count)
        assertFalse(bean.active)
        assertEquals(listOf("a", "b"), bean.tags)
        assertEquals(3, reports)

        bean.count = 3
        bean.active = true
        fields.refresh()
        assertEquals(3, count.get())
        assertTrue(active.get())
        assertEquals(4, reports)
    }

    /**
     * Use case: without an object the fields hold their empty values and writes go nowhere.
     */
    @Test
    fun `fields are empty without an object`() {
        fields.rebind(SampleBean())
        fields.rebind(null)
        assertEquals(0, count.get())
        assertFalse(active.get())
        assertTrue(tags.isEmpty())
        count.set(5)
        tags.add("dropped")
        assertTrue(tags.isEmpty())
        fields.refresh()
        assertEquals(0, count.get())
        val bean = SampleBean()
        fields.rebind(bean)
        assertEquals(7, bean.count)
        assertEquals(listOf("a"), tags.get())
    }

    /**
     * Use case: a name which is no property of the object fails when the object is bound.
     */
    @Test
    fun `wrong field name fails at binding`() {
        val wrong = BeanFields<SampleBean> {}
        wrong.string(SimpleStringProperty(), "unknown")
        assertThrows(Exception::class.java) { wrong.rebind(SampleBean()) }
    }
}
