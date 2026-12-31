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
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * Tests of [ProjectFolderModel], watched the way a view and the parent model watch it.
 */
class ProjectFolderModelTest {

    private val pojo = folder()
    private val model = ProjectFolderModel(pojo)
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        model.addListener { _ -> parentEvents++ }
        recorder.watch("folder", model) { pojo }
        recorder.watch("id", model.idProperty)
        recorder.watch("name", model.nameProperty)
        recorder.watch("folders", model.foldersProperty)
        recorder.watch("media", model.mediaProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("folder", model) { pojo } }

    /**
     * Use case: the fields show the wrapped folder and its entries have models.
     */
    @Test
    fun `fields are read from the wrapped folder`() {
        assertSame(pojo, model.pojo)
        assertEquals(pojo.id, model.id)
        assertEquals(pojo.name, model.name)
        assertSame(pojo.folders[0], model.folderModels.single().pojo)
        assertSame(pojo.media[0], model.mediaModels.single().pojo)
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
     * Use case: list entries written through property, accessor and binding land in the lists of the object
     * itself and reach the root.
     */
    @Test
    fun `lists are written into the lists of the object`() {
        val folders = pojo.folders
        val media = pojo.media
        val view = model.foldersProperty.get()
        val root = watchRoot()

        model.foldersProperty.add(folder(210))
        model.mediaProperty.add(media(220))
        assertEquals(2, root.countOf("folder"))
        assertSame(folders, pojo.folders)
        assertEquals(2, folders.size)
        assertEquals(2, media.size)
        assertSame(folders[1], model.folderModels[1].pojo)
        assertSame(media[1], model.mediaModels[1].pojo)

        model.folders = listOf(folder(230))
        model.media = listOf(media(240))
        assertSame(view, model.foldersProperty.get())
        assertSame(media, pojo.media)
        assertEquals(uuid(230), folders.single().id)
        assertEquals(uuid(240), media.single().id)

        val source = SimpleObjectProperty<ObservableList<ProjectMedia>>(FXCollections.observableArrayList(media(250)))
        root.reset()
        model.mediaProperty.bind(source)
        assertEquals(uuid(250), media.single().id)
        root.assertAllFired()
        source.get().add(media(251))
        assertEquals(2, media.size)
        assertEquals(2, model.mediaModels.size)
        model.mediaProperty.unbind()
    }

    /**
     * Use case: assigning a list to itself keeps its entries and their models.
     */
    @Test
    fun `assigning a list to itself keeps the entries`() {
        val entry = model.folderModels.single()
        model.folders = model.folders
        model.foldersProperty.setAll(model.foldersProperty)
        model.foldersProperty.set(model.foldersProperty.get())
        model.media = model.media.subList(0, 1)
        assertEquals(1, pojo.folders.size)
        assertEquals(1, pojo.media.size)
        assertSame(entry, model.folderModels.single())
    }

    /**
     * Use case: another list set on the property is written into the object.
     */
    @Test
    fun `a list set on the property is written into the object`() {
        val own = pojo.folders
        val foreign = FXCollections.observableArrayList(folder(260))
        model.foldersProperty.set(foreign)
        assertSame(own, pojo.folders)
        assertEquals(uuid(260), own.single().id)
        foreign.add(folder(261))
        assertEquals(2, own.size)

        model.foldersProperty.set(null)
        assertTrue(model.folders.isEmpty())
        assertTrue(own.isEmpty())
    }

    /**
     * Use case: an entry is added and removed, its model is created and dropped, the models of the others stay.
     */
    @Test
    fun `entry models follow the entries`() {
        val first = model.folderModels.single()
        val firstMedia = model.mediaModels.single()

        model.foldersProperty.add(folder(340))
        val second = model.folderModels[1]
        assertEquals(2, model.folderModels.size)
        assertSame(first, model.folderModels[0])
        assertSame(pojo.folders[1], second.pojo)

        model.foldersProperty.removeAt(0)
        assertSame(second, model.folderModels.single())
        assertSame(firstMedia, model.mediaModels.single())

        val before = parentEvents
        first.name = "Dropped"
        assertEquals(before, parentEvents)
    }

    /**
     * Use case: an entry replaced by another object gets a new model, the former one is dropped.
     */
    @Test
    fun `a replaced entry gets a new model`() {
        val former = model.folderModels.single()
        model.foldersProperty[0] = folder(350)
        val next = model.folderModels.single()
        assertNotSame(former, next)
        assertSame(pojo.folders.single(), next.pojo)
        assertEquals(uuid(350), next.id)
    }

    /**
     * Use case: a change inside an entry model reaches the folder.
     */
    @Test
    fun `a change in an entry reaches the folder`() {
        parentEvents = 0
        model.folderModels.single().name = "Renamed"
        model.mediaModels.single().name = "Renamed"
        assertEquals(2, parentEvents)
        assertEquals("Renamed", pojo.folders.single().name)
        assertEquals("Renamed", pojo.media.single().name)
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        val entry = model.folderModels.single()
        pojo.apply {
            id = uuid(300)
            name = "Past"
            folders.add(folder(310))
            media.clear()
        }
        recorder.reset()
        model.refresh()
        recorder.assertAllFired()
        assertEquals(uuid(300), model.id)
        assertEquals("Past", model.name)
        assertEquals(2, model.folderModels.size)
        assertSame(entry, model.folderModels[0])
        assertTrue(model.mediaModels.isEmpty())
        assertEquals(1, parentEvents)
    }
}
