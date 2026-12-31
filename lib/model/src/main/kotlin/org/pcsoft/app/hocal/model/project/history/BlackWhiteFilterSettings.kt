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

package org.pcsoft.app.hocal.model.project.history

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The settings of the black and white filter.
 *
 * @param threshold The mean of red, green and blue, from 0 to 1, above which a pixel gets the light colour.
 * @param inverted Whether the two colours are swapped.
 * @param light The light colour as `#RRGGBB`.
 * @param dark The dark colour as `#RRGGBB`.
 * @throws IllegalArgumentException if [threshold] is not from 0 to 1 or a colour has another form.
 */
@JsonPropertyOrder("threshold", "inverted", "light", "dark")
data class BlackWhiteFilterSettings(
    @get:JsonProperty("threshold") val threshold: Double = DEFAULT_THRESHOLD,
    @get:JsonProperty("inverted") val inverted: Boolean = false,
    @get:JsonProperty("light") val light: String = DEFAULT_LIGHT,
    @get:JsonProperty("dark") val dark: String = DEFAULT_DARK,
) : FilterSettings {
    @get:JsonIgnore
    override val filterId: String get() = ID

    init {
        require(threshold in 0.0..1.0) { "The threshold lies between 0 and 1: $threshold" }
        require(COLOUR.matches(light)) { "Not a colour of the form #RRGGBB: $light" }
        require(COLOUR.matches(dark)) { "Not a colour of the form #RRGGBB: $dark" }
    }

    /** The id and the defaults of the filter. */
    companion object {
        /** Id of the black and white filter. */
        const val ID: String = "blackWhite"

        /** The threshold without a setting. */
        const val DEFAULT_THRESHOLD: Double = 0.5

        /** The light colour without a setting: white. */
        const val DEFAULT_LIGHT: String = "#FFFFFF"

        /** The dark colour without a setting: black. */
        const val DEFAULT_DARK: String = "#000000"

        private val COLOUR = Regex("#[0-9A-Fa-f]{6}")
    }
}
