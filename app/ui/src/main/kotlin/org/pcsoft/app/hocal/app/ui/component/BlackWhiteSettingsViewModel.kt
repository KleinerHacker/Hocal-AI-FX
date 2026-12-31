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
import org.pcsoft.app.hocal.app.ui.component.provider.editor.BlackWhiteFilter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * View model of the settings of the black and white filter: the values of the controls and the settings made of them.
 */
class BlackWhiteSettingsViewModel : ViewModel {

    /** The threshold from 0 to 1. */
    val threshold: DoubleProperty =
        SimpleDoubleProperty(this, "threshold", BlackWhiteFilter.DEFAULT_THRESHOLD.toDouble())

    /** Whether the two colours are swapped. */
    val inverted: BooleanProperty = SimpleBooleanProperty(this, "inverted", false)

    /** The colour of the pixels above the threshold. */
    val light: ObjectProperty<Color> = SimpleObjectProperty(this, "light", Color.web(BlackWhiteFilter.DEFAULT_LIGHT))

    /** The colour of all other pixels. */
    val dark: ObjectProperty<Color> = SimpleObjectProperty(this, "dark", Color.web(BlackWhiteFilter.DEFAULT_DARK))

    /** The settings as the filter takes them; the threshold has two decimals, as it is shown. */
    val values: ObservableValue<Map<String, String>> = Bindings.createObjectBinding(
        {
            mapOf(
                BlackWhiteFilter.THRESHOLD to "%.2f".format(Locale.ROOT, threshold.get()),
                BlackWhiteFilter.INVERTED to inverted.get().toString(),
                BlackWhiteFilter.LIGHT to hex(light.get()),
                BlackWhiteFilter.DARK to hex(dark.get()),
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
