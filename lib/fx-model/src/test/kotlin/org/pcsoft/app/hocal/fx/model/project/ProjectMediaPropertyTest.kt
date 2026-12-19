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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry

/**
 * Tests of [ProjectMediaProperty], watched the way a view and the parent model watch it.
 */
class ProjectMediaPropertyTest {

    /** Stands for the container carrying the media file. */
    private class Holder(var media: ProjectMedia?)

    private val holder = Holder(media())
    private val property = ProjectMediaProperty()
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        property.addListener { _ -> parentEvents++ }
        property.addListener { _, _, value -> holder.media = value }
        property.set(holder.media)
        recorder.watch("media", property)
        recorder.watch("id", property.idProperty)
        recorder.watch("name", property.nameProperty)
        recorder.watch("history", property.historyProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("media", property) }

    /**
     * Use case: without an object the fields are empty, the history stays and drops what is added.
     */
    @Test
    fun `fields are empty without an object`() {
        val history = property.historyProperty.get()
        property.set(null)
        assertNull(property.id)
        assertNull(property.name)
        assertSame(history, property.history)
        property.historyProperty.add(entry(60))
        assertTrue(property.history.isEmpty())
        assertTrue(property.historyModels.isEmpty())
    }

    /**
     * Use case: id and name are read and written through property and binding, reaching the root.
     */
    @Test
    fun `plain fields are written through property and binding`() {
        val pojo = holder.media!!
        val root = watchRoot()
        root.assertField(property.idProperty, { pojo.id }, uuid(200), uuid(201))
        root.assertField(property.nameProperty, { pojo.name }, "First", "Second")
        assertEquals(6, parentEvents)
        property.id = uuid(202)
        property.name = "Short"
        assertEquals(uuid(202), pojo.id)
        assertEquals("Short", pojo.name)
    }

    /**
     * Use case: history entries written through property, accessor and binding land in the list of the
     * object itself and reach the root; assigning the list to itself keeps it.
     */
    @Test
    fun `history is written into the list of the object`() {
        val pojo = holder.media!!
        val history = pojo.history
        val root = watchRoot()

        property.historyProperty.add(entry(210))
        root.assertAllFired()
        assertEquals(2, history.size)
        assertSame(history[1], property.historyModels[1].get())

        property.history = property.history
        assertEquals(2, history.size)
        property.history = listOf(entry(220))
        assertSame(history, pojo.history)
        assertEquals(uuid(220), history.single().id)

        val source = SimpleObjectProperty<ObservableList<HistoryEntry>>(FXCollections.observableArrayList(entry(230)))
        root.reset()
        property.historyProperty.bind(source)
        assertEquals(uuid(230), history.single().id)
        root.assertAllFired()
        property.historyProperty.unbind()
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        holder.media!!.apply {
            id = uuid(300)
            name = "Past"
            history.add(entry(310))
        }
        recorder.reset()
        property.refresh()
        recorder.assertAllFired()
        assertEquals(uuid(300), property.id)
        assertEquals("Past", property.name)
        assertEquals(2, property.historyModels.size)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: another object updates every field, keeping the history list instance.
     */
    @Test
    fun `exchange updates all fields`() {
        val history = property.historyProperty.get()
        val other = ProjectMedia(uuid(320), "Other")
        recorder.reset()
        property.set(other)
        recorder.assertAllFired()
        assertSame(other, holder.media)
        assertEquals("Other", property.name)
        assertSame(history, property.historyProperty.get())
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: an equal object keeps the fields quiet, later writes reach the new object only.
     */
    @Test
    fun `exchange with equal values keeps the fields quiet`() {
        val former = holder.media!!
        val equal = media()
        recorder.reset()
        property.set(equal)
        recorder.assertNoneFired()
        property.name = "New"
        property.historyProperty.add(entry(330))
        assertEquals("New", equal.name)
        assertEquals(2, equal.history.size)
        assertEquals(1, former.history.size)
    }
}
