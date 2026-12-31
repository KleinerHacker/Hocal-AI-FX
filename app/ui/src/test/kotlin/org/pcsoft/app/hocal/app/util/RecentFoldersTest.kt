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

package org.pcsoft.app.hocal.app.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [recentFolders], the folders offered by the page "Save".
 */
class RecentFoldersTest {

    /** Folder of the test, in which the existing folders lie. */
    @TempDir
    lateinit var directory: Path

    private fun folder(name: String): Path = Files.createDirectories(directory.resolve(name))

    /**
     * Use case: the user saved and opened projects in several folders. The folders of the saved files come first, then
     * those of the opened ones, and a folder that holds several of these files is listed once.
     */
    @Test
    fun savedFoldersComeFirstWithoutDuplicates() {
        val holiday = folder("holiday")
        val work = folder("work")
        val archive = folder("archive")

        val folders = recentFolders(
            saved = listOf(work.resolve("plan.hai"), holiday.resolve("beach.hai"), work.resolve("notes.hai")),
            opened = listOf(archive.resolve("old.hai"), holiday.resolve("beach.hai")),
        )

        assertEquals(listOf(work, holiday, archive), folders)
    }

    /**
     * Use case: a folder of an earlier file was removed meanwhile; it is not offered any more.
     */
    @Test
    fun missingFolderIsLeftOut() {
        val holiday = folder("holiday")

        val folders = recentFolders(
            saved = listOf(directory.resolve("removed").resolve("lost.hai")),
            opened = listOf(holiday.resolve("beach.hai")),
        )

        assertEquals(listOf(holiday), folders)
    }

    /**
     * Use case: nothing was opened or saved yet, or a path has no folder; no folder is offered.
     */
    @Test
    fun noFolderWithoutFiles() {
        assertEquals(emptyList<Path>(), recentFolders(emptyList(), emptyList()))
        assertEquals(emptyList<Path>(), recentFolders(listOf(Path.of("alone.hai")), emptyList()) { true })
    }
}
