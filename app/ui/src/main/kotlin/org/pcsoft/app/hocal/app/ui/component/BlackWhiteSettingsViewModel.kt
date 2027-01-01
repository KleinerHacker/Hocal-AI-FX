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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.scene.paint.Color
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import java.util.Locale
import kotlin.math.roundToInt

/**
 * View model of the settings of the black and white filter: the values of the controls and the settings made of them.
 */
class BlackWhiteSettingsViewModel : ViewModel {

    /** The threshold from 0 to 1. */
    val threshold: DoubleProperty =
        SimpleDoubleProperty(this, "threshold", BlackWhiteFilterSettings.DEFAULT_THRESHOLD)

    /** Whether the two colours are swapped. */
    val inverted: BooleanProperty = SimpleBooleanProperty(this, "inverted", false)

    /** The colour of the pixels above the threshold. */
    val light: ObjectProperty<Color> =
        SimpleObjectProperty(this, "light", Color.web(BlackWhiteFilterSettings.DEFAULT_LIGHT))

    /** The colour of all other pixels. */
    val dark: ObjectProperty<Color> =
        SimpleObjectProperty(this, "dark", Color.web(BlackWhiteFilterSettings.DEFAULT_DARK))

    /** The settings as the filter takes them; the threshold has two decimals, as it is shown. */
    val value: ObservableValue<BlackWhiteFilterSettings> = Bindings.createObjectBinding(
        {
            BlackWhiteFilterSettings(
                (threshold.get() * 100).roundToInt() / 100.0,
                inverted.get(),
                hex(light.get()),
                hex(dark.get()),
            )
        },
        threshold,
        inverted,
        light,
        dark,
    )

    private fun hex(colour: Color): String {
        fun channel(value: Double) = (value * 255).roundToInt()
        return "#%02X%02X%02X".format(Locale.ROOT, channel(colour.red), channel(colour.green), channel(colour.blue))
    }
}
