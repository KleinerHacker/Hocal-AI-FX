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

import javafx.beans.property.ReadOnlyDoubleProperty
import javafx.beans.property.ReadOnlyDoubleWrapper
import javafx.beans.property.ReadOnlyIntegerProperty
import javafx.beans.property.ReadOnlyIntegerWrapper
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.slf4j.LoggerFactory
import java.nio.file.InvalidPathException
import java.nio.file.Path

/**
 * The one observable state of the settings, shared by the whole application: every consumer binds to its properties,
 * so a change is visible at once. It belongs to the FX thread.
 *
 * [load] chooses the settings file and reads it; from then on every change is written into that file. Before the first
 * [load] the values are the defaults and nothing is written, so nothing reaches a file that nobody chose.
 *
 * The files of the lists are absolute and normalized, newest first, without duplicates and never more than
 * [maxOpenRecentProperty].
 */
object AppSettings {
    private val logger = LoggerFactory.getLogger(AppSettings::class.java)

    private var store: SettingsStore? = null

    private val openRecentFiles = FXCollections.observableArrayList<Path>()
    private val recentlySavedFiles = FXCollections.observableArrayList<Path>()
    private val maxOpenRecentValue =
        ReadOnlyIntegerWrapper(this, "maxOpenRecent", GeneralSettings.DEFAULT_MAX_OPEN_RECENT)
    private val tileScaleValue = ReadOnlyDoubleWrapper(this, "tileScale", AppearanceSettings.DEFAULT_TILE_SCALE)
    private val hoverZoomValue = ReadOnlyDoubleWrapper(this, "hoverZoom", AppearanceSettings.DEFAULT_HOVER_ZOOM)
    private val historyRefreshSecondsValue =
        ReadOnlyIntegerWrapper(this, "historyRefreshSeconds", AppearanceSettings.DEFAULT_HISTORY_REFRESH_SECONDS)
    private val galleryVideoPreviewValue =
        ReadOnlyObjectWrapper(this, "galleryVideoPreview", AppearanceSettings.DEFAULT_VIDEO_PREVIEW)
    private val historyVideoPreviewValue =
        ReadOnlyObjectWrapper(this, "historyVideoPreview", AppearanceSettings.DEFAULT_VIDEO_PREVIEW)
    private val imageEditorZoomStepValue =
        ReadOnlyDoubleWrapper(this, "imageEditorZoomStep", ImageEditorSettings.DEFAULT_ZOOM_STEP)

    /** The opened and the saved project files, newest first; read only. */
    val openRecent: ObservableList<Path> = FXCollections.unmodifiableObservableList(openRecentFiles)

    /** The saved project files, newest first; read only. */
    val recentlySaved: ObservableList<Path> = FXCollections.unmodifiableObservableList(recentlySavedFiles)

    /** Largest number of remembered files per list. */
    val maxOpenRecentProperty: ReadOnlyIntegerProperty = maxOpenRecentValue.readOnlyProperty

    /** Scale factor of a tile of the gallery. */
    val tileScaleProperty: ReadOnlyDoubleProperty = tileScaleValue.readOnlyProperty

    /** Zoom factor of the tile under the mouse. */
    val hoverZoomProperty: ReadOnlyDoubleProperty = hoverZoomValue.readOnlyProperty

    /** How often, in seconds, the age of the versions in a history is brought up to date. */
    val historyRefreshSecondsProperty: ReadOnlyIntegerProperty = historyRefreshSecondsValue.readOnlyProperty

    /** When the previews of videos in the gallery move. */
    val galleryVideoPreviewProperty: ReadOnlyObjectProperty<VideoPreviewMode> = galleryVideoPreviewValue.readOnlyProperty

    /** When the previews of videos in a history move. */
    val historyVideoPreviewProperty: ReadOnlyObjectProperty<VideoPreviewMode> = historyVideoPreviewValue.readOnlyProperty

    /** By how much one step changes the zoom of the picture in the image editor, 0.1 for 10 %. */
    val imageEditorZoomStepProperty: ReadOnlyDoubleProperty = imageEditorZoomStepValue.readOnlyProperty

    /**
     * Reads the settings of [file], which is the file every later change is written into.
     *
     * @param file the settings file
     */
    fun load(file: Path) {
        load(file, SettingsStore(file).load())
    }

    /**
     * Takes over [settings], which were read from [file] before, for instance while the application started; [file] is
     * the file every later change is written into.
     *
     * @param file the settings file
     * @param settings what was read from it
     */
    fun load(file: Path, settings: Settings) {
        store = SettingsStore(file)
        val maximum = settings.general.maxOpenRecent
        maxOpenRecentValue.set(maximum)
        openRecentFiles.setAll(files(settings.general.openRecent, maximum))
        recentlySavedFiles.setAll(files(settings.general.recentlySaved, maximum))
        tileScaleValue.set(settings.appearance.tileScale)
        hoverZoomValue.set(settings.appearance.hoverZoom)
        historyRefreshSecondsValue.set(settings.appearance.historyRefreshSeconds)
        galleryVideoPreviewValue.set(settings.appearance.galleryVideoPreview)
        historyVideoPreviewValue.set(settings.appearance.historyVideoPreview)
        imageEditorZoomStepValue.set(settings.imageEditor.zoomStep)
    }

    /** Remembers that [file] was opened: it goes to the front of [openRecent]. */
    fun recordOpened(file: Path) {
        putFirst(openRecentFiles, file)
        save()
    }

    /** Remembers that [file] was saved: it goes to the front of [recentlySaved] and of [openRecent]. */
    fun recordSaved(file: Path) {
        putFirst(recentlySavedFiles, file)
        putFirst(openRecentFiles, file)
        save()
    }

    /** Takes [file] out of both lists. */
    fun removeRecent(file: Path) {
        val entry = normalized(file)
        openRecentFiles.remove(entry)
        recentlySavedFiles.remove(entry)
        save()
    }

    /**
     * Takes over several values with one write. A value outside of its limits is limited; a smaller maximum shortens
     * both lists at once.
     *
     * @param maxOpenRecent largest number of remembered files per list
     * @param tileScale scale factor of a tile of the gallery
     * @param hoverZoom zoom factor of the tile under the mouse
     * @param historyRefreshSeconds how often, in seconds, the age of the versions in a history is brought up to date
     * @param galleryVideoPreview when the previews of videos in the gallery move
     * @param historyVideoPreview when the previews of videos in a history move
     * @param imageEditorZoomStep by how much one step changes the zoom of the picture in the image editor
     * @param clearRecent whether both lists of recent files are emptied, with the same write
     */
    fun apply(
        maxOpenRecent: Int = maxOpenRecentValue.get(),
        tileScale: Double = tileScaleValue.get(),
        hoverZoom: Double = hoverZoomValue.get(),
        historyRefreshSeconds: Int = historyRefreshSecondsValue.get(),
        imageEditorZoomStep: Double = imageEditorZoomStepValue.get(),
        clearRecent: Boolean = false,
        galleryVideoPreview: VideoPreviewMode = galleryVideoPreviewValue.get(),
        historyVideoPreview: VideoPreviewMode = historyVideoPreviewValue.get(),
    ) {
        val maximum = maxOpenRecent.coerceAtLeast(GeneralSettings.MIN_MAX_OPEN_RECENT)
        maxOpenRecentValue.set(maximum)
        shorten(openRecentFiles, maximum)
        shorten(recentlySavedFiles, maximum)
        tileScaleValue.set(tileScale.coerceIn(AppearanceSettings.MIN_TILE_SCALE, AppearanceSettings.MAX_TILE_SCALE))
        hoverZoomValue.set(hoverZoom.coerceIn(AppearanceSettings.MIN_HOVER_ZOOM, AppearanceSettings.MAX_HOVER_ZOOM))
        historyRefreshSecondsValue.set(
            historyRefreshSeconds.coerceIn(
                AppearanceSettings.MIN_HISTORY_REFRESH_SECONDS,
                AppearanceSettings.MAX_HISTORY_REFRESH_SECONDS,
            ),
        )
        galleryVideoPreviewValue.set(galleryVideoPreview)
        historyVideoPreviewValue.set(historyVideoPreview)
        imageEditorZoomStepValue.set(
            imageEditorZoomStep.coerceIn(ImageEditorSettings.MIN_ZOOM_STEP, ImageEditorSettings.MAX_ZOOM_STEP),
        )
        if (clearRecent) {
            openRecentFiles.clear()
            recentlySavedFiles.clear()
        }
        save()
    }

    private fun normalized(file: Path): Path = file.toAbsolutePath().normalize()

    private fun putFirst(files: ObservableList<Path>, file: Path) {
        val entry = normalized(file)
        files.setAll((listOf(entry) + files.filter { it != entry }).take(maxOpenRecentValue.get()))
    }

    private fun shorten(files: ObservableList<Path>, maximum: Int) {
        if (files.size > maximum) files.remove(maximum, files.size)
    }

    // The entries of the file may be written by hand: a text that is no path is left out, a duplicate is taken once.
    private fun files(entries: List<String>, maximum: Int): List<Path> =
        entries.mapNotNull {
            try {
                normalized(Path.of(it))
            } catch (e: InvalidPathException) {
                logger.warn("Recent file '{}' is no path and is left out", it, e)
                null
            }
        }.distinct().take(maximum)

    private fun save() {
        store?.save(
            Settings(
                GeneralSettings(
                    openRecentFiles.map(Path::toString),
                    recentlySavedFiles.map(Path::toString),
                    maxOpenRecentValue.get(),
                ),
                AppearanceSettings(
                    tileScaleValue.get(),
                    hoverZoomValue.get(),
                    historyRefreshSecondsValue.get(),
                    galleryVideoPreviewValue.get(),
                    historyVideoPreviewValue.get(),
                ),
                ImageEditorSettings(imageEditorZoomStepValue.get()),
            ),
        )
    }
}
