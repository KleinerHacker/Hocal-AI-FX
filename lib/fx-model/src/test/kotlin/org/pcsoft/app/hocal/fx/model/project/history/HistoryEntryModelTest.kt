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

package org.pcsoft.app.hocal.fx.model.project.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.fx.model.ThumbnailState
import org.pcsoft.app.hocal.fx.model.project.CREATED
import org.pcsoft.app.hocal.fx.model.project.LATER
import org.pcsoft.app.hocal.fx.model.project.LATEST
import org.pcsoft.app.hocal.fx.model.project.entry
import org.pcsoft.app.hocal.fx.model.project.uuid
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData

/**
 * Tests of [HistoryEntryModel], watched the way a view and the parent model watch it.
 */
class HistoryEntryModelTest {

    private val pojo = entry()
    private val model = HistoryEntryModel(pojo)
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        model.addListener { _ -> parentEvents++ }
        recorder.watch("entry", model) { pojo }
        recorder.watch("id", model.idProperty)
        recorder.watch("extension", model.extensionProperty)
        recorder.watch("created", model.createdProperty)
        recorder.watch("data", model.dataProperty)
        recorder.watch("name", model.nameProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("entry", model) { pojo } }

    /**
     * Use case: the thumbnail of the version is created in the background. Its state changes, but that is no change of the
     * project, so neither the model nor its parent is told.
     */
    @Test
    fun `the thumbnail state reports nothing on the model`() {
        assertEquals(ThumbnailState.MISSING, model.thumbnailState)

        model.thumbnailState = ThumbnailState.PENDING

        assertEquals(ThumbnailState.PENDING, model.thumbnailStateProperty.get())
        assertEquals(0, parentEvents)
    }

    /**
     * Use case: the fields show the wrapped entry.
     */
    @Test
    fun `fields are read from the wrapped entry`() {
        assertSame(pojo, model.pojo)
        assertEquals(pojo.id, model.id)
        assertEquals(pojo.extension, model.extension)
        assertEquals(pojo.created, model.created)
        assertEquals(pojo.data, model.data)
        assertEquals(pojo.name, model.name)
    }

    /**
     * Use case: every field is read and written through property and binding, reaching the root.
     */
    @Test
    fun `fields are written through property and binding`() {
        val root = watchRoot()
        root.assertField(model.idProperty, { pojo.id }, uuid(200), uuid(201))
        root.assertField(model.extensionProperty, { pojo.extension }, "jpg", "webp")
        root.assertField(model.createdProperty, { pojo.created }, LATER, LATEST)
        root.assertField(model.dataProperty, { pojo.data }, FilterEntryData(NegativeFilterSettings), CropEntryData(0, 0, 640, 480))
        root.assertField(model.nameProperty, { pojo.name }, "Negative", "Crop")
        assertEquals(15, parentEvents)
        model.id = uuid(202)
        model.extension = "gif"
        model.created = CREATED
        model.data = OriginalEntryData
        model.name = "Brightness"
        assertEquals(HistoryEntry(uuid(202), "gif", CREATED, OriginalEntryData, "Brightness"), pojo)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        pojo.apply {
            id = uuid(300)
            extension = "gif"
            created = LATER
            data = CropEntryData(1, 2, 3, 4)
            name = "Past"
        }
        recorder.reset()
        model.refresh()
        recorder.assertAllFired()
        assertEquals(uuid(300), model.id)
        assertEquals("gif", model.extension)
        assertEquals(LATER, model.created)
        assertEquals(CropEntryData(1, 2, 3, 4), model.data)
        assertEquals("Past", model.name)
        assertEquals(1, parentEvents)
    }
}
