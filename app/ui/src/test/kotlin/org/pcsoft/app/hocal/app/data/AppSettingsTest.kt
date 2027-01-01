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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [AppSettings] with a settings file in a temporary folder: the rules of the recent files, the values taken
 * over and what is written into the file.
 */
class AppSettingsTest {

    @TempDir
    lateinit var folder: Path

    private val file: Path get() = folder.resolve("settings.yaml")

    private fun project(name: String): Path = folder.resolve("$name.hai").toAbsolutePath().normalize()

    private fun stored(): Settings = SettingsStore(file).load()

    private fun open(): List<Path> = AppSettings.openRecent.toList()

    private fun saved(): List<Path> = AppSettings.recentlySaved.toList()

    /** The settings are one object for the whole run, so every test loads a file of its own first. */
    @BeforeEach
    fun load() {
        AppSettings.load(file)
    }

    /** The values of the file are the ones of the properties; the paths of the lists are absolute and unique. */
    @Test
    fun loadTakesTheValuesOfTheFile() {
        val written = project("one").toString()
        SettingsStore(file).save(
            Settings(GeneralSettings(listOf(written, "$folder/sub/../one.hai"), listOf(written), 3), AppearanceSettings(0.75, 1.5), ImageEditorSettings(0.25)),
        )
        AppSettings.load(file)

        assertEquals(listOf(project("one")), open())
        assertEquals(listOf(project("one")), saved())
        assertEquals(3, AppSettings.maxOpenRecentProperty.get())
        assertEquals(0.75, AppSettings.tileScaleProperty.get())
        assertEquals(1.5, AppSettings.hoverZoomProperty.get())
        assertEquals(0.25, AppSettings.imageEditorZoomStepProperty.get())
    }

    /** An opened file goes to the front of the opened files only, and the file holds it. */
    @Test
    fun openedFileGoesToTheFrontOfOpenRecent() {
        AppSettings.recordOpened(project("one"))
        AppSettings.recordOpened(project("two"))

        assertEquals(listOf(project("two"), project("one")), open())
        assertEquals(emptyList<Path>(), saved())
        assertEquals(listOf(project("two"), project("one")).map { it.toString() }, stored().general.openRecent)
    }

    /** A saved file goes to the front of both lists, so it can be opened again as well. */
    @Test
    fun savedFileGoesIntoBothLists() {
        AppSettings.recordOpened(project("one"))
        AppSettings.recordSaved(project("two"))

        assertEquals(listOf(project("two"), project("one")), open())
        assertEquals(listOf(project("two")), saved())
        assertEquals(listOf(project("two").toString()), stored().general.recentlySaved)
    }

    /** A file that is listed already moves to the front, also when it is named by another way to the same path. */
    @Test
    fun listedFileMovesToTheFrontAndIsNotListedTwice() {
        AppSettings.recordOpened(project("one"))
        AppSettings.recordOpened(project("two"))
        AppSettings.recordOpened(folder.resolve("sub").resolve("..").resolve("one.hai"))

        assertEquals(listOf(project("one"), project("two")), open())
    }

    /** The lists keep the newest files up to the maximum. */
    @Test
    fun listsAreShortenedToTheMaximum() {
        AppSettings.apply(maxOpenRecent = 2)
        listOf("one", "two", "three").forEach { AppSettings.recordSaved(project(it)) }

        assertEquals(listOf(project("three"), project("two")), open())
        assertEquals(listOf(project("three"), project("two")), saved())
    }

    /** A lower maximum shortens both lists at once; 0 empties them and no further file is remembered. */
    @Test
    fun lowerMaximumShortensAtOnce() {
        listOf("one", "two", "three").forEach { AppSettings.recordSaved(project(it)) }

        AppSettings.apply(maxOpenRecent = 1)
        assertEquals(listOf(project("three")), open())
        assertEquals(listOf(project("three")), saved())
        assertEquals(1, stored().general.openRecent.size)

        AppSettings.apply(maxOpenRecent = 0)
        AppSettings.recordSaved(project("four"))
        assertEquals(emptyList<Path>(), open())
        assertEquals(emptyList<Path>(), saved())
        assertEquals(emptyList<String>(), stored().general.recentlySaved)
    }

    /** Clearing empties both lists with the same write; the other values stay. */
    @Test
    fun applyClearsBothListsOfRecentFiles() {
        AppSettings.recordSaved(project("one"))

        AppSettings.apply(clearRecent = true)

        assertEquals(emptyList<Path>(), open())
        assertEquals(emptyList<Path>(), saved())
        assertEquals(GeneralSettings(), stored().general)
    }

    /** A removed file leaves both lists. */
    @Test
    fun removedFileLeavesBothLists() {
        AppSettings.recordSaved(project("one"))
        AppSettings.recordSaved(project("two"))

        AppSettings.removeRecent(project("one"))

        assertEquals(listOf(project("two")), open())
        assertEquals(listOf(project("two")), saved())
        assertEquals(listOf(project("two").toString()), stored().general.openRecent)
    }

    /** Several values are taken over at once, kept within their limits and written. */
    @Test
    fun applyLimitsAndWritesTheValues() {
        AppSettings.apply(maxOpenRecent = -1, tileScale = 9.0, hoverZoom = 0.0, historyRefreshSeconds = 5, imageEditorZoomStep = 0.0)

        assertEquals(0, AppSettings.maxOpenRecentProperty.get())
        assertEquals(1.25, AppSettings.tileScaleProperty.get())
        assertEquals(1.0, AppSettings.hoverZoomProperty.get())
        assertEquals(10, AppSettings.historyRefreshSecondsProperty.get())
        assertEquals(AppearanceSettings(1.25, 1.0, 10), stored().appearance)
        assertEquals(0, stored().general.maxOpenRecent)
        assertEquals(0.05, AppSettings.imageEditorZoomStepProperty.get())
        assertEquals(ImageEditorSettings(0.05), stored().imageEditor)

        AppSettings.apply(imageEditorZoomStep = 2.0)
        assertEquals(0.5, AppSettings.imageEditorZoomStepProperty.get())
        assertEquals(ImageEditorSettings(0.5), stored().imageEditor)
    }

    /** The step of the zoom stays as it is when other values are taken over, and it is written with them. */
    @Test
    fun applyKeepsTheZoomStepOfTheImageEditor() {
        AppSettings.apply(imageEditorZoomStep = 0.2)

        AppSettings.apply(tileScale = 1.25)

        assertEquals(0.2, AppSettings.imageEditorZoomStepProperty.get())
        assertEquals(ImageEditorSettings(0.2), stored().imageEditor)
    }

    /** Settings read before are taken over without reading the file, and later changes are written into it. */
    @Test
    fun loadTakesOverSettingsReadBefore() {
        val other = folder.resolve("other.yaml")

        AppSettings.load(other, Settings(appearance = AppearanceSettings(tileScale = 0.75)))

        assertEquals(0.75, AppSettings.tileScaleProperty.get())
        assertTrue(Files.notExists(other))

        AppSettings.apply(hoverZoom = 1.5)

        assertEquals(AppearanceSettings(0.75, 1.5), SettingsStore(other).load().appearance)
    }

    /** The lists cannot be changed from outside. */
    @Test
    fun listsAreReadOnly() {
        assertThrows(UnsupportedOperationException::class.java) { AppSettings.openRecent.add(project("one")) }
        assertThrows(UnsupportedOperationException::class.java) { AppSettings.recentlySaved.add(project("one")) }
    }

    /** A hand written entry that is no path is left out and the others are kept. */
    @Test
    fun entryThatIsNoPathIsLeftOut() {
        // Single quotes keep the backslashes of a Windows path; only the double quoted entry has an escape.
        Files.writeString(file, "general:\n  openRecent: [\"bad\\0name\", '${project("one")}']\n")
        AppSettings.load(file)

        assertEquals(listOf(project("one")), open())
    }

    /** Use case: the modes of the previews of videos are taken over, written, and read again with the next start. */
    @Test
    fun videoPreviewsAreAppliedAndRead() {
        AppSettings.load(file)

        AppSettings.apply(galleryVideoPreview = VideoPreviewMode.ALWAYS, historyVideoPreview = VideoPreviewMode.NEVER)

        assertEquals(VideoPreviewMode.ALWAYS, AppSettings.galleryVideoPreviewProperty.get())
        assertEquals(VideoPreviewMode.NEVER, AppSettings.historyVideoPreviewProperty.get())
        assertEquals(VideoPreviewMode.ALWAYS, stored().appearance.galleryVideoPreview)
        assertEquals(VideoPreviewMode.NEVER, stored().appearance.historyVideoPreview)

        AppSettings.load(file, Settings())
        assertEquals(VideoPreviewMode.HOVER, AppSettings.galleryVideoPreviewProperty.get())
        assertEquals(VideoPreviewMode.HOVER, AppSettings.historyVideoPreviewProperty.get())
    }
}
