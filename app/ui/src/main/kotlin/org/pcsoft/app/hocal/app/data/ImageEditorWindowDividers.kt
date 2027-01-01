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
 * The positions of the three dividers of the image editor window, each from `0.0` to `1.0` of its split pane.
 *
 * @property toolsImage the divider between the tools and the picture, from the left
 * @property imagePanels the divider between the picture and the panels on the right, from the left; `null` while none
 * is remembered: the panels are then as wide as two filter buttons next to each other
 * @property filtersHistory the divider between the filter or AI panel and the history, from the top
 */
@JsonPropertyOrder("toolsImage", "imagePanels", "filtersHistory")
data class ImageEditorWindowDividers(
    @get:JsonProperty("toolsImage") val toolsImage: Double = DEFAULT_TOOLS_IMAGE,
    @get:JsonProperty("imagePanels")
    @get:JsonInclude(JsonInclude.Include.NON_NULL)
    val imagePanels: Double? = null,
    @get:JsonProperty("filtersHistory") val filtersHistory: Double = DEFAULT_FILTERS_HISTORY,
) {

    companion object {
        /** Default position of the divider between the tools and the picture. */
        const val DEFAULT_TOOLS_IMAGE = 0.13

        /** Default position of the divider between the upper panel and the history. */
        const val DEFAULT_FILTERS_HISTORY = 0.55

        /** Reads the dividers; a missing or unusable position has its default, that of the right side none. */
        internal fun of(
            document: ImageEditorDividersDocument?,
            problems: MutableList<String>,
        ): ImageEditorWindowDividers {
            fun remembered(value: Double?, key: String) =
                value?.limited("imageEditorWindow.dividers.$key", problems, 0.0, 1.0)

            fun position(value: Double?, key: String, default: Double) = remembered(value, key) ?: default

            return ImageEditorWindowDividers(
                toolsImage = position(document?.toolsImage, "toolsImage", DEFAULT_TOOLS_IMAGE),
                imagePanels = remembered(document?.imagePanels, "imagePanels"),
                filtersHistory = position(document?.filtersHistory, "filtersHistory", DEFAULT_FILTERS_HISTORY),
            )
        }
    }
}
