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
import javafx.collections.ListChangeListener
import javafx.collections.ObservableList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.Counter
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * Tests of [ProjectProperty].
 */
class ProjectPropertyTest {

    private val pojo = project()
    private val model = ProjectProperty(pojo)

    /**
     * Use case: the model shows the info object and the lists of the wrapped project itself.
     */
    @Test
    fun `fields are read from the project`() {
        assertSame(pojo.info, model.info)
        assertEquals(pojo.folders, model.folders)
        assertEquals(pojo.media, model.media)
        assertSame(pojo.folders[0], model.folderModels[0].get())
        assertSame(pojo.media[0], model.mediaModels[0].get())
    }

    /**
     * Use case: without a project all fields are empty, the lists stay the same instances and drop writes.
     */
    @Test
    fun `empty model has empty fields`() {
        val folders = model.foldersProperty.get()
        model.set(null)
        assertNull(model.info)
        assertSame(folders, model.folders)
        model.foldersProperty.add(folder(40))
        model.media = listOf(media(41))
        assertTrue(model.folders.isEmpty())
        assertTrue(model.media.isEmpty())
        assertTrue(model.folderModels.isEmpty())
        assertTrue(model.mediaModels.isEmpty())
        model.set(pojo)
        assertSame(folders, model.folders)
        assertEquals(1, model.folderModels.size)
    }

    /**
     * Use case: a new info object written through the property or a binding reaches the project.
     */
    @Test
    fun `info is written through the property and a binding`() {
        val root = Counter(model)
        val first = ProjectInfo("First", LATER, LATER)
        model.info = first
        assertSame(first, pojo.info)
        assertEquals("First", model.infoProperty.name)
        assertEquals(1, root.count)

        val source = SimpleObjectProperty<ProjectInfo?>(ProjectInfo("Second", LATER, LATER))
        model.infoProperty.bind(source)
        assertSame(source.get(), pojo.info)
        source.set(ProjectInfo("Third", LATER, LATER))
        assertSame(source.get(), pojo.info)
        assertEquals(3, root.count)

        model.infoProperty.unbind()
        model.info = null
        assertSame(source.get(), pojo.info)
    }

    /**
     * Use case: entries added, replaced and removed through the list property reach the lists of the
     * project, each time reporting on the root.
     */
    @Test
    fun `list changes through the model reach the project`() {
        val own = pojo.folders
        val root = Counter(model)
        val added = ProjectFolder(uuid(50), "Places")
        model.foldersProperty.add(added)
        assertSame(own, pojo.folders)
        assertSame(added, pojo.folders[1])
        assertSame(added, model.folderModels[1].get())
        assertEquals(1, root.count)

        val kept = model.folderModels[0]
        val replacement = ProjectFolder(uuid(51), "Items")
        model.foldersProperty[1] = replacement
        assertSame(replacement, pojo.folders[1])
        assertSame(kept, model.folderModels[0])
        assertSame(replacement, model.folderModels[1].get())
        assertEquals(2, root.count)

        val dropped = model.folderModels[1]
        model.foldersProperty.removeAt(1)
        assertEquals(1, pojo.folders.size)
        assertEquals(1, model.folderModels.size)
        assertEquals(3, root.count)
        dropped.name = "Gone"
        assertEquals(3, root.count)

        val media = media(60)
        model.mediaProperty.add(media)
        assertSame(media, pojo.media[1])
        assertSame(media, model.mediaModels[1].get())
        model.mediaProperty.removeAt(0)
        assertEquals(listOf(media), pojo.media)
        assertEquals(5, root.count)
    }

    /**
     * Use case: whole lists written through accessor and binding land in the lists of the project, and a
     * bound list is written into the next project as well.
     */
    @Test
    fun `whole lists are written into the project`() {
        val own = pojo.folders
        val view = model.foldersProperty.get()
        model.folders = model.folders
        assertEquals(1, own.size)
        model.folders = listOf(folder(52))
        assertSame(view, model.foldersProperty.get())
        assertSame(own, pojo.folders)
        assertEquals(uuid(52), own.single().id)

        val source = SimpleObjectProperty<ObservableList<ProjectMedia>>(FXCollections.observableArrayList(media(61)))
        model.mediaProperty.bind(source)
        assertEquals(source.get(), pojo.media)
        source.set(FXCollections.observableArrayList(media(62)))
        assertEquals(source.get(), pojo.media)
        assertSame(source.get()[0], model.mediaModels.single().get())

        val next = project()
        model.set(next)
        assertEquals(source.get(), next.media)
        model.mediaProperty.unbind()
    }

    /**
     * Use case: writes made on the project itself become visible by refreshing, which reports once and
     * tells the listeners of a changed list what changed.
     */
    @Test
    fun `refresh reads the project again`() {
        val first = model.folderModels[0]
        val root = Counter(model)
        val folders = Counter(model.foldersProperty)
        model.refresh()
        assertEquals(1, root.count)
        assertEquals(0, folders.count)

        var added = 0
        model.foldersProperty.addListener(ListChangeListener { change -> while (change.next()) added += change.addedSize })
        pojo.info.name = "Renamed"
        pojo.folders[0].name = "Changed"
        pojo.folders.add(ProjectFolder(uuid(54), "Places"))
        pojo.media = mutableListOf()
        model.refresh()
        assertEquals("Renamed", model.infoProperty.name)
        assertSame(first, model.folderModels[0])
        assertEquals("Changed", first.name)
        assertEquals(2, added)
        assertEquals(2, model.folderModels.size)
        assertTrue(model.media.isEmpty())
        assertTrue(model.mediaModels.isEmpty())
        assertEquals(2, root.count)

        pojo.info = ProjectInfo("Other", LATER, LATER)
        model.refresh()
        assertSame(pojo.info, model.info)
        assertEquals(3, root.count)
    }

    /**
     * Use case: a foreign list set on the property is overwritten on refresh by what the project holds.
     */
    @Test
    fun `refresh updates a list set on the property`() {
        val foreign = FXCollections.observableArrayList(folder(70))
        model.foldersProperty.set(foreign)
        pojo.folders = mutableListOf()
        model.refresh()
        assertSame(foreign, model.foldersProperty.get())
        assertTrue(foreign.isEmpty())
    }

    /**
     * Use case: exchanging the project updates every field and reports once on the root; later writes go
     * to the new project only.
     */
    @Test
    fun `exchange of the project updates all fields`() {
        val next = Project(ProjectInfo("Next", LATER, LATER), mutableListOf(), mutableListOf(media(80)))
        val root = Counter(model)
        val folders = Counter(model.foldersProperty)
        val media = Counter(model.mediaProperty)
        model.set(next)
        assertEquals(1, root.count)
        assertEquals(1, folders.count)
        assertEquals(1, media.count)
        assertSame(next.info, model.info)
        assertTrue(model.folders.isEmpty())
        assertSame(next.media[0], model.mediaModels.single().get())

        model.foldersProperty.add(folder(81))
        assertEquals(1, next.folders.size)
        assertEquals(1, pojo.folders.size)
    }

    /**
     * Use case: exchanging against an equal project keeps the field properties quiet, but writes reach the
     * new project.
     */
    @Test
    fun `exchange with an equal project keeps the fields quiet`() {
        val next = project()
        val folders = Counter(model.foldersProperty)
        val media = Counter(model.mediaProperty)
        var infoChanges = 0
        model.infoProperty.addListener { _, _, _ -> infoChanges++ }

        model.set(next)

        assertEquals(0, folders.count)
        assertEquals(0, media.count)
        assertEquals(0, infoChanges)
        assertSame(next.info, model.info)
        assertSame(next.folders[0], model.folderModels[0].get())
        model.foldersProperty.add(folder(82))
        assertEquals(2, next.folders.size)
        assertEquals(1, pojo.folders.size)
        assertEquals(1, folders.count)
    }

    /**
     * Use case: a bound root model follows its source, also to an equal project.
     */
    @Test
    fun `a bound root follows its source`() {
        val source = SimpleObjectProperty<Project?>(pojo)
        val bound = ProjectProperty(project())
        bound.bind(source)
        assertSame(pojo.info, bound.info)
        val next = project()
        source.set(next)
        assertSame(next.info, bound.info)
    }

    /**
     * Use case: an entry model getting another object replaces that entry in the list of the project.
     */
    @Test
    fun `setting an entry model replaces the entry`() {
        val entry = model.folderModels[0]
        val root = Counter(model)
        val other = folder(90)
        entry.set(other)
        assertSame(other, pojo.folders[0])
        assertSame(entry, model.folderModels[0])
        assertEquals(1, root.count)

        entry.set(null)
        assertSame(other, pojo.folders[0])
        model.refresh()
        assertSame(other, entry.get())
    }

    /**
     * Use case: an entry model getting an object which is listed already leaves that object's own model
     * in place.
     */
    @Test
    fun `setting an entry model to a listed object keeps its model`() {
        val second = folder(91)
        model.foldersProperty.add(second)
        val secondModel = model.folderModels[1]
        model.folderModels[0].set(second)
        assertSame(second, pojo.folders[0])
        assertSame(secondModel, model.folderModels[0])
        assertSame(secondModel, model.folderModels[1])
    }

    /**
     * Use case: the entry models are offered for binding only, not for writing.
     */
    @Test
    fun `entry models are read only`() {
        assertThrows(UnsupportedOperationException::class.java) { model.folderModels.clear() }
    }
}
