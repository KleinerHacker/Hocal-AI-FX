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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.project.ProjectInfo

/**
 * Tests of [ProjectInfoProperty], watched the way a view and the parent model watch it.
 */
class ProjectInfoPropertyTest {

    /** Stands for the project carrying the info. */
    private class Holder(var info: ProjectInfo?)

    private val holder = Holder(ProjectInfo("Demo", CREATED, CREATED))
    private val property = ProjectInfoProperty()
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        property.addListener { _ -> parentEvents++ }
        property.addListener { _, _, value -> holder.info = value }
        property.set(holder.info)
        recorder.watch("info", property)
        recorder.watch("name", property.nameProperty)
        recorder.watch("created", property.createdProperty)
        recorder.watch("modified", property.modifiedProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("info", property) }

    /**
     * Use case: without an object the fields are empty and writes are dropped.
     */
    @Test
    fun `fields are empty without an object`() {
        property.set(null)
        assertNull(property.name)
        assertNull(property.created)
        assertNull(property.modified)
    }

    /**
     * Use case: every field is read and written through property and binding, reaching the root.
     */
    @Test
    fun `fields are written through property and binding`() {
        val pojo = holder.info!!
        val root = watchRoot()
        root.assertField(property.nameProperty, { pojo.name }, "First", "Second")
        root.assertField(property.createdProperty, { pojo.created }, LATER, LATEST)
        root.assertField(property.modifiedProperty, { pojo.modified }, LATER, LATEST)
        assertEquals(9, parentEvents)
        property.name = "Short"
        property.created = CREATED
        property.modified = CREATED
        assertEquals(ProjectInfo("Short", CREATED, CREATED), pojo)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        holder.info!!.apply {
            name = "Past"
            created = LATER
            modified = LATEST
        }
        recorder.reset()
        property.refresh()
        recorder.assertAllFired()
        assertEquals("Past", property.name)
        assertEquals(LATER, property.created)
        assertEquals(LATEST, property.modified)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: another object updates every field and is written into the parent.
     */
    @Test
    fun `exchange updates all fields`() {
        val other = ProjectInfo("Other", LATER, LATEST)
        recorder.reset()
        property.set(other)
        recorder.assertAllFired()
        assertEquals(other, holder.info)
        assertEquals("Other", property.name)
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: an equal object keeps the fields quiet, later writes reach the new object only.
     */
    @Test
    fun `exchange with equal values keeps the fields quiet`() {
        val former = holder.info!!
        val equal = former.copy()
        recorder.reset()
        property.set(equal)
        recorder.assertNoneFired()
        property.name = "New"
        assertEquals("New", equal.name)
        assertEquals("Demo", former.name)
    }
}
