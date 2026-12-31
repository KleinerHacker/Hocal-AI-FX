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

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * Position and size of a window in its normal state.
 *
 * @property x left edge of the window; `null` while the window has no remembered position and is centered
 * @property y top edge of the window; `null` while the window has no remembered position and is centered
 * @property width width of the window
 * @property height height of the window
 */
@JsonPropertyOrder("x", "y", "width", "height")
data class WindowBounds(
    @get:JsonProperty("x") @get:JsonInclude(JsonInclude.Include.NON_NULL) val x: Double?,
    @get:JsonProperty("y") @get:JsonInclude(JsonInclude.Include.NON_NULL) val y: Double?,
    @get:JsonProperty("width") val width: Double,
    @get:JsonProperty("height") val height: Double,
) {

    companion object {
        /**
         * Reads the bounds of a window: a position is used only if both edges are given, a size is at least the minimum.
         *
         * @param document the section as it was read
         * @param key the key of the section, for the problems
         * @param defaults the size of a window without a remembered one
         */
        internal fun of(
            document: BoundsDocument?,
            key: String,
            problems: MutableList<String>,
            defaults: WindowBounds,
            minWidth: Double,
            minHeight: Double,
        ): WindowBounds {
            var x = document?.x
            var y = document?.y
            if ((x == null) != (y == null)) {
                val missing = if (x == null) "x" else "y"
                val other = if (x == null) "y" else "x"
                problems += "Key '$key.$other': a position needs '$missing' too, it is not used"
                x = null
                y = null
            }
            return WindowBounds(
                x = x,
                y = y,
                width = document?.width?.limited("$key.width", problems, minimum = minWidth) ?: defaults.width,
                height = document?.height?.limited("$key.height", problems, minimum = minHeight) ?: defaults.height,
            )
        }
    }
}
