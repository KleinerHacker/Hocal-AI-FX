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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import java.text.MessageFormat
import java.util.ResourceBundle
import kotlin.math.roundToInt

/**
 * Holds the copy of the settings the window of the settings works on; its [SettingsWindowController] reads it when the
 * view model is created, and the settings change only with [apply].
 */
class SettingsWindowViewModel : ViewModel {

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private val controller = SettingsWindowController()

    /** The text of the field of the largest number of recent files. */
    val maxOpenRecent: StringProperty =
        SimpleStringProperty(this, "maxOpenRecent", controller.maxOpenRecent.toString())

    /** The size of a tile in percent. */
    val tileScalePercent: DoubleProperty =
        SimpleDoubleProperty(this, "tileScalePercent", controller.tileScale * PERCENT)

    /** The zoom of the tile under the mouse in percent. */
    val hoverZoomPercent: DoubleProperty =
        SimpleDoubleProperty(this, "hoverZoomPercent", controller.hoverZoom * PERCENT)

    /** How often, in seconds, the age of the versions in a history is brought up to date. */
    val historyRefreshSeconds: DoubleProperty = SimpleDoubleProperty(
        this,
        "historyRefreshSeconds",
        controller.historyRefreshSeconds.toDouble(),
    )

    /** When the previews of videos in the gallery move. */
    val galleryVideoPreview: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "galleryVideoPreview", controller.galleryVideoPreview)

    /** When the previews of videos in a history move. */
    val historyVideoPreview: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "historyVideoPreview", controller.historyVideoPreview)

    /** By how much one step changes the zoom of the picture in the image editor, in percent. */
    val zoomStepPercent: DoubleProperty =
        SimpleDoubleProperty(this, "zoomStepPercent", controller.imageEditorZoomStep * PERCENT)

    private val clearRecentWrapper = ReadOnlyBooleanWrapper(this, "clearRecent", false)

    /** Whether the recent files are cleared with OK. */
    val clearRecent: ReadOnlyBooleanProperty = clearRecentWrapper.readOnlyProperty

    /** `true` while there is nothing to clear: clearing is remembered already, or both lists are empty. */
    val clearRecentDisabled: BooleanBinding = clearRecentWrapper.or(controller.noRecentFiles)

    /** `true` while the field of the largest number of recent files holds no number, so OK is not allowed. */
    val okDisabled: BooleanBinding =
        Bindings.createBooleanBinding({ maxOpenRecent.get().toIntOrNull() == null }, maxOpenRecent)

    /** The localized window title (bundle key `window.settings.title`), built on first use. */
    val title: StringBinding by lazy {
        Bindings.createStringBinding({ resources.getString("window.settings.title") })
    }

    /** The localized text of [tileScalePercent], built on first use. */
    val tileScaleText: StringBinding by lazy { valueText("percent", tileScalePercent) }

    /** The localized text of [hoverZoomPercent], built on first use. */
    val hoverZoomText: StringBinding by lazy { valueText("percent", hoverZoomPercent) }

    /** The localized text of [historyRefreshSeconds], built on first use. */
    val historyRefreshText: StringBinding by lazy { valueText("seconds", historyRefreshSeconds) }

    /** The localized text of [zoomStepPercent], built on first use. */
    val zoomStepText: StringBinding by lazy { valueText("percent", zoomStepPercent) }

    /** The localized name of [mode] in a list of the window. */
    fun videoPreviewText(mode: VideoPreviewMode): String =
        resources.getString("window.settings.appearance.videoPreview.${mode.key}")

    /** Remembers that the recent files are to be cleared with OK. */
    fun requestClearRecent() {
        clearRecentWrapper.set(true)
    }

    /** Hands the copy over to the settings with one write; does nothing while [okDisabled]. */
    fun apply() {
        val maximum = maxOpenRecent.get().toIntOrNull() ?: return
        controller.apply(
            maxOpenRecent = maximum,
            tileScale = tileScalePercent.get().roundToInt() / PERCENT,
            hoverZoom = hoverZoomPercent.get().roundToInt() / PERCENT,
            historyRefreshSeconds = historyRefreshSeconds.get().roundToInt(),
            imageEditorZoomStep = zoomStepPercent.get().roundToInt() / PERCENT,
            clearRecent = clearRecentWrapper.get(),
            galleryVideoPreview = galleryVideoPreview.get(),
            historyVideoPreview = historyVideoPreview.get(),
        )
    }

    // The value of a slider as a whole number with its unit.
    private fun valueText(unit: String, value: DoubleProperty): StringBinding = Bindings.createStringBinding(
        { MessageFormat.format(resources.getString("window.settings.appearance.$unit"), value.get().roundToInt()) },
        value,
    )

    private companion object {
        const val PERCENT = 100.0
    }
}
