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
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.project.ProjectInfo

/**
 * Tests of [ProjectInfoModel], watched the way a view and the parent model watch it.
 */
class ProjectInfoModelTest {

    private val pojo = ProjectInfo("Demo", CREATED, CREATED)
    private val model = ProjectInfoModel(pojo)
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        model.addListener { _ -> parentEvents++ }
        recorder.watch("info", model) { pojo }
        recorder.watch("name", model.nameProperty)
        recorder.watch("created", model.createdProperty)
        recorder.watch("modified", model.modifiedProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("info", model) { pojo } }

    /**
     * Use case: the fields show the wrapped info object.
     */
    @Test
    fun `fields are read from the wrapped info`() {
        assertSame(pojo, model.pojo)
        assertEquals("Demo", model.name)
        assertEquals(CREATED, model.created)
        assertEquals(CREATED, model.modified)
    }

    /**
     * Use case: every field is read and written through property and binding, reaching the root.
     */
    @Test
    fun `fields are written through property and binding`() {
        val root = watchRoot()
        root.assertField(model.nameProperty, { pojo.name }, "First", "Second")
        root.assertField(model.createdProperty, { pojo.created }, LATER, LATEST)
        root.assertField(model.modifiedProperty, { pojo.modified }, LATER, LATEST)
        assertEquals(9, parentEvents)
        model.name = "Short"
        model.created = CREATED
        model.modified = CREATED
        assertEquals(ProjectInfo("Short", CREATED, CREATED), pojo)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        pojo.apply {
            name = "Past"
            created = LATER
            modified = LATEST
        }
        recorder.reset()
        model.refresh()
        recorder.assertAllFired()
        assertEquals("Past", model.name)
        assertEquals(LATER, model.created)
        assertEquals(LATEST, model.modified)
        assertEquals(1, parentEvents)
    }
}
