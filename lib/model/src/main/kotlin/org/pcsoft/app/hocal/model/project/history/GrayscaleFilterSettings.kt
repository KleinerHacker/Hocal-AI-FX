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
 * The settings of the grayscale filter: how much each colour channel counts for the grey of a pixel. Only the ratio of
 * the three weights matters; with equal weights every channel counts the same.
 *
 * @param red The weight of red, from 0 to 1.
 * @param green The weight of green, from 0 to 1.
 * @param blue The weight of blue, from 0 to 1.
 * @throws IllegalArgumentException if a weight is not from 0 to 1.
 */
@JsonPropertyOrder("red", "green", "blue")
data class GrayscaleFilterSettings(
    @get:JsonProperty("red") val red: Double = DEFAULT_WEIGHT,
    @get:JsonProperty("green") val green: Double = DEFAULT_WEIGHT,
    @get:JsonProperty("blue") val blue: Double = DEFAULT_WEIGHT,
) : FilterSettings {
    @get:JsonIgnore
    override val filterId: String get() = ID

    init {
        require(red in 0.0..1.0) { "The weight of red lies between 0 and 1: $red" }
        require(green in 0.0..1.0) { "The weight of green lies between 0 and 1: $green" }
        require(blue in 0.0..1.0) { "The weight of blue lies between 0 and 1: $blue" }
    }

    /** The id and the default of the filter. */
    companion object {
        /** Id of the grayscale filter. */
        const val ID: String = "grayscale"

        /** The weight of every channel without a setting. */
        const val DEFAULT_WEIGHT: Double = 0.5
    }
}
