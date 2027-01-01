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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings
import kotlin.math.roundToInt

/**
 * View model of the settings of the grayscale filter: the values of the controls and the settings made of them.
 */
class GrayscaleSettingsViewModel : ViewModel {

    /** The weight of red from 0 to 1. */
    val red: DoubleProperty = SimpleDoubleProperty(this, "red", GrayscaleFilterSettings.DEFAULT_WEIGHT)

    /** The weight of green from 0 to 1. */
    val green: DoubleProperty = SimpleDoubleProperty(this, "green", GrayscaleFilterSettings.DEFAULT_WEIGHT)

    /** The weight of blue from 0 to 1. */
    val blue: DoubleProperty = SimpleDoubleProperty(this, "blue", GrayscaleFilterSettings.DEFAULT_WEIGHT)

    /** The settings as the filter takes them; the weights have two decimals, as they are shown. */
    val value: ObservableValue<GrayscaleFilterSettings> = Bindings.createObjectBinding(
        { GrayscaleFilterSettings(rounded(red), rounded(green), rounded(blue)) },
        red,
        green,
        blue,
    )

    private fun rounded(weight: DoubleProperty): Double = (weight.get() * 100).roundToInt() / 100.0
}
