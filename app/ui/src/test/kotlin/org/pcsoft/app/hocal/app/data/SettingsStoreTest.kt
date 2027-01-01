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
 * Tests of [SettingsStore] on files in a temporary folder: reading, writing, the fallback to the defaults, the limits,
 * the log and the conformance of the written file to `settings.schema.json`.
 */
class SettingsStoreTest {

    @TempDir
    lateinit var folder: Path

    private val logger = RecordingLogger()

    private val settings = Settings(
        GeneralSettings(listOf("/projects/holiday.hai", "/projects/work.hai"), listOf("/projects/holiday.hai"), 5),
        AppearanceSettings(0.75, 1.5),
        ImageEditorSettings(0.25),
    )

    private val file: Path get() = folder.resolve("settings.yaml")

    private fun store(target: Path = file) = SettingsStore(target, logger)

    private fun schemaErrors(yaml: String = Files.readString(file)) = SchemaSupport.errors("settings.schema.json", yaml)

    private fun load(content: String): Settings {
        Files.writeString(file, content)
        return store().load()
    }

    /** The defaults: no recent files, at most 10 of them, tiles at their size and a zoom of a quarter, ten percent per step in the image editor. */
    @Test
    fun defaults() {
        val defaults = Settings()
        assertTrue(defaults.general.openRecent.isEmpty())
        assertTrue(defaults.general.recentlySaved.isEmpty())
        assertEquals(10, defaults.general.maxOpenRecent)
        assertEquals(1.0, defaults.appearance.tileScale)
        assertEquals(1.25, defaults.appearance.hoverZoom)
        assertEquals(30, defaults.appearance.historyRefreshSeconds)
        assertEquals(VideoPreviewMode.HOVER, defaults.appearance.galleryVideoPreview)
        assertEquals(VideoPreviewMode.HOVER, defaults.appearance.historyVideoPreview)
        assertEquals(0.1, defaults.imageEditor.zoomStep)
    }

    /** A missing file, also in a folder that does not exist yet, gives the defaults and is created with them. */
    @Test
    fun missingFileGivesDefaultsAndIsCreated() {
        val target = folder.resolve("sub").resolve("settings.yaml")
        assertEquals(Settings(), store(target).load())
        assertTrue(logger.messages(Level.INFO).any { it.contains("missing") })
        assertTrue(logger.messages(Level.WARN).isEmpty())
        assertEquals(emptyList<String>(), schemaErrors(Files.readString(target)))
    }

    /** Saving and loading again gives the same settings, ordered by category, and the file passes the schema. */
    @Test
    fun saveAndLoadRoundTrip() {
        store().save(settings)
        val text = Files.readString(file)
        assertTrue(text.indexOf("general:") in 0 until text.indexOf("appearance:"))
        assertTrue(text.indexOf("appearance:") < text.indexOf("imageEditor:"))
        assertEquals(emptyList<String>(), schemaErrors())
        assertEquals(settings, store().load())
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** A file that is no YAML gives the defaults, is overwritten with them and is reported with its cause. */
    @Test
    fun brokenYamlGivesDefaultsAndIsOverwritten() {
        assertEquals(Settings(), load("general: [unclosed"))
        assertEquals(1, logger.messages(Level.WARN).size)
        assertNotNull(logger.entries.first { it.level == Level.WARN }.throwable)
        assertEquals(emptyList<String>(), schemaErrors())
    }

    /** A value of the wrong type gives its default and a warning; every other value is kept. */
    @Test
    fun wrongTypeGivesDefaultAndWarning() {
        val loaded = load("general:\n  maxOpenRecent: many\n  openRecent: nothing\nappearance:\n  hoverZoom: 1.5\n")
        assertEquals(GeneralSettings(), loaded.general)
        assertEquals(AppearanceSettings(hoverZoom = 1.5), loaded.appearance)
        assertEquals(2, logger.messages(Level.WARN).size)
    }

    /** A category that is no mapping is reported once, its values get their defaults and the other category is read. */
    @Test
    fun categoryThatIsNoMappingGivesDefaults() {
        val loaded = load("general: 5\nappearance:\n  hoverZoom: 1.5\n")
        assertEquals(GeneralSettings(), loaded.general)
        assertEquals(AppearanceSettings(hoverZoom = 1.5), loaded.appearance)
        assertEquals(1, logger.messages(Level.WARN).size)
    }

    /** A number written as a text is not taken as a number: it gives the default and a warning. */
    @Test
    fun numberAsTextGivesDefault() {
        val loaded = load("general:\n  maxOpenRecent: \"5\"\nappearance:\n  tileScale: \"1.25\"\n")
        assertEquals(Settings(), loaded)
        assertEquals(2, logger.messages(Level.WARN).size)
    }

    /** A whole number is asked for the maximum: a fraction gives the default. */
    @Test
    fun fractionIsNoMaximum() {
        assertEquals(10, load("general:\n  maxOpenRecent: 2.5\n").general.maxOpenRecent)
        assertEquals(1, logger.messages(Level.WARN).size)
    }

    /** A value outside of its limits is limited to them and reported. */
    @Test
    fun valuesOutsideOfTheLimitsAreLimited() {
        val low = load("general:\n  maxOpenRecent: -4\nappearance:\n  tileScale: 0.1\n  hoverZoom: 0.5\n  historyRefreshSeconds: 5\n")
        assertEquals(0, low.general.maxOpenRecent)
        assertEquals(AppearanceSettings(0.75, 1.0, 10), low.appearance)
        assertEquals(4, logger.messages(Level.WARN).size)

        val high = load("general:\n  maxOpenRecent: 99999999999\nappearance:\n  tileScale: 3\n  hoverZoom: 9\n  historyRefreshSeconds: 600\n")
        assertEquals(Int.MAX_VALUE, high.general.maxOpenRecent)
        assertEquals(AppearanceSettings(1.25, 1.5, 60), high.appearance)
    }

    /** The step of the zoom in the image editor is limited to its range and reported; a text gives the default. */
    @Test
    fun zoomStepOfTheImageEditorIsLimited() {
        assertEquals(0.05, load("imageEditor:\n  zoomStep: 0\n").imageEditor.zoomStep)
        assertEquals(0.5, load("imageEditor:\n  zoomStep: 3\n").imageEditor.zoomStep)
        assertEquals(0.1, load("imageEditor:\n  zoomStep: wide\n").imageEditor.zoomStep)
        assertEquals(3, logger.messages(Level.WARN).size)
    }

    /** A file written before the category "Image Editor" existed is read without a warning and gets its default. */
    @Test
    fun fileWithoutTheImageEditorGetsItsDefault() {
        val loaded = load("general:\n  maxOpenRecent: 5\nappearance:\n  hoverZoom: 1.5\n")
        assertEquals(ImageEditorSettings(), loaded.imageEditor)
        assertEquals(1.5, loaded.appearance.hoverZoom)
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** A list that is longer than the maximum is shortened; an entry that is no text is left out; both are reported. */
    @Test
    fun listsAreShortenedAndCleaned() {
        val loaded = load("general:\n  maxOpenRecent: 2\n  openRecent: [a.hai, 5, '', b.hai, c.hai]\n")
        assertEquals(listOf("a.hai", "b.hai"), loaded.general.openRecent)
        assertEquals(3, logger.messages(Level.WARN).size)
    }

    /** Unknown keys, also a whole unknown category, do not stop the file from being read. */
    @Test
    fun unknownKeysAreIgnored() {
        val loaded = load("other: {a: 1}\nappearance:\n  tileScale: 1.25\n  color: red\n")
        assertEquals(1.25, loaded.appearance.tileScale)
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** The schema rejects values outside of the limits, a duplicate and an unknown key. */
    @Test
    fun schemaRejectsInvalidDocuments() {
        fun errors(
            general: String,
            appearance: String = "tileScale: 1.0, hoverZoom: 1.25",
            refresh: Int = 30,
            zoomStep: Double = 0.1,
            previews: String = "galleryVideoPreview: hover, historyVideoPreview: never",
        ) = schemaErrors(
            "general: {$general}\nappearance: {$appearance, historyRefreshSeconds: $refresh, $previews}\n" +
                "imageEditor: {zoomStep: $zoomStep}\n",
        )

        val general = "openRecent: [], recentlySaved: [], maxOpenRecent: 10"
        assertTrue(errors(general).isEmpty())
        assertFalse(errors("openRecent: [a, a], recentlySaved: [], maxOpenRecent: 10").isEmpty())
        assertFalse(errors("openRecent: [], recentlySaved: [], maxOpenRecent: -1").isEmpty())
        assertFalse(errors(general, "tileScale: 2.0, hoverZoom: 1.25").isEmpty())
        assertFalse(errors(general, "tileScale: 1.0, hoverZoom: 1.25, color: red").isEmpty())
        assertFalse(errors(general, refresh = 5).isEmpty())
        assertFalse(errors(general, refresh = 61).isEmpty())
        assertFalse(errors(general, zoomStep = 0.01).isEmpty())
        assertFalse(errors(general, previews = "galleryVideoPreview: sometimes, historyVideoPreview: hover").isEmpty())
        assertFalse(errors(general, previews = "galleryVideoPreview: hover").isEmpty())
        assertFalse(errors(general, zoomStep = 0.6).isEmpty())
    }

    /** A target that cannot be written is reported as WARN; nothing is thrown to the caller. */
    @Test
    fun writeFailureIsLoggedAndNotThrown() {
        Files.createDirectory(file)
        Files.writeString(file.resolve("keep.txt"), "x")
        store().save(settings)
        assertTrue(logger.messages(Level.WARN).isNotEmpty())
        assertEquals(Settings(), store().load())
    }

    /** Every value of the previews of videos is read and written by its name. */
    @Test
    fun videoPreviewsAreReadAndWritten() {
        VideoPreviewMode.entries.forEach { mode ->
            val other = VideoPreviewMode.entries[(mode.ordinal + 1) % VideoPreviewMode.entries.size]
            val loaded = load("appearance:\n  galleryVideoPreview: ${mode.key}\n  historyVideoPreview: ${other.key}\n")
            assertEquals(mode, loaded.appearance.galleryVideoPreview)
            assertEquals(other, loaded.appearance.historyVideoPreview)

            store().save(loaded)
            assertTrue(Files.readString(file).replace("\"", "").contains("galleryVideoPreview: ${mode.key}\n"))
            assertEquals(loaded.appearance, store().load().appearance)
            assertEquals(emptyList<String>(), schemaErrors(Files.readString(file)))
        }
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** A value of the previews of videos that is missing, wrong or unknown gives "hover"; the last two are reported. */
    @Test
    fun unusableVideoPreviewsGiveTheDefault() {
        assertEquals(AppearanceSettings(), load("appearance: {}\n").appearance)
        assertTrue(logger.messages(Level.WARN).isEmpty())

        val loaded = load("appearance:\n  galleryVideoPreview: sometimes\n  historyVideoPreview: [1]\n")

        assertEquals(AppearanceSettings(), loaded.appearance)
        assertEquals(2, logger.messages(Level.WARN).size)
    }
}
