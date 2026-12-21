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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Properties

/**
 * Tests of [MainWindowStatus]: the default values, reading from properties and writing back.
 */
class MainWindowStatusTest {

    private fun properties(vararg entries: Pair<String, String>) = Properties().apply {
        entries.forEach { (key, value) -> setProperty(key, value) }
    }

    /** The default status is the size the window always had: 1280 x 800, centered, not maximized, divider at 0.25. */
    @Test
    fun defaultsMatchTheFormerFixedValues() {
        val status = MainWindowStatus.DEFAULT
        assertNull(status.x)
        assertNull(status.y)
        assertEquals(1280.0, status.width)
        assertEquals(800.0, status.height)
        assertFalse(status.maximized)
        assertEquals(0.25, status.treeGalleryDividerPosition)
    }

    /** Empty properties give the default status and no problem: a missing key is the normal first start. */
    @Test
    fun missingKeysGiveDefaultsWithoutProblems() {
        val result = MainWindowStatus.readFrom(Properties())
        assertEquals(MainWindowStatus.DEFAULT, result.status)
        assertTrue(result.problems.isEmpty())
    }

    /** Every key is read from its own entry. */
    @Test
    fun validValuesAreRead() {
        val result = MainWindowStatus.readFrom(
            properties(
                MainWindowStatus.KEY_X to "10.5",
                MainWindowStatus.KEY_Y to "20",
                MainWindowStatus.KEY_WIDTH to "1000",
                MainWindowStatus.KEY_HEIGHT to "700.5",
                MainWindowStatus.KEY_MAXIMIZED to "true",
                MainWindowStatus.KEY_TREE_GALLERY_DIVIDER_POSITION to "0.4",
            ),
        )
        assertEquals(MainWindowStatus(10.5, 20.0, 1000.0, 700.5, true, 0.4), result.status)
        assertTrue(result.problems.isEmpty())
    }

    /** A value that is no number gets the default of its key and is reported; the other keys stay valid. */
    @Test
    fun invalidNumbersGiveDefaultsAndProblems() {
        val result = MainWindowStatus.readFrom(
            properties(
                MainWindowStatus.KEY_WIDTH to "wide",
                MainWindowStatus.KEY_HEIGHT to "NaN",
                MainWindowStatus.KEY_TREE_GALLERY_DIVIDER_POSITION to "",
                MainWindowStatus.KEY_MAXIMIZED to "maybe",
            ),
        )
        assertEquals(MainWindowStatus.DEFAULT, result.status)
        assertEquals(4, result.problems.size)
    }

    /** A divider position outside of 0 to 1 is limited to that range. */
    @Test
    fun dividerPositionIsLimitedToZeroToOne() {
        fun read(value: String) = MainWindowStatus.readFrom(
            properties(MainWindowStatus.KEY_TREE_GALLERY_DIVIDER_POSITION to value),
        ).status.treeGalleryDividerPosition
        assertEquals(1.0, read("7"))
        assertEquals(0.0, read("-3"))
    }

    /** A size below the minimum of the window is raised to it. */
    @Test
    fun tooSmallSizeIsRaisedToTheMinimum() {
        val status = MainWindowStatus.readFrom(
            properties(MainWindowStatus.KEY_WIDTH to "100", MainWindowStatus.KEY_HEIGHT to "50"),
        ).status
        assertEquals(MainWindowStatus.MIN_WIDTH, status.width)
        assertEquals(MainWindowStatus.MIN_HEIGHT, status.height)
    }

    /** A position needs both coordinates: with only one of them the window stays centered and a problem is reported. */
    @Test
    fun halfAPositionIsIgnored() {
        val result = MainWindowStatus.readFrom(properties(MainWindowStatus.KEY_X to "10"))
        assertNull(result.status.x)
        assertNull(result.status.y)
        assertEquals(1, result.problems.size)
    }

    /** Writing and reading again gives the same status; the position keys disappear when there is no position. */
    @Test
    fun writeAndReadRoundTrip() {
        val status = MainWindowStatus(-5.0, 30.0, 1111.0, 777.0, true, 0.6)
        val properties = Properties()
        MainWindowStatus.writeTo(properties, status)
        assertEquals(status, MainWindowStatus.readFrom(properties).status)

        MainWindowStatus.writeTo(properties, MainWindowStatus.DEFAULT)
        assertNull(properties.getProperty(MainWindowStatus.KEY_X))
        assertNull(properties.getProperty(MainWindowStatus.KEY_Y))
    }

    /** Writing leaves the entries of other data alone. */
    @Test
    fun foreignEntriesStayWhenWriting() {
        val properties = properties("other.key" to "value")
        MainWindowStatus.writeTo(properties, MainWindowStatus.DEFAULT)
        assertEquals("value", properties.getProperty("other.key"))
    }

    /** Every key of the main window starts with `window.main.`, so other windows can get their own prefix. */
    @Test
    fun allKeysCarryTheMainWindowPrefix() {
        val keys = listOf(
            MainWindowStatus.KEY_X,
            MainWindowStatus.KEY_Y,
            MainWindowStatus.KEY_WIDTH,
            MainWindowStatus.KEY_HEIGHT,
            MainWindowStatus.KEY_MAXIMIZED,
            MainWindowStatus.KEY_TREE_GALLERY_DIVIDER_POSITION,
        )
        assertTrue(keys.all { it.startsWith("window.main.") })
        assertEquals(keys.size, keys.toSet().size)
    }
}
