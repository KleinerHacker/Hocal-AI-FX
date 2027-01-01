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
 * Tests of [ImageEditorWindowStatus]: its defaults, reading it value by value from the entry of the editor window and
 * writing it beside the entry of the main window.
 */
class ImageEditorWindowStatusTest {

    @TempDir
    lateinit var folder: Path

    private val logger = RecordingLogger()

    private val problems: List<String> get() = logger.messages(Level.WARN)

    private val file: Path get() = folder.resolve("status.yaml")

    private val status = ImageEditorWindowStatus(
        bounds = WindowBounds(30.0, 40.0, 1000.0, 700.0),
        maximized = true,
        dividers = ImageEditorWindowDividers(0.2, 0.7, 0.4),
        tabs = ImageEditorWindowTabs(ImageEditorWindowTabs.AI),
        zoom = 1.5,
        groups = ImageEditorWindowGroups(tools = "general", filters = ""),
    )

    private val main = MainWindowStatus(WindowBounds(1.0, 2.0, 1100.0, 750.0), false, MainWindowDividers(0.3))

    private fun store() = StatusStore(file, logger)

    // The entry of the editor window, read from a status file as the application does it.
    private fun read(yaml: String): ImageEditorWindowStatus {
        Files.writeString(file, "imageEditorWindow:\n" + yaml.prependIndent("  "))
        return store().loadImageEditorWindow()
    }

    /**
     * Use case: nothing was remembered yet. The window is 1200 x 800 without a position, not maximized, with narrow
     * sides, the filters chosen, at 100 % and with the groups as they start. No file is created by asking for it.
     */
    @Test
    fun defaultsWithoutFile() {
        val loaded = store().loadImageEditorWindow()

        assertEquals(ImageEditorWindowStatus.DEFAULT, loaded)
        assertNull(loaded.bounds.x)
        assertEquals(1200.0, loaded.bounds.width)
        assertEquals(800.0, loaded.bounds.height)
        assertFalse(loaded.maximized)
        assertEquals(ImageEditorWindowDividers(0.13, null, 0.55), loaded.dividers)
        assertEquals(ImageEditorWindowTabs.FILTERS, loaded.tabs.rightTop)
        assertEquals(1.0, loaded.zoom)
        assertEquals(ImageEditorWindowGroups(null, null), loaded.groups)
        assertFalse(Files.exists(file))
    }

    /** Use case: what was written is read again, and the written file follows the schema. */
    @Test
    fun saveAndLoadRoundTrip() {
        store().save(status)

        assertEquals(status, store().loadImageEditorWindow())
        assertEquals(emptyList<String>(), SchemaSupport.errors("status.schema.json", Files.readString(file)))
        assertEquals(emptyList<String>(), problems)
    }

    /** Use case: a status without a position of the right side is written without one and follows the schema. */
    @Test
    fun savedDefaultsHaveNoRightDivider() {
        store().save(ImageEditorWindowStatus.DEFAULT)

        assertNull(store().loadImageEditorWindow().dividers.imagePanels)
        assertFalse("imagePanels" in Files.readString(file))
        assertEquals(emptyList<String>(), SchemaSupport.errors("status.schema.json", Files.readString(file)))
        assertEquals(emptyList<String>(), problems)
    }

    /** Use case: values of a wrong type, also a whole group of them, give their defaults and a warning each. */
    @Test
    fun wrongTypesGiveDefaultsAndProblems() {
        val loaded = read("maximized: maybe\nzoom: large\ndividers: wide\ntabs:\n  rightTop: 3\n")

        assertEquals(ImageEditorWindowStatus.DEFAULT, loaded)
        assertEquals(4, problems.size)
    }

    /** Use case: values outside of their limits are limited: size, zoom and the three dividers. */
    @Test
    fun valuesOutsideOfTheirLimitsAreLimited() {
        val loaded = read(
            "bounds: {width: 10, height: 10}\nzoom: 7\n" +
                "dividers: {toolsImage: -1, imagePanels: 2, filtersHistory: 3}\n",
        )

        assertEquals(900.0, loaded.bounds.width)
        assertEquals(600.0, loaded.bounds.height)
        assertEquals(2.0, loaded.zoom)
        assertEquals(ImageEditorWindowDividers(0.0, 1.0, 1.0), loaded.dividers)
        assertEquals(6, problems.size)
    }

    /** Use case: half a position cannot be used, and a tab the window does not have is not chosen. */
    @Test
    fun halfAPositionAndAnUnknownTabAreIgnored() {
        val loaded = read("bounds: {x: 5}\ntabs: {rightTop: layers}\n")

        assertNull(loaded.bounds.x)
        assertEquals(ImageEditorWindowTabs.FILTERS, loaded.tabs.rightTop)
        assertEquals(2, problems.size)
    }

    /** Use case: each window writes its own entry and leaves the entry of the other one as it was. */
    @Test
    fun entriesOfOtherWindowsAreKept() {
        store().save(main)
        store().save(status)

        assertEquals(main, store().load())
        store().save(main.copy(maximized = true))
        assertEquals(status, store().loadImageEditorWindow())
    }

    /** Use case: two editor windows are closed one after the other; what the second one wrote is read. */
    @Test
    fun theLastClosedWindowWins() {
        store().save(status)
        store().save(status.copy(zoom = 0.5))

        assertEquals(0.5, store().loadImageEditorWindow().zoom)
    }

    /** Use case: a file that is no YAML gives the defaults; asking for the editor window does not overwrite it. */
    @Test
    fun brokenFileGivesDefaults() {
        Files.writeString(file, "imageEditorWindow: [unclosed")

        assertEquals(ImageEditorWindowStatus.DEFAULT, store().loadImageEditorWindow())
        assertTrue(problems.isNotEmpty())
        assertEquals("imageEditorWindow: [unclosed", Files.readString(file))
    }
}
