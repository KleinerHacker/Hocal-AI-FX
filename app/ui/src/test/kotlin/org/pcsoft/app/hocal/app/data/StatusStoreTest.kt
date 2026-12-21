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

package org.pcsoft.app.hocal.app.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.slf4j.event.Level
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/**
 * Tests of [StatusStore] on files in a temporary folder: reading, writing, the fallback to the defaults and the log.
 */
class StatusStoreTest {

    @TempDir
    lateinit var folder: Path

    private val logger = RecordingLogger()

    private val status = MainWindowStatus(10.0, 20.0, 1000.0, 700.0, true, 0.4)

    private fun store(file: Path) = StatusStore(file, logger)

    private fun read(file: Path): Properties =
        Properties().apply { Files.newBufferedReader(file, StandardCharsets.UTF_8).use { load(it) } }

    /**
     * A missing file, also in a folder that does not exist yet, gives the default status; the folder and the file are
     * created and hold the defaults. It is the normal first start, so it is an INFO and no WARN.
     */
    @Test
    fun missingFileGivesDefaultsAndIsCreated() {
        val file = folder.resolve("sub").resolve("status.properties")
        assertEquals(MainWindowStatus.DEFAULT, store(file).load())
        assertTrue(Files.isRegularFile(file))
        assertEquals(MainWindowStatus.DEFAULT, MainWindowStatus.readFrom(read(file)).status)
        assertTrue(logger.messages(Level.INFO).any { it.contains("missing") })
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /**
     * A file that cannot be read as properties (a malformed escape) gives the default status and is overwritten with
     * the defaults; the log carries a warning with the cause.
     */
    @Test
    fun unreadableFileGivesDefaultsAndIsOverwritten() {
        val file = folder.resolve("status.properties")
        Files.writeString(file, "window.main.bounds.x=\\uZZZZ")
        assertEquals(MainWindowStatus.DEFAULT, store(file).load())
        assertEquals(MainWindowStatus.DEFAULT, MainWindowStatus.readFrom(read(file)).status)
        assertEquals(1, logger.messages(Level.WARN).size)
        assertNotNull(logger.entries.first { it.level == Level.WARN }.throwable)
    }

    /** A readable file is read: INFO says so, DEBUG carries the values, no WARN. */
    @Test
    fun readableFileIsReadAndLogged() {
        val file = folder.resolve("status.properties")
        store(file).save(status)
        logger.entries.clear()

        assertEquals(status, store(file).load())
        assertEquals(1, logger.messages(Level.INFO).size)
        assertTrue(logger.messages(Level.DEBUG).single().contains("1000.0"))
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** A key with an unusable value gets its default and a WARN; the other keys are kept and the file stays untouched. */
    @Test
    fun unusableValueGivesDefaultAndWarning() {
        val file = folder.resolve("status.properties")
        Files.writeString(file, "${MainWindowStatus.KEY_WIDTH}=wide\n${MainWindowStatus.KEY_HEIGHT}=700\n")
        val loaded = store(file).load()
        assertEquals(MainWindowStatus.DEFAULT_WIDTH, loaded.width)
        assertEquals(700.0, loaded.height)
        assertEquals(1, logger.messages(Level.WARN).size)
        assertEquals("wide", read(file).getProperty(MainWindowStatus.KEY_WIDTH))
    }

    /** Saving and loading again gives the same status; saving is logged as INFO with the values at DEBUG. */
    @Test
    fun saveAndLoadRoundTrip() {
        val file = folder.resolve("status.properties")
        store(file).save(status)
        assertEquals(status, store(file).load())
        assertEquals(1, logger.messages(Level.DEBUG).count { it.startsWith("Status written") })
        assertTrue(logger.messages(Level.INFO).any { it.contains("was written") })
    }

    /** Entries of other data in a readable file stay when the status is saved. */
    @Test
    fun foreignEntriesStayWhenSaving() {
        val file = folder.resolve("status.properties")
        Files.writeString(file, "other.setting=value\nwindow.other.bounds.x=5\n")
        store(file).save(status)
        val properties = read(file)
        assertEquals("value", properties.getProperty("other.setting"))
        assertEquals("5", properties.getProperty("window.other.bounds.x"))
        assertEquals(status, MainWindowStatus.readFrom(properties).status)
    }

    /** Saving over a file that cannot be read overwrites it with the status. */
    @Test
    fun saveOverwritesAnUnreadableFile() {
        val file = folder.resolve("status.properties")
        Files.writeString(file, "window.main.bounds.x=\\uZZZZ")
        store(file).save(status)
        assertEquals(status, MainWindowStatus.readFrom(read(file)).status)
        assertTrue(logger.messages(Level.WARN).isNotEmpty())
    }

    /** The file is written in UTF-8 with sorted keys and leaves no temporary file behind. */
    @Test
    fun fileIsSortedAndNoTemporaryFileStays() {
        val file = folder.resolve("status.properties")
        store(file).save(status)
        val keys = Files.readAllLines(file).filterNot { it.startsWith("#") }.map { it.substringBefore('=') }
        assertEquals(keys.sorted(), keys)
        assertEquals(listOf("status.properties"), Files.list(folder).use { stream -> stream.map { it.fileName.toString() }.toList() })
    }

    /** A target that cannot be written (here: a folder) is reported as WARN; nothing is thrown to the caller. */
    @Test
    fun writeFailureIsLoggedAndNotThrown() {
        val target = folder.resolve("status.properties")
        Files.createDirectory(target)
        Files.writeString(target.resolve("keep.txt"), "x")
        store(target).save(status)
        assertTrue(logger.messages(Level.WARN).isNotEmpty())
        assertFalse(logger.messages(Level.INFO).any { it.contains("was written") })
        assertEquals(MainWindowStatus.DEFAULT, store(target).load())
    }
}
