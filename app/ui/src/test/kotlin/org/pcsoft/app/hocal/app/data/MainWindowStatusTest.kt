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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.slf4j.event.Level
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [MainWindowStatus]: its defaults and reading it value by value from the entry of the main window.
 */
class MainWindowStatusTest {

    @TempDir
    lateinit var folder: Path

    private val logger = RecordingLogger()

    private val problems: List<String> get() = logger.messages(Level.WARN)

    // The entry of the main window, read from a status file as the application does it.
    private fun read(yaml: String): MainWindowStatus {
        val file = folder.resolve("status.yaml")
        Files.writeString(file, "mainWindow:\n" + yaml.prependIndent("  "))
        return StatusStore(file, logger).load()
    }

    /** The default status is the size the window always had: 1280 x 800, centered, not maximized, divider at 0.25. */
    @Test
    fun defaultsMatchTheFormerFixedValues() {
        val status = MainWindowStatus.DEFAULT
        assertNull(status.bounds.x)
        assertNull(status.bounds.y)
        assertEquals(1280.0, status.bounds.width)
        assertEquals(800.0, status.bounds.height)
        assertFalse(status.maximized)
        assertEquals(0.25, status.dividers.treeGallery)
    }

    /** An empty entry gives the default status and no problem: a missing value is nothing to report. */
    @Test
    fun missingValuesGiveDefaultsWithoutProblems() {
        assertEquals(MainWindowStatus.DEFAULT, read("{}"))
        assertTrue(problems.isEmpty())
    }

    /** Every value is read from its own key. */
    @Test
    fun validValuesAreRead() {
        val status = read(
            """
            bounds: {x: 10.5, y: 20, width: 1000, height: 700.5}
            maximized: true
            dividers: {treeGallery: 0.4}
            """.trimIndent(),
        )
        assertEquals(
            MainWindowStatus(WindowBounds(10.5, 20.0, 1000.0, 700.5), true, MainWindowDividers(0.4)),
            status,
        )
        assertTrue(problems.isEmpty())
    }

    /** A value of the wrong type gets the default of its key and is reported; the other values stay valid. */
    @Test
    fun wrongTypesGiveDefaultsAndProblems() {
        val status = read(
            """
            bounds: {width: wide, height: "700"}
            maximized: maybe
            dividers: {treeGallery: .nan}
            """.trimIndent(),
        )
        assertEquals(MainWindowStatus.DEFAULT, status)
        assertEquals(4, problems.size)
        assertTrue(problems.first().contains("mainWindow.bounds.width"))
    }

    /** A group that is no mapping is reported once and all of its values have their defaults. */
    @Test
    fun groupThatIsNoMappingGivesDefaults() {
        assertEquals(MainWindowStatus.DEFAULT, read("bounds: 5\ndividers: []"))
        assertEquals(2, problems.size)
    }

    /** A key without a value is a missing key: it gets its default and nothing is reported. */
    @Test
    fun keyWithoutValueIsMissing() {
        assertEquals(MainWindowStatus.DEFAULT, read("bounds:\n  width:\nmaximized:\ndividers:"))
        assertTrue(problems.isEmpty())
    }

    /** A divider position outside of 0 to 1 is limited to that range and reported. */
    @Test
    fun dividerPositionIsLimitedToZeroToOne() {
        assertEquals(1.0, read("dividers: {treeGallery: 7}").dividers.treeGallery)
        assertEquals(0.0, read("dividers: {treeGallery: -3}").dividers.treeGallery)
        assertEquals(2, problems.size)
    }

    /** A size below the minimum of the window is raised to it and reported. */
    @Test
    fun tooSmallSizeIsRaisedToTheMinimum() {
        val status = read("bounds: {width: 100, height: 50}")
        assertEquals(MainWindowStatus.MIN_WIDTH, status.bounds.width)
        assertEquals(MainWindowStatus.MIN_HEIGHT, status.bounds.height)
        assertEquals(2, problems.size)
    }

    /** A position needs both coordinates: with only one of them the window stays centered and a problem is reported. */
    @Test
    fun halfAPositionIsIgnored() {
        listOf("bounds: {x: 10}", "bounds: {y: 10}").forEach {
            val bounds = read(it).bounds
            assertNull(bounds.x)
            assertNull(bounds.y)
        }
        assertEquals(2, problems.size)
    }
}
