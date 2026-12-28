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

package org.pcsoft.app.hocal.app.ui.window

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.invariantSeparatorsPathString

/**
 * Tests of [DragExport]. The content of an entry is its extension, so a file tells which version it holds.
 */
class DragExportTest {

    @TempDir
    private lateinit var root: Path

    private val sample = project(
        listOf(medium(1, "One", "jpg", "png"), medium(2, "one", "png"), medium(3, "Empty")),
        listOf(folder(10, "CON", listOf(medium(11, "Deep", "png")), listOf(folder(12, "Same"), folder(13, "Same")))),
    )

    private val export by lazy { DragExport(root) }

    private val content: (HistoryEntryModel) -> InputStream = { ByteArrayInputStream(it.extension.orEmpty().toByteArray()) }

    /** Releases the directory of the test. */
    @AfterEach
    fun close() {
        export.close()
    }

    private fun below(directory: Path): List<String> = Files.walk(directory).use { paths ->
        paths.filter { it != directory }.map { directory.relativize(it).invariantSeparatorsPathString }.sorted().toList()
    }

    /**
     * Use case: media become files named after them, holding their last version; equal names get a number and a medium
     * without a version is left out. The files are empty until they are filled.
     */
    @Test
    fun mediaBecomeFilesOfTheirLastVersion() {
        val drag = export.prepare(sample.mediaModels.toList())

        assertEquals(listOf("One.png", "one (2).png"), drag.files.map { it.fileName.toString() })
        assertEquals(listOf(0L, 0L), drag.files.map { Files.size(it) })
        assertFalse(drag.filled)

        drag.fill(content)

        assertTrue(drag.filled)
        assertEquals(listOf("png", "png"), drag.files.map { Files.readString(it) })
    }

    /**
     * Use case: a folder becomes a directory with its media and sub folders; names the file system does not take are
     * changed and folders of the same name are numbered.
     */
    @Test
    fun aFolderBecomesADirectory() {
        val drag = export.prepare(sample.folderModels[0])

        val directory = drag.files.single()
        assertEquals("_CON", directory.fileName.toString())
        assertEquals(listOf("Deep.png", "Same", "Same (2)"), below(directory))
    }

    /**
     * Use case: a file whose content cannot be had is removed, so no empty file is taken for the medium.
     */
    @Test
    fun aFileWithoutContentIsRemoved() {
        val drag = export.prepare(sample.mediaModels.toList())

        drag.fill { throw NoSuchElementException("gone") }

        assertEquals(emptyList<Path>(), drag.files.filter { Files.exists(it) })
    }

    /**
     * Use case: discarding a drag removes its files; closing removes the whole directory of the run.
     */
    @Test
    fun discardAndCloseRemoveTheFiles() {
        val first = export.prepare(sample.mediaModels.toList())
        val second = export.prepare(sample.mediaModels.toList())

        first.discard()

        assertEquals(emptyList<Path>(), first.files.filter { Files.exists(it) })
        assertTrue(second.files.all { Files.exists(it) })
        export.close()
        assertEquals(emptyList<String>(), below(root))
    }

    /**
     * Use case: directories left over by earlier runs are deleted; the ones in use and those without a lock file stay.
     */
    @Test
    fun leftoversAreDeletedUnlessInUse() {
        val old = Files.createDirectory(root.resolve("hocal-drag-old"))
        Files.createFile(old.resolve(".lock"))
        Files.createFile(old.resolve("picture.png"))
        val unmarked = Files.createDirectory(root.resolve("hocal-drag-unmarked"))
        val used = export.prepare(sample.mediaModels.toList())

        DragExport(root).deleteLeftovers()

        assertFalse(Files.exists(old))
        assertTrue(Files.exists(unmarked))
        assertTrue(used.files.all { Files.exists(it) })
    }
}
