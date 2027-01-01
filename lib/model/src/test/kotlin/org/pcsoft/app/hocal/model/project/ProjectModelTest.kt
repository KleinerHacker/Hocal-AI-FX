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

package org.pcsoft.app.hocal.model.project

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.resources.AppClock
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
     * Use case: two [ProjectInfo] instances built from the same values are equal, and changing one field makes
     * them unequal.
     */
    @Test
    fun `ProjectInfo default values and equality`() {
        val now = Instant.parse("2026-01-01T10:00:00Z")
        val a = ProjectInfo(created = now, modified = now)
        val b = ProjectInfo(created = now, modified = now)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())

        val c = b.copy(modified = now.plusSeconds(1))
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
     * Use case: a [HistoryEntry] has an empty name unless one is given, and the name takes part in equality.
     */
    @Test
    fun `HistoryEntry name is empty by default and part of equality`() {
        val entry = HistoryEntry(extension = "png", created = Instant.parse("2026-01-01T10:16:00Z"))
        assertEquals("", entry.name)
        assertNotEquals(entry, entry.copy(name = "Negative"))
    }

    /**
     * Use case: [FilterEntryData] is a value object - equal by its settings, whose class names the filter.
     */
    @Test
    fun `FilterEntryData is a value object of its settings`() {
        val data = FilterEntryData(BlackWhiteFilterSettings(threshold = 0.25))

        assertEquals("blackWhite", data.filterId)
        assertEquals("negative", FilterEntryData(NegativeFilterSettings).filterId)
        assertEquals(FilterEntryData(BlackWhiteFilterSettings(threshold = 0.25)), data)
        assertEquals(FilterEntryData(BlackWhiteFilterSettings(threshold = 0.25)).hashCode(), data.hashCode())
        assertNotEquals(FilterEntryData(BlackWhiteFilterSettings()), data)
        assertNotEquals(FilterEntryData(NegativeFilterSettings), data)
    }

    /**
     * Use case: settings of the black and white filter with a value that is not allowed cannot be built.
     */
    @Test
    fun `BlackWhiteFilterSettings rejects a wrong threshold and colour`() {
        listOf(-0.1, 1.1, Double.NaN).forEach {
            assertThrows(IllegalArgumentException::class.java) { BlackWhiteFilterSettings(threshold = it) }
        }
        listOf("", "red", "#12", "#GG0000").forEach {
            assertThrows(IllegalArgumentException::class.java) { BlackWhiteFilterSettings(light = it) }
            assertThrows(IllegalArgumentException::class.java) { BlackWhiteFilterSettings(dark = it) }
        }
    }

    /**
     * Use case: [CropEntryData] is a value object that accepts the smallest area of one pixel at the origin
     * and rejects a negative origin as well as an area without width or height.
     */
    @Test
    fun `CropEntryData validates its area`() {
        assertEquals(CropEntryData(0, 0, 1, 1), CropEntryData(0, 0, 1, 1))
        assertNotEquals(CropEntryData(0, 0, 1, 1), CropEntryData(0, 0, 2, 1))
        listOf(
            listOf(-1, 0, 1, 1),
            listOf(0, -1, 1, 1),
            listOf(0, 0, 0, 1),
            listOf(0, 0, 1, 0),
        ).forEach { (x, y, width, height) ->
            assertThrows(IllegalArgumentException::class.java) { CropEntryData(x, y, width, height) }
        }
    }

    /**
     * Use case: with a fixed clock, every timestamp a new model object gets by default is that one instant.
     */
    @Test
    fun `new model objects take their timestamps from the clock`() {
        val instant = Instant.parse("2026-01-01T10:00:00Z")
        AppClock.clock = Clock.fixed(instant, ZoneOffset.UTC)

        val info = ProjectInfo()

        assertEquals(instant, info.created)
        assertEquals(instant, info.modified)
        assertEquals(instant, HistoryEntry().created)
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

        val info = ProjectInfo()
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
