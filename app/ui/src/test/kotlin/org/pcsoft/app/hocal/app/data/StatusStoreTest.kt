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

package org.pcsoft.app.hocal.app.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.slf4j.event.Level
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [StatusStore] on files in a temporary folder: reading, writing, the fallback to the defaults, the log and the
 * conformance of the written file to `status.schema.json`.
 */
class StatusStoreTest {

    @TempDir
    lateinit var folder: Path

    private val logger = RecordingLogger()

    private val status = MainWindowStatus(WindowBounds(10.0, 20.0, 1000.0, 700.0), true, MainWindowDividers(0.4))

    private fun store(file: Path) = StatusStore(file, logger)

    private fun schemaErrors(file: Path) = SchemaSupport.errors("status.schema.json", Files.readString(file))

    /**
     * A missing file, also in a folder that does not exist yet, gives the default status; the folder and the file are
     * created and hold the defaults. It is the normal first start, so it is an INFO and no WARN.
     */
    @Test
    fun missingFileGivesDefaultsAndIsCreated() {
        val file = folder.resolve("sub").resolve("status.yaml")
        assertEquals(MainWindowStatus.DEFAULT, store(file).load())
        assertTrue(Files.isRegularFile(file))
        assertTrue(logger.messages(Level.INFO).any { it.contains("missing") })
        assertTrue(logger.messages(Level.WARN).isEmpty())
        assertEquals(emptyList<String>(), schemaErrors(file))
        assertEquals(MainWindowStatus.DEFAULT, store(file).load())
    }

    /** A file that is no YAML gives the default status and is overwritten; the log carries a warning with the cause. */
    @Test
    fun brokenYamlGivesDefaultsAndIsOverwritten() {
        val file = folder.resolve("status.yaml")
        Files.writeString(file, "mainWindow: [unclosed")
        assertEquals(MainWindowStatus.DEFAULT, store(file).load())
        assertEquals(1, logger.messages(Level.WARN).size)
        assertNotNull(logger.entries.first { it.level == Level.WARN }.throwable)
        assertEquals(emptyList<String>(), schemaErrors(file))
    }

    /** A YAML document that is no mapping, and an empty file, give the default status with a warning. */
    @Test
    fun documentWithoutMappingGivesDefaults() {
        val file = folder.resolve("status.yaml")
        listOf("- one\n- two\n", "").forEach { content ->
            logger.entries.clear()
            Files.writeString(file, content)
            assertEquals(MainWindowStatus.DEFAULT, store(file).load())
            assertEquals(1, logger.messages(Level.WARN).size)
        }
    }

    /** A readable file is read: INFO says so, DEBUG carries the values, no WARN. */
    @Test
    fun readableFileIsReadAndLogged() {
        val file = folder.resolve("status.yaml")
        store(file).save(status)
        logger.entries.clear()

        assertEquals(status, store(file).load())
        assertEquals(1, logger.messages(Level.INFO).size)
        assertTrue(logger.messages(Level.DEBUG).single().contains("1000.0"))
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** An unusable value gets its default and a WARN; the other values are kept and the file stays untouched. */
    @Test
    fun unusableValueGivesDefaultAndWarning() {
        val file = folder.resolve("status.yaml")
        val content = "mainWindow:\n  bounds:\n    width: wide\n    height: 700\n"
        Files.writeString(file, content)
        val loaded = store(file).load()
        assertEquals(MainWindowStatus.DEFAULT_WIDTH, loaded.bounds.width)
        assertEquals(700.0, loaded.bounds.height)
        assertEquals(1, logger.messages(Level.WARN).size)
        assertEquals(content, Files.readString(file))
    }

    /** Saving and loading again gives the same status; saving is logged as INFO with the values at DEBUG. */
    @Test
    fun saveAndLoadRoundTrip() {
        val file = folder.resolve("status.yaml")
        store(file).save(status)
        assertEquals(status, store(file).load())
        assertEquals(1, logger.messages(Level.DEBUG).count { it.startsWith("Status written") })
        assertTrue(logger.messages(Level.INFO).any { it.contains("was written") })
    }

    /**
     * The written file has the one entry `mainWindow` with its groups and passes the schema, with a position and
     * without one; without a position the keys `x` and `y` are left out.
     */
    @Test
    fun writtenFileFollowsTheSchema() {
        val file = folder.resolve("status.yaml")
        store(file).save(status)
        val text = Files.readString(file)
        listOf("mainWindow:", "bounds:", "x: 10.0", "maximized: true", "dividers:", "treeGallery: 0.4")
            .forEach { assertTrue(text.contains(it), "Missing $it in $text") }
        assertEquals(emptyList<String>(), schemaErrors(file))

        store(file).save(MainWindowStatus.DEFAULT)
        assertFalse(Files.readString(file).contains("x:"))
        assertEquals(emptyList<String>(), schemaErrors(file))
    }

    /** The schema rejects what the application never writes: a half position, a small size and an unknown window. */
    @Test
    fun schemaRejectsInvalidDocuments() {
        val rest = "  maximized: false\n  dividers: {treeGallery: 0.25}\n"
        fun errors(bounds: String, extra: String = "") =
            SchemaSupport.errors("status.schema.json", "mainWindow:\n  bounds: {$bounds}\n$rest$extra")

        assertTrue(errors("width: 1000, height: 700").isEmpty())
        assertFalse(errors("x: 1, width: 1000, height: 700").isEmpty())
        assertFalse(errors("width: 10, height: 700").isEmpty())
        assertFalse(errors("width: 1000, height: 700", "otherWindow: {}\n").isEmpty())
    }

    /** The file is written as a whole and no temporary file stays behind. */
    @Test
    fun fileIsReplacedAndNoTemporaryFileStays() {
        val file = folder.resolve("status.yaml")
        Files.writeString(file, "other: value\n")
        store(file).save(status)
        assertFalse(Files.readString(file).contains("other"))
        assertEquals(listOf("status.yaml"), Files.list(folder).use { stream -> stream.map { it.fileName.toString() }.toList() })
    }

    /** A target that cannot be written (here: a folder) is reported as WARN; nothing is thrown to the caller. */
    @Test
    fun writeFailureIsLoggedAndNotThrown() {
        val target = folder.resolve("status.yaml")
        Files.createDirectory(target)
        Files.writeString(target.resolve("keep.txt"), "x")
        store(target).save(status)
        assertTrue(logger.messages(Level.WARN).isNotEmpty())
        assertFalse(logger.messages(Level.INFO).any { it.contains("was written") })
        assertEquals(MainWindowStatus.DEFAULT, store(target).load())
    }
}
