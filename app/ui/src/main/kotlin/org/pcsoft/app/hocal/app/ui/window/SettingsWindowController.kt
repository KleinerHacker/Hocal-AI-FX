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

package org.pcsoft.app.hocal.app.ui.window

import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.VideoPreviewMode

/**
 * Controller of the window of the settings: it reads the settings the window works on from [AppSettings] and hands the
 * changed ones back. The view model owns it.
 *
 * Has to be used on the FX thread.
 */
internal class SettingsWindowController {

    /** The largest number of recent files. */
    val maxOpenRecent: Int get() = AppSettings.maxOpenRecentProperty.get()

    /** The size of a tile, `1.0` being the normal size. */
    val tileScale: Double get() = AppSettings.tileScaleProperty.get()

    /** The zoom of the tile under the mouse, `1.0` being its normal size. */
    val hoverZoom: Double get() = AppSettings.hoverZoomProperty.get()

    /** How often, in seconds, the age of the versions in a history is brought up to date. */
    val historyRefreshSeconds: Int get() = AppSettings.historyRefreshSecondsProperty.get()

    /** When the previews of videos in the gallery move. */
    val galleryVideoPreview: VideoPreviewMode get() = AppSettings.galleryVideoPreviewProperty.get()

    /** When the previews of videos in a history move. */
    val historyVideoPreview: VideoPreviewMode get() = AppSettings.historyVideoPreviewProperty.get()

    /** By how much one step changes the zoom of the picture in the image editor, `1.0` being its normal size. */
    val imageEditorZoomStep: Double get() = AppSettings.imageEditorZoomStepProperty.get()

    /** `true` while there is no recent file at all. */
    val noRecentFiles: BooleanBinding =
        Bindings.isEmpty(AppSettings.openRecent).and(Bindings.isEmpty(AppSettings.recentlySaved))

    /** Takes over the settings with one write, see [AppSettings.apply]. */
    fun apply(
        maxOpenRecent: Int,
        tileScale: Double,
        hoverZoom: Double,
        historyRefreshSeconds: Int,
        imageEditorZoomStep: Double,
        clearRecent: Boolean,
        galleryVideoPreview: VideoPreviewMode,
        historyVideoPreview: VideoPreviewMode,
    ) {
        AppSettings.apply(
            maxOpenRecent = maxOpenRecent,
            tileScale = tileScale,
            hoverZoom = hoverZoom,
            historyRefreshSeconds = historyRefreshSeconds,
            imageEditorZoomStep = imageEditorZoomStep,
            clearRecent = clearRecent,
            galleryVideoPreview = galleryVideoPreview,
            historyVideoPreview = historyVideoPreview,
        )
    }
}
