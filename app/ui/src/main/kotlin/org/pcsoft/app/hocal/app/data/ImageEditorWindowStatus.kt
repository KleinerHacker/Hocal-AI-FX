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
 * What the application remembers of the image editor window, the entry `imageEditorWindow` of the status file. There
 * is one entry for all editor windows: the one closed last wins.
 *
 * @property bounds position and size of the window in its normal state
 * @property maximized `true` if the window was maximized
 * @property dividers the positions of the dividers of the window
 * @property tabs the chosen tabs of the bars
 * @property zoom the zoom factor of the picture, 1.0 for 100 %
 * @property groups the open group of each operation panel
 */
@JsonPropertyOrder("bounds", "maximized", "dividers", "tabs", "zoom", "groups")
data class ImageEditorWindowStatus(
    @get:JsonProperty("bounds") val bounds: WindowBounds = WindowBounds(null, null, DEFAULT_WIDTH, DEFAULT_HEIGHT),
    @get:JsonProperty("maximized") val maximized: Boolean = false,
    @get:JsonProperty("dividers") val dividers: ImageEditorWindowDividers = ImageEditorWindowDividers(),
    @get:JsonProperty("tabs") val tabs: ImageEditorWindowTabs = ImageEditorWindowTabs(),
    @get:JsonProperty("zoom") val zoom: Double = DEFAULT_ZOOM,
    @get:JsonProperty("groups") val groups: ImageEditorWindowGroups = ImageEditorWindowGroups(),
) {

    companion object {
        /** Default width of the window. */
        const val DEFAULT_WIDTH = 1200.0

        /** Default height of the window. */
        const val DEFAULT_HEIGHT = 800.0

        /** Smallest width of the window. */
        const val MIN_WIDTH = 900.0

        /** Smallest height of the window. */
        const val MIN_HEIGHT = 600.0

        /** Default zoom of the picture. */
        const val DEFAULT_ZOOM = 1.0

        /** Smallest remembered zoom. */
        const val MIN_ZOOM = 0.5

        /** Largest remembered zoom. */
        const val MAX_ZOOM = 2.0

        /** The status of a window that never remembered anything. */
        val DEFAULT = ImageEditorWindowStatus()

        /** Reads the status from the entry of the editor window; every missing or unusable value has its default. */
        internal fun of(document: ImageEditorWindowDocument?, problems: MutableList<String>) = ImageEditorWindowStatus(
            bounds = WindowBounds.of(
                document?.bounds,
                "imageEditorWindow.bounds",
                problems,
                DEFAULT.bounds,
                MIN_WIDTH,
                MIN_HEIGHT,
            ),
            maximized = document?.maximized ?: false,
            dividers = ImageEditorWindowDividers.of(document?.dividers, problems),
            tabs = ImageEditorWindowTabs.of(document?.tabs, problems),
            zoom = document?.zoom?.limited("imageEditorWindow.zoom", problems, MIN_ZOOM, MAX_ZOOM) ?: DEFAULT_ZOOM,
            groups = ImageEditorWindowGroups(document?.groups?.tools, document?.groups?.filters),
        )
    }
}
