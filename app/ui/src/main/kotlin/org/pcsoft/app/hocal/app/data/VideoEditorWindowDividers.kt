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
 * The positions of the three dividers of the video window, each from `0.0` to `1.0` of its split pane.
 *
 * @property toolsVideo the divider between the tools and the video, from the left
 * @property videoPanels the divider between the video and the panels on the right, from the left; `null` while none is
 * remembered: the panels are then as wide as two filter buttons next to each other
 * @property filtersHistory the divider between the filter or AI panel and the history, from the top
 */
@JsonPropertyOrder("toolsVideo", "videoPanels", "filtersHistory")
data class VideoEditorWindowDividers(
    @get:JsonProperty("toolsVideo") val toolsVideo: Double = DEFAULT_TOOLS_VIDEO,
    @get:JsonProperty("videoPanels")
    @get:JsonInclude(JsonInclude.Include.NON_NULL)
    val videoPanels: Double? = null,
    @get:JsonProperty("filtersHistory") val filtersHistory: Double = DEFAULT_FILTERS_HISTORY,
) {

    /** Defaults and reading of the dividers. */
    companion object {
        /** Default position of the divider between the tools and the video. */
        const val DEFAULT_TOOLS_VIDEO = 0.13

        /** Default position of the divider between the upper panel and the history. */
        const val DEFAULT_FILTERS_HISTORY = 0.55

        /** Reads the dividers; a missing or unusable position has its default, that of the right side none. */
        internal fun of(
            document: VideoEditorDividersDocument?,
            problems: MutableList<String>,
        ): VideoEditorWindowDividers {
            fun remembered(value: Double?, key: String) =
                value?.limited("videoEditorWindow.dividers.$key", problems, 0.0, 1.0)

            return VideoEditorWindowDividers(
                toolsVideo = remembered(document?.toolsVideo, "toolsVideo") ?: DEFAULT_TOOLS_VIDEO,
                videoPanels = remembered(document?.videoPanels, "videoPanels"),
                filtersHistory = remembered(document?.filtersHistory, "filtersHistory") ?: DEFAULT_FILTERS_HISTORY,
            )
        }
    }
}
