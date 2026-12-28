/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The data of a history entry that was cut out of another version. It is a read-only value object: it never
 * changes after its creation, so it has no FX model.
 *
 * @property x Left edge of the kept area in pixels of the version that was cut, at least 0.
 * @property y Top edge of the kept area in pixels of the version that was cut, at least 0.
 * @property width Width of the kept area in pixels, at least 1.
 * @property height Height of the kept area in pixels, at least 1.
 * @throws IllegalArgumentException if a value is below its minimum.
 */
@JsonPropertyOrder("x", "y", "width", "height")
data class CropEntryData @JsonCreator constructor(
    @JsonProperty("x", required = true) val x: Int,
    @JsonProperty("y", required = true) val y: Int,
    @JsonProperty("width", required = true) val width: Int,
    @JsonProperty("height", required = true) val height: Int,
) : HistoryEntryData {

    init {
        require(x >= 0 && y >= 0) { "The origin of a crop must not be negative: $x, $y" }
        require(width >= 1 && height >= 1) { "A crop needs at least one pixel: $width x $height" }
    }
}
