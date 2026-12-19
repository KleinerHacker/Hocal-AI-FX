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

package org.pcsoft.app.hocal.fx.model.project.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.fx.model.project.CREATED
import org.pcsoft.app.hocal.fx.model.project.LATER
import org.pcsoft.app.hocal.fx.model.project.LATEST
import org.pcsoft.app.hocal.fx.model.project.SampleData
import org.pcsoft.app.hocal.fx.model.project.entry
import org.pcsoft.app.hocal.fx.model.project.uuid
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData

/**
 * Tests of [HistoryEntryProperty], watched the way a view and the parent model watch it.
 */
class HistoryEntryPropertyTest {

    /** Stands for the media file carrying the entry. */
    private class Holder(var entry: HistoryEntry?)

    private val holder = Holder(entry())
    private val property = HistoryEntryProperty()
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        property.addListener { _ -> parentEvents++ }
        property.addListener { _, _, value -> holder.entry = value }
        property.set(holder.entry)
        recorder.watch("entry", property)
        recorder.watch("id", property.idProperty)
        recorder.watch("extension", property.extensionProperty)
        recorder.watch("created", property.createdProperty)
        recorder.watch("data", property.dataProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("entry", property) }

    /**
     * Use case: without an object the fields are empty.
     */
    @Test
    fun `fields are empty without an object`() {
        property.set(null)
        assertNull(property.id)
        assertNull(property.extension)
        assertNull(property.created)
        assertNull(property.data)
    }

    /**
     * Use case: every field is read and written through property and binding, reaching the root.
     */
    @Test
    fun `fields are written through property and binding`() {
        val pojo = holder.entry!!
        val root = watchRoot()
        root.assertField(property.idProperty, { pojo.id }, uuid(200), uuid(201))
        root.assertField(property.extensionProperty, { pojo.extension }, "jpg", "webp")
        root.assertField(property.createdProperty, { pojo.created }, LATER, LATEST)
        root.assertField(property.dataProperty, { pojo.data }, SampleData("first"), SampleData("second"))
        assertEquals(12, parentEvents)
        property.id = uuid(202)
        property.extension = "gif"
        property.created = CREATED
        property.data = OriginalEntryData
        assertEquals(HistoryEntry(uuid(202), "gif", CREATED, OriginalEntryData), pojo)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        holder.entry!!.apply {
            id = uuid(300)
            extension = "gif"
            created = LATER
            data = SampleData("past")
        }
        recorder.reset()
        property.refresh()
        recorder.assertAllFired()
        assertEquals(uuid(300), property.id)
        assertEquals("gif", property.extension)
        assertEquals(LATER, property.created)
        assertEquals(SampleData("past"), property.data)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: another object updates every field and is written into the parent.
     */
    @Test
    fun `exchange updates all fields`() {
        val other = HistoryEntry(uuid(310), "webp", LATER, SampleData("other"))
        recorder.reset()
        property.set(other)
        recorder.assertAllFired()
        assertEquals(other, holder.entry)
        assertEquals("webp", property.extension)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: an equal object keeps the fields quiet, later writes reach the new object only.
     */
    @Test
    fun `exchange with equal values keeps the fields quiet`() {
        val former = holder.entry!!
        val equal = former.copy()
        recorder.reset()
        property.set(equal)
        recorder.assertNoneFired()
        property.extension = "bmp"
        assertEquals("bmp", equal.extension)
        assertEquals("png", former.extension)
    }
}
