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
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.slf4j.event.Level
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [VideoEditorWindowStatus]: its defaults, reading it value by value from the entry of the video window and
 * writing it beside the entries of the other windows.
 */
class VideoEditorWindowStatusTest {

    @TempDir
    lateinit var folder: Path

    private val logger = RecordingLogger()

    private val problems: List<String> get() = logger.messages(Level.WARN)

    private val file: Path get() = folder.resolve("status.yaml")

    private val status = VideoEditorWindowStatus(
        bounds = WindowBounds(30.0, 40.0, 1000.0, 700.0),
        maximized = true,
        dividers = VideoEditorWindowDividers(0.2, 0.7, 0.4),
        tabs = VideoEditorWindowTabs(VideoEditorWindowTabs.AI),
        groups = VideoEditorWindowGroups(tools = "general", filters = ""),
        volume = 0.25,
        loop = true,
        playRange = true,
    )

    private val main = MainWindowStatus(WindowBounds(1.0, 2.0, 1100.0, 750.0), false, MainWindowDividers(0.3))

    private fun store() = StatusStore(file, logger)

    // The entry of the video window, read from a status file as the application does it.
    private fun read(yaml: String): VideoEditorWindowStatus {
        Files.writeString(file, "videoEditorWindow:\n" + yaml.prependIndent("  "))
        return store().loadVideoEditorWindow()
    }

    /**
     * Use case: nothing was remembered yet. The window is 1200 x 800 without a position, not maximized, with narrow
     * sides, the filters chosen, with the groups as they start, at full volume and without loop. No file is created by asking.
     */
    @Test
    fun defaultsWithoutFile() {
        val loaded = store().loadVideoEditorWindow()

        assertEquals(VideoEditorWindowStatus.DEFAULT, loaded)
        assertNull(loaded.bounds.x)
        assertEquals(1200.0, loaded.bounds.width)
        assertEquals(800.0, loaded.bounds.height)
        assertFalse(loaded.maximized)
        assertEquals(VideoEditorWindowDividers(0.13, null, 0.55), loaded.dividers)
        assertEquals(VideoEditorWindowTabs.FILTERS, loaded.tabs.rightTop)
        assertNull(loaded.groups.tools)
        assertNull(loaded.groups.filters)
        assertEquals(1.0, loaded.volume)
        assertFalse(loaded.loop)
        assertFalse(loaded.playRange)
        assertFalse(Files.exists(file))
    }

    /** Use case: what was written is read again, and the written file follows the schema. */
    @Test
    fun saveAndLoadRoundTrip() {
        store().save(status)

        assertEquals(status, store().loadVideoEditorWindow())
        assertEquals(emptyList<String>(), SchemaSupport.errors("status.schema.json", Files.readString(file)))
        assertEquals(emptyList<String>(), problems)
    }

    /** Use case: a status without a position of the right side is written without one and follows the schema. */
    @Test
    fun savedDefaultsHaveNoRightDivider() {
        store().save(VideoEditorWindowStatus.DEFAULT)

        assertNull(store().loadVideoEditorWindow().dividers.videoPanels)
        assertFalse("videoPanels" in Files.readString(file))
        assertEquals(emptyList<String>(), SchemaSupport.errors("status.schema.json", Files.readString(file)))
    }

    /** Use case: values of a wrong type give their defaults and a warning each. */
    @Test
    fun wrongTypesGiveDefaultsAndProblems() {
        val loaded = read("maximized: maybe\nvolume: loud\nloop: often\nplayRange: sometimes\ndividers: wide\ntabs:\n  rightTop: 3\n")

        assertEquals(VideoEditorWindowStatus.DEFAULT, loaded)
        assertEquals(6, problems.size)
    }

    /** Use case: values outside of their limits are limited: size, volume and the three dividers. */
    @Test
    fun valuesOutsideOfTheirLimitsAreLimited() {
        val loaded = read(
            "bounds: {width: 10, height: 10}\nvolume: 7\n" +
                "dividers: {toolsVideo: -1, videoPanels: 2, filtersHistory: 3}\n",
        )

        assertEquals(900.0, loaded.bounds.width)
        assertEquals(600.0, loaded.bounds.height)
        assertEquals(1.0, loaded.volume)
        assertEquals(VideoEditorWindowDividers(0.0, 1.0, 1.0), loaded.dividers)
        assertEquals(6, problems.size)
    }

    /** Use case: a tab the window does not have is not chosen. */
    @Test
    fun anUnknownTabIsIgnored() {
        val loaded = read("tabs: {rightTop: layers}\n")

        assertEquals(VideoEditorWindowTabs.FILTERS, loaded.tabs.rightTop)
        assertEquals(1, problems.size)
    }

    /** Use case: saving another window keeps the entry of the video window, and the other way round. */
    @Test
    fun entriesOfOtherWindowsAreKept() {
        store().save(main)
        store().save(status)
        store().save(ImageEditorWindowStatus.DEFAULT)
        store().save(main.copy(maximized = true))

        assertEquals(status, store().loadVideoEditorWindow())
        assertEquals(ImageEditorWindowStatus.DEFAULT, store().loadImageEditorWindow())
        store().save(status.copy(volume = 0.5))
        assertEquals(main.copy(maximized = true), store().load())
    }
}
