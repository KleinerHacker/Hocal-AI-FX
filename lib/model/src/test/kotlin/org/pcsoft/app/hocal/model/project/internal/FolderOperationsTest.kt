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

package org.pcsoft.app.hocal.model.project.internal

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.time.Instant

/**
 * Tests of the folder operations of the project tree.
 */
class FolderOperationsTest {

    private val time = Instant.parse("2026-01-01T10:00:00Z")

    private fun medium(name: String) = ProjectMedia(
        name = name,
        history = mutableListOf(HistoryEntry(extension = "png", created = time), HistoryEntry(extension = "jpg", created = time)),
    )

    private val nested = ProjectFolder(name = "Nested", media = mutableListOf(medium("deep")))
    private val folder = ProjectFolder(name = "Folder", folders = mutableListOf(nested), media = mutableListOf(medium("top")))
    private val project = Project(
        info = ProjectInfo(created = time, modified = time),
        folders = mutableListOf(folder),
        media = mutableListOf(medium("root")),
    )

    /**
     * Use case: a copy of a folder holds the same names, extensions and creation times, but every folder, medium and
     * history entry has a new id, and the map names the content to copy.
     */
    @Test
    fun `deep copy keeps the values and takes new ids`() {
        val copy = folder.deepCopy()

        assertEquals("Folder", copy.folder.name)
        assertEquals("Nested", copy.folder.folders.single().name)
        assertEquals("top", copy.folder.media.single().name)
        assertEquals("deep", copy.folder.folders.single().media.single().name)
        assertEquals(listOf("png", "jpg"), copy.folder.media.single().history.map { it.extension })
        assertEquals(listOf(time, time), copy.folder.media.single().history.map { it.created })
        assertNotEquals(folder.id, copy.folder.id)
        assertNotEquals(nested.id, copy.folder.folders.single().id)
        assertNotEquals(folder.media.single().id, copy.folder.media.single().id)

        val originals = folder.allMedia().flatMap { it.history }.map { it.id }
        val copies = copy.folder.allMedia().flatMap { it.history }.map { it.id }
        assertEquals(originals, copy.contentIds.keys.toList())
        assertEquals(copies, copy.contentIds.values.toList())
        assertEquals(emptySet<Any>(), originals.toSet() intersect copies.toSet())
    }

    /**
     * Use case: changing a copy leaves the original alone.
     */
    @Test
    fun `deep copy shares no list with the original`() {
        val copy = folder.deepCopy()

        copy.folder.folders.clear()
        copy.folder.media.single().history.clear()

        assertEquals(1, folder.folders.size)
        assertEquals(2, folder.media.single().history.size)
    }

    /**
     * Use case: folders and media are collected from every depth.
     */
    @Test
    fun `all folders and media of the tree are listed`() {
        assertEquals(listOf("Folder", "Nested"), project.allFolders().map { it.name })
        assertEquals(listOf("root", "top", "deep"), project.allMedia().map { it.name })
        assertEquals(listOf("Nested"), folder.allFolders().map { it.name })
    }

    /**
     * Use case: the parent of a folder is found at any depth; a folder that is only equal by value is not.
     */
    @Test
    fun `parent is found by identity`() {
        assertSame(project, project.parentOf(folder))
        assertSame(folder, project.parentOf(nested))
        assertNull(project.parentOf(nested.copy()))
        assertNull(nested.parentOf(folder))
    }
}
