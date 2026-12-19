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

package org.pcsoft.app.hocal.model.project

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.internal.AppClock
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/**
 * Checks the plain data classes of the project model: their default values and their equality, which
 * every later consumer - the YAML codec, the FX property models - relies on.
 */
class ProjectModelTest {

    private val previousClock = AppClock.clock

    @AfterEach
    fun restoreClock() {
        AppClock.clock = previousClock
    }

    /**
     * Use case: a freshly constructed [ProjectInfo] starts with an empty name; two instances built
     * from the same values are equal, and changing one field makes them unequal.
     */
    @Test
    fun `ProjectInfo default values and equality`() {
        assertEquals("", ProjectInfo().name)

        val now = Instant.parse("2026-01-01T10:00:00Z")
        val a = ProjectInfo(name = "Sample", created = now, modified = now)
        val b = ProjectInfo(name = "Sample", created = now, modified = now)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())

        val c = b.copy(name = "Other")
        assertNotEquals(a, c)
    }

    /**
     * Use case: two default [ProjectFolder] instances each get their own random id, so they are not
     * equal to each other, while two folders built from the very same values are; a folder always
     * carries an id and a name, because only a nested folder is a [ProjectFolder] - the project root
     * itself is the [Project].
     */
    @Test
    fun `ProjectFolder default values and equality`() {
        assertNotEquals(ProjectFolder(), ProjectFolder())
        assertTrue(ProjectFolder().folders.isEmpty())
        assertTrue(ProjectFolder().media.isEmpty())

        val id = java.util.UUID.fromString("7c0ee6d2-8d1a-4e3a-9c3f-1a2b3c4d5e6f")
        val a = ProjectFolder(id = id, name = "Portraits")
        val b = ProjectFolder(id = id, name = "Portraits")
        assertEquals(a, b)

        val c = b.copy(name = "Landscapes")
        assertNotEquals(a, c)
    }

    /**
     * Use case: two default [ProjectMedia] instances are not equal to each other because of their
     * random ids, while two instances built from the same values, history included, are.
     */
    @Test
    fun `ProjectMedia default values and equality`() {
        assertNotEquals(ProjectMedia(), ProjectMedia())
        assertTrue(ProjectMedia().history.isEmpty())

        val id = java.util.UUID.fromString("3f2a1b7c-5d8e-4a9b-9c0d-1e2f3a4b5c6d")
        val entry = HistoryEntry(extension = "png")
        val a = ProjectMedia(id = id, name = "Anna", history = mutableListOf(entry))
        val b = ProjectMedia(id = id, name = "Anna", history = mutableListOf(entry))
        assertEquals(a, b)
    }

    /**
     * Use case: a default [HistoryEntry] carries [org.pcsoft.app.hocal.model.project.history.OriginalEntryData]; two entries built from the same
     * values, including equal data, are equal.
     */
    @Test
    fun `HistoryEntry default values and equality`() {
        assertEquals(OriginalEntryData, HistoryEntry().data)

        val now = Instant.parse("2026-01-01T10:16:00Z")
        val id = java.util.UUID.fromString("91bd2c3a-4e5f-4061-8a1b-2c3d4e5f6071")
        val a = HistoryEntry(id = id, extension = "png", created = now, data = OriginalEntryData)
        val b = HistoryEntry(id = id, extension = "png", created = now, data = OriginalEntryData)
        assertEquals(a, b)

        val c = a.copy(extension = "jpg")
        assertNotEquals(a, c)
    }

    /**
     * Use case: a default [Project] carries a default [ProjectInfo] and is the empty project root
     * itself, with no folders and no media files; two projects built from equal parts are equal.
     */
    @Test
    fun `Project default values and equality`() {
        AppClock.clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC)

        val project = Project()
        assertEquals(ProjectInfo(), project.info)
        assertTrue(project.folders.isEmpty())
        assertTrue(project.media.isEmpty())

        val info = ProjectInfo(name = "Sample")
        val a = Project(info = info)
        val b = Project(info = info)
        assertEquals(a, b)

        val c = b.copy(folders = mutableListOf(ProjectFolder(name = "Portraits")))
        assertNotEquals(a, c)
    }

    /**
     * Use case: both the project and a folder are a [ProjectContainer], so a caller that only needs
     * the folders and media below a point - a tree view, a media count, an import target - works
     * against that one type. Reading through the interface hands out the very same list instances
     * the concrete class holds, and writing through it reaches the concrete object.
     */
    @Test
    fun `Project and ProjectFolder are containers of folders and media`() {
        val project = Project()
        val folder = ProjectFolder(name = "Portraits")

        val containers: List<ProjectContainer> = listOf(project, folder)
        assertSame(project.folders, containers[0].folders)
        assertSame(project.media, containers[0].media)
        assertSame(folder.folders, containers[1].folders)
        assertSame(folder.media, containers[1].media)

        containers.forEach { container ->
            container.folders.add(ProjectFolder(name = "Studio"))
            container.media = mutableListOf(ProjectMedia(name = "Anna"))
        }

        assertEquals("Studio", project.folders.single().name)
        assertEquals("Anna", project.media.single().name)
        assertEquals("Studio", folder.folders.single().name)
        assertEquals("Anna", folder.media.single().name)
    }

    /**
     * Use case: [ProjectContainer] is sealed, so a `when` over a container needs no `else` branch -
     * the project root can never be silently forgotten by a consumer that walks the tree. The test
     * only compiles as long as the two implementations are the only ones there are.
     */
    @Test
    fun `a when over a container is exhaustive without an else branch`() {
        val containers: List<ProjectContainer> = listOf(Project(), ProjectFolder(name = "Portraits"))

        val described = containers.map { container ->
            when (container) {
                is Project -> "project root"
                is ProjectFolder -> container.name
            }
        }

        assertEquals(listOf("project root", "Portraits"), described)
    }
}
