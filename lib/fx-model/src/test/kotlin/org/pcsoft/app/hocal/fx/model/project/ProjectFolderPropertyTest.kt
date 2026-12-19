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
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * Tests of [ProjectFolderProperty], watched the way a view and the parent model watch it.
 */
class ProjectFolderPropertyTest {

    /** Stands for the container carrying the folder. */
    private class Holder(var folder: ProjectFolder?)

    private val holder = Holder(folder())
    private val property = ProjectFolderProperty()
    private val recorder = ChangeRecorder()
    private var parentEvents = 0

    /**
     * Sets up the parent stand-in and the bindings of a view.
     */
    @BeforeEach
    fun setUp() {
        property.addListener { _ -> parentEvents++ }
        property.addListener { _, _, value -> holder.folder = value }
        property.set(holder.folder)
        recorder.watch("folder", property)
        recorder.watch("id", property.idProperty)
        recorder.watch("name", property.nameProperty)
        recorder.watch("folders", property.foldersProperty)
        recorder.watch("media", property.mediaProperty)
        parentEvents = 0
    }

    private fun watchRoot() = ChangeRecorder().also { it.watch("folder", property) }

    /**
     * Use case: without an object the fields are empty, the lists stay and drop what is added.
     */
    @Test
    fun `fields are empty without an object`() {
        val folders = property.foldersProperty.get()
        property.set(null)
        assertNull(property.id)
        assertNull(property.name)
        assertSame(folders, property.folders)
        property.foldersProperty.add(folder(60))
        property.media = listOf(media())
        assertTrue(property.folders.isEmpty())
        assertTrue(property.media.isEmpty())
        assertTrue(property.folderModels.isEmpty())
    }

    /**
     * Use case: id and name are read and written through property and binding, reaching the root.
     */
    @Test
    fun `plain fields are written through property and binding`() {
        val pojo = holder.folder!!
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
     * Use case: list entries written through property, accessor and binding land in the lists of the object
     * itself and reach the root.
     */
    @Test
    fun `lists are written into the lists of the object`() {
        val pojo = holder.folder!!
        val folders = pojo.folders
        val media = pojo.media
        val view = property.foldersProperty.get()
        val root = watchRoot()

        property.foldersProperty.add(folder(210))
        property.mediaProperty.add(media(220))
        assertEquals(2, root.countOf("folder"))
        assertSame(folders, pojo.folders)
        assertEquals(2, folders.size)
        assertEquals(2, media.size)
        assertSame(folders[1], property.folderModels[1].get())
        assertSame(media[1], property.mediaModels[1].get())

        property.folders = listOf(folder(230))
        property.media = listOf(media(240))
        assertSame(view, property.foldersProperty.get())
        assertSame(media, pojo.media)
        assertEquals(uuid(230), folders.single().id)
        assertEquals(uuid(240), media.single().id)

        val source = SimpleObjectProperty<ObservableList<ProjectMedia>>(FXCollections.observableArrayList(media(250)))
        root.reset()
        property.mediaProperty.bind(source)
        assertEquals(uuid(250), media.single().id)
        root.assertAllFired()
        source.get().add(media(251))
        assertEquals(2, media.size)
        assertEquals(2, property.mediaModels.size)
        property.mediaProperty.unbind()
    }

    /**
     * Use case: assigning a list to itself keeps its entries and their models.
     */
    @Test
    fun `assigning a list to itself keeps the entries`() {
        val entry = property.folderModels.single()
        property.folders = property.folders
        property.foldersProperty.setAll(property.foldersProperty)
        property.foldersProperty.set(property.foldersProperty.get())
        property.media = property.media.subList(0, 1)
        assertEquals(1, holder.folder!!.folders.size)
        assertEquals(1, holder.folder!!.media.size)
        assertSame(entry, property.folderModels.single())
    }

    /**
     * Use case: another list set on the property is written into the object, and follows an exchange.
     */
    @Test
    fun `a list set on the property is written into the object`() {
        val own = holder.folder!!.folders
        val foreign = FXCollections.observableArrayList(folder(260))
        property.foldersProperty.set(foreign)
        assertSame(own, holder.folder!!.folders)
        assertEquals(uuid(260), own.single().id)
        foreign.add(folder(261))
        assertEquals(2, own.size)

        val next = folder()
        property.set(next)
        assertSame(foreign, property.foldersProperty.get())
        assertEquals(next.folders, foreign)

        property.foldersProperty.set(null)
        assertTrue(property.folders.isEmpty())
        assertTrue(next.folders.isEmpty())
    }

    /**
     * Use case: writes made on the object itself are shown after refreshing, which reports once.
     */
    @Test
    fun `refresh shows writes made on the object`() {
        holder.folder!!.apply {
            id = uuid(300)
            name = "Past"
            folders.add(folder(310))
            media.clear()
        }
        recorder.reset()
        property.refresh()
        recorder.assertAllFired()
        assertEquals(uuid(300), property.id)
        assertEquals("Past", property.name)
        assertEquals(2, property.folderModels.size)
        assertTrue(property.mediaModels.isEmpty())
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: another object updates every field, keeping the list instances.
     */
    @Test
    fun `exchange updates all fields`() {
        val folders = property.foldersProperty.get()
        val other = ProjectFolder(uuid(320), "Other")
        recorder.reset()
        property.set(other)
        recorder.assertAllFired()
        assertSame(other, holder.folder)
        assertEquals("Other", property.name)
        assertSame(folders, property.foldersProperty.get())
        assertTrue(property.folderModels.isEmpty())
        assertEquals(1, parentEvents)
    }

    /**
     * Use case: an equal object keeps the fields quiet, later writes reach the new object only.
     */
    @Test
    fun `exchange with equal values keeps the fields quiet`() {
        val former = holder.folder!!
        val equal = folder()
        recorder.reset()
        property.set(equal)
        recorder.assertNoneFired()
        assertSame(equal.folders[0], property.folderModels[0].get())
        property.name = "New"
        property.foldersProperty.add(folder(330))
        assertEquals("New", equal.name)
        assertEquals(2, equal.folders.size)
        assertEquals(1, former.folders.size)
    }
}
