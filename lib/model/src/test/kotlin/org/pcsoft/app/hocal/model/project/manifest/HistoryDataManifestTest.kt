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

package org.pcsoft.app.hocal.model.project.manifest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.time.Instant
import java.util.UUID

/**
 * Checks how [ManifestReader] and [ManifestWriter] handle the name of a history entry and the data of filter
 * and crop entries.
 */
class HistoryDataManifestTest {

    private val time = Instant.parse("2026-01-01T10:00:00Z")

    private fun project(data: HistoryEntryData, name: String = "") = Project(
        info = ProjectInfo(created = time, modified = time),
        media = mutableListOf(
            ProjectMedia(
                id = UUID.fromString("3f2a1b7c-5d8e-4a9b-9c0d-1e2f3a4b5c6d"),
                name = "Anna",
                history = mutableListOf(
                    HistoryEntry(UUID.fromString("91bd2c3a-4e5f-4061-8a1b-2c3d4e5f6001"), "png", time, data, name),
                ),
            ),
        ),
    )

    /** A manifest with one entry; [entry] are further lines of the entry, [data] the lines of its data. */
    private fun manifest(data: List<String>, entry: List<String> = emptyList()): String = buildString {
        appendLine("info:")
        appendLine("  created: \"2026-01-01T10:00:00Z\"")
        appendLine("  modified: \"2026-01-01T10:00:00Z\"")
        appendLine("folders: []")
        appendLine("media:")
        appendLine("  - id: 3f2a1b7c-5d8e-4a9b-9c0d-1e2f3a4b5c6d")
        appendLine("    name: Anna")
        appendLine("    history:")
        appendLine("      - id: 91bd2c3a-4e5f-4061-8a1b-2c3d4e5f6001")
        appendLine("        extension: png")
        appendLine("        created: \"2026-01-01T10:00:00Z\"")
        entry.forEach { appendLine("        $it") }
        appendLine("        data:")
        data.forEach { appendLine("          $it") }
    }

    private fun readEntry(yaml: String) = ManifestReader.readString(yaml).media.single().history.single()

    private fun assertRejected(vararg data: String) {
        assertThrows(ManifestException::class.java) { ManifestReader.readString(manifest(data.toList())) }
    }

    private fun assertRoundTrip(project: Project): String {
        val yaml = ManifestWriter.writeString(project)
        assertEquals(project, ManifestReader.readString(yaml))
        return yaml
    }

    /**
     * Use case: the name of an entry is written between the creation time and the data and read back.
     */
    @Test
    fun `name round trips in its place`() {
        val yaml = assertRoundTrip(project(OriginalEntryData, "Negative"))
        val name = yaml.indexOf("name: \"Negative\"")
        assertTrue(name > yaml.indexOf("extension:") && name < yaml.indexOf("data:")) { yaml }
    }

    /**
     * Use case: an empty name is not written, so a manifest without names stays as it was.
     */
    @Test
    fun `empty name is not written`() {
        val yaml = assertRoundTrip(project(OriginalEntryData))
        assertEquals(1, yaml.lines().count { it.trim().removePrefix("- ").startsWith("name:") }) { yaml }
    }

    /**
     * Use case: a missing and a `null` name both read as the empty name.
     */
    @Test
    fun `missing or null name reads as empty`() {
        val data = listOf("type: original")
        assertEquals("", readEntry(manifest(data)).name)
        assertEquals("", readEntry(manifest(data, listOf("name: null"))).name)
    }

    /**
     * Use case: filter data with settings is written with type, id and typed settings and read back equal.
     */
    @Test
    fun `filter data with settings round trips`() {
        val settings = BlackWhiteFilterSettings(0.25, true, "#FFCC00", "#102030")
        val yaml = assertRoundTrip(project(FilterEntryData(settings)))
        listOf("filterId: ", "settings:", "threshold: 0.25", "inverted: true").forEach {
            assertTrue(yaml.contains(it)) { yaml }
        }
    }

    /**
     * Use case: a filter without settings writes no settings; missing, `null` and empty settings read as its empty
     * object.
     */
    @Test
    fun `filter data without settings omits and tolerates them`() {
        val negative = FilterEntryData(NegativeFilterSettings)
        val yaml = assertRoundTrip(project(negative))
        assertFalse(yaml.contains("settings")) { yaml }
        val data = listOf("type: filter", "filterId: negative")
        assertEquals(negative, readEntry(manifest(data)).data)
        assertEquals(negative, readEntry(manifest(data + "settings: null")).data)
        assertEquals(negative, readEntry(manifest(data + "settings: {}")).data)
    }

    /**
     * Use case: a setting that is missing in the manifest has its default.
     */
    @Test
    fun `missing filter settings have their defaults`() {
        val data = listOf("type: filter", "filterId: blackWhite")
        assertEquals(FilterEntryData(BlackWhiteFilterSettings()), readEntry(manifest(data)).data)
        assertEquals(
            FilterEntryData(BlackWhiteFilterSettings(threshold = 1.0)),
            readEntry(manifest(data + "settings:" + "  threshold: 1")).data,
        )
    }

    /**
     * Use case: the weights of the grayscale filter are written and read back equal; a missing one has its default.
     */
    @Test
    fun `grayscale settings round trip`() {
        val yaml = assertRoundTrip(project(FilterEntryData(GrayscaleFilterSettings(0.9, 0.3, 0.1))))
        listOf("filterId: ", "red: 0.9", "green: 0.3", "blue: 0.1").forEach {
            assertTrue(yaml.contains(it)) { yaml }
        }

        val data = listOf("type: filter", "filterId: grayscale")
        assertEquals(FilterEntryData(GrayscaleFilterSettings()), readEntry(manifest(data)).data)
        assertEquals(
            FilterEntryData(GrayscaleFilterSettings(red = 1.0)),
            readEntry(manifest(data + "settings:" + "  red: 1")).data,
        )
    }

    /**
     * Use case: filter data without a known id, with a setting of another filter or with a value of the wrong type or
     * range is a structural fault.
     */
    @Test
    fun `faulty filter data is rejected`() {
        assertRejected("type: filter")
        assertRejected("type: filter", "filterId: null")
        assertRejected("type: filter", "filterId: \"\"")
        assertRejected("type: filter", "filterId: 5")
        assertRejected("type: filter", "filterId: brightness")
        assertRejected("type: filter", "filterId: negative", "unknown: 1")
        assertRejected("type: filter", "filterId: negative", "settings:", "  threshold: 0.5")
        listOf(
            "threshold: \"0.5\"", "threshold: 2", "threshold: -0.1", "inverted: \"true\"", "inverted: 1",
            "light: 5", "light: red", "dark: \"#12\"", "amount: 1",
        ).forEach { assertRejected("type: filter", "filterId: blackWhite", "settings:", "  $it") }
        listOf("red: \"0.5\"", "green: 2", "blue: -0.1", "threshold: 0.5").forEach {
            assertRejected("type: filter", "filterId: grayscale", "settings:", "  $it")
        }
        assertRejected("type: filter", "filterId: blackWhite", "settings:", "  red: 0.5")
        assertRejected("type: filter", "filterId: negative", "settings:", "  blue: 0.5")
    }

    /**
     * Use case: crop data is written with all four numbers and read back equal.
     */
    @Test
    fun `crop data round trips`() {
        val yaml = assertRoundTrip(project(CropEntryData(0, 12, 640, 480), "Crop"))
        listOf("x", "width", "height").forEach { assertTrue(yaml.contains("$it: ")) { yaml } }
    }

    /**
     * Use case: a missing or `null` number is a structural fault instead of silently becoming 0, and so are a
     * value below its minimum, a number written as text and a fraction.
     */
    @Test
    fun `faulty crop data is rejected`() {
        val valid = listOf("x: 0", "y: 0", "width: 640", "height: 480")
        valid.indices.forEach { index ->
            val key = valid[index].substringBefore(':')
            assertRejected("type: crop", *valid.filterIndexed { i, _ -> i != index }.toTypedArray())
            assertRejected("type: crop", *valid.mapIndexed { i, line -> if (i == index) "$key: null" else line }.toTypedArray())
        }
        assertRejected("type: crop", "x: -1", "y: 0", "width: 640", "height: 480")
        assertRejected("type: crop", "x: 0", "y: 0", "width: 0", "height: 480")
        assertRejected("type: crop", "x: 0", "y: 0", "width: \"640\"", "height: 480")
        assertRejected("type: crop", "x: 0", "y: 0", "width: 640.5", "height: 480")
    }

    /** Use case: trim data is written with its two times and read back equal. */
    @Test
    fun `trim data round trips`() {
        val yaml = assertRoundTrip(project(TrimEntryData(0, 5_000_000_000), "Trim"))

        assertTrue(yaml.contains("startMillis: 0"), yaml)
        assertTrue(yaml.contains("endMillis: 5000000000"), yaml)
    }

    /** Use case: trim data with a missing, empty, negative, backwards or fractional time is rejected. */
    @Test
    fun `faulty trim data is rejected`() {
        assertRejected("type: trim", "startMillis: 0")
        assertRejected("type: trim", "endMillis: 10")
        assertRejected("type: trim", "startMillis: null", "endMillis: 10")
        assertRejected("type: trim", "startMillis: -1", "endMillis: 10")
        assertRejected("type: trim", "startMillis: 10", "endMillis: 10")
        assertRejected("type: trim", "startMillis: \"0\"", "endMillis: 10")
        assertRejected("type: trim", "startMillis: 0", "endMillis: 10.5")
    }
}
