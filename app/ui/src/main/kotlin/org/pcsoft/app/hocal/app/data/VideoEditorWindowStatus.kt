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

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * What the application remembers of the video window, the entry `videoEditorWindow` of the status file. There is one
 * entry for all video windows: the one closed last wins.
 *
 * @property bounds position and size of the window in its normal state
 * @property maximized `true` if the window was maximized
 * @property dividers the positions of the dividers of the window
 * @property tabs the chosen tabs of the bars
 * @property groups the open group of each operation panel
 * @property volume how loud the sound is, from 0.0 (silent) to 1.0 (as recorded)
 * @property loop `true` if a video starts again at its end
 * @property playRange `true` if only the marked range of a video is played
 */
@JsonPropertyOrder("bounds", "maximized", "dividers", "tabs", "groups", "volume", "loop", "playRange")
data class VideoEditorWindowStatus(
    @get:JsonProperty("bounds") val bounds: WindowBounds = WindowBounds(null, null, DEFAULT_WIDTH, DEFAULT_HEIGHT),
    @get:JsonProperty("maximized") val maximized: Boolean = false,
    @get:JsonProperty("dividers") val dividers: VideoEditorWindowDividers = VideoEditorWindowDividers(),
    @get:JsonProperty("tabs") val tabs: VideoEditorWindowTabs = VideoEditorWindowTabs(),
    @get:JsonProperty("groups") val groups: VideoEditorWindowGroups = VideoEditorWindowGroups(),
    @get:JsonProperty("volume") val volume: Double = DEFAULT_VOLUME,
    @get:JsonProperty("loop") val loop: Boolean = false,
    @get:JsonProperty("playRange") val playRange: Boolean = false,
) {

    /** Sizes, defaults and reading of the status. */
    companion object {
        /** Default width of the window. */
        const val DEFAULT_WIDTH = 1200.0

        /** Default height of the window. */
        const val DEFAULT_HEIGHT = 800.0

        /** Smallest width of the window. */
        const val MIN_WIDTH = 900.0

        /** Smallest height of the window. */
        const val MIN_HEIGHT = 600.0

        /** Default volume. */
        const val DEFAULT_VOLUME = 1.0

        /** The status of a window that never remembered anything. */
        val DEFAULT = VideoEditorWindowStatus()

        /** Reads the status from the entry of the video window; every missing or unusable value has its default. */
        internal fun of(document: VideoEditorWindowDocument?, problems: MutableList<String>) = VideoEditorWindowStatus(
            bounds = WindowBounds.of(
                document?.bounds,
                "videoEditorWindow.bounds",
                problems,
                DEFAULT.bounds,
                MIN_WIDTH,
                MIN_HEIGHT,
            ),
            maximized = document?.maximized ?: false,
            dividers = VideoEditorWindowDividers.of(document?.dividers, problems),
            tabs = VideoEditorWindowTabs.of(document?.tabs, problems),
            groups = VideoEditorWindowGroups(document?.groups?.tools, document?.groups?.filters),
            volume = document?.volume?.limited("videoEditorWindow.volume", problems, 0.0, 1.0) ?: DEFAULT_VOLUME,
            loop = document?.loop ?: false,
            playRange = document?.playRange ?: false,
        )
    }
}
