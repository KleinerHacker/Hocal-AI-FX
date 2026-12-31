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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.project.history.HistoryEntry

/**
 * Tests of [ProjectMediaModel], watched the way a view and the parent model watch it.
 */
class ProjectMediaModelTest {

    private val pojo = media()
    private val model = ProjectMediaModel(pojo)
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        model.addListener { _ -> parentEvents++ }
        recorder.watch("media", model) { pojo }
        recorder.watch("id", model.idProperty)
        recorder.watch("name", model.nameProperty)
        recorder.watch("history", model.historyProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("media", model) { pojo } }

    /**
     * Use case: the fields show the wrapped media file and its history entries have models.
     */
    @Test
    fun `fields are read from the wrapped media file`() {
        assertSame(pojo, model.pojo)
        assertEquals(pojo.id, model.id)
        assertEquals(pojo.name, model.name)
        assertSame(pojo.history[0], model.historyModels.single().pojo)
    }

    /**
     * Use case: id and name are read and written through property and binding, reaching the root.
     */
    @Test
    fun `plain fields are written through property and binding`() {
        val root = watchRoot()
        root.assertField(model.idProperty, { pojo.id }, uuid(200), uuid(201))
        root.assertField(model.nameProperty, { pojo.name }, "First", "Second")
        assertEquals(6, parentEvents)
        model.id = uuid(202)
        model.name = "Short"
        assertEquals(uuid(202), pojo.id)
        assertEquals("Short", pojo.name)
    }

    /**
     * Use case: history entries written through property, accessor and binding land in the list of the
     * object itself and reach the root; assigning the list to itself keeps it.
     */
    @Test
    fun `history is written into the list of the object`() {
        val history = pojo.history
        val root = watchRoot()

        model.historyProperty.add(edit(210))
        root.assertAllFired()
        assertEquals(2, history.size)
        assertSame(history[1], model.historyModels[1].pojo)

        model.history = model.history
        assertEquals(2, history.size)
        model.history = listOf(entry(220))
        assertSame(history, pojo.history)
        assertEquals(uuid(220), history.single().id)

        val source = SimpleObjectProperty<ObservableList<HistoryEntry>>(FXCollections.observableArrayList(entry(230)))
        root.reset()
        model.historyProperty.bind(source)
        assertEquals(uuid(230), history.single().id)
        root.assertAllFired()
        model.historyProperty.unbind()
    }

    /**
     * Use case: a history entry is added, replaced and removed, its model is created and dropped, the models of
     * the others stay.
     */
    @Test
    fun `history models follow the entries`() {
        val first = model.historyModels.single()

        model.historyProperty.add(edit(340))
        assertEquals(2, model.historyModels.size)
        assertSame(first, model.historyModels[0])

        model.historyProperty[1] = edit(350)
        assertNotSame(pojo.history[0], pojo.history[1])
        assertSame(pojo.history[1], model.historyModels[1].pojo)
        assertEquals(uuid(350), model.historyModels[1].id)

        model.historyProperty.removeAt(0)
        assertEquals(uuid(350), model.historyModels.single().id)
    }

    /**
     * Use case: a change inside a history model reaches the media file.
     */
    @Test
    fun `a change in a history entry reaches the media file`() {
        parentEvents = 0
        model.historyModels.single().extension = "jpg"
        assertEquals(1, parentEvents)
        assertEquals("jpg", pojo.history.single().extension)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        val first = model.historyModels.single()
        pojo.apply {
            id = uuid(300)
            name = "Past"
            history.add(edit(310))
        }
        recorder.reset()
        model.refresh()
        recorder.assertAllFired()
        assertEquals(uuid(300), model.id)
        assertEquals("Past", model.name)
        assertEquals(2, model.historyModels.size)
        assertSame(first, model.historyModels[0])
        assertEquals(1, parentEvents)
    }
}
