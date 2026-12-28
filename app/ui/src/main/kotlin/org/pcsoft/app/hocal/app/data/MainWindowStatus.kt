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

package org.pcsoft.app.hocal.app.data

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * What the application remembers of the main window between two runs, the entry `mainWindow` of the status file.
 *
 * The bounds are those of the window in its normal state, also while it is maximized, so that the window comes back in
 * the size it had before.
 *
 * @property bounds position and size of the window
 * @property maximized `true` if the window was maximized
 * @property dividers the positions of the dividers of the window
 */
@JsonPropertyOrder("bounds", "maximized", "dividers")
data class MainWindowStatus(
    @get:JsonProperty("bounds") val bounds: WindowBounds = WindowBounds(null, null, DEFAULT_WIDTH, DEFAULT_HEIGHT),
    @get:JsonProperty("maximized") val maximized: Boolean = false,
    @get:JsonProperty("dividers") val dividers: MainWindowDividers = MainWindowDividers(),
) {

    companion object {
        /** Default width of the window. */
        const val DEFAULT_WIDTH = 1280.0

        /** Default height of the window. */
        const val DEFAULT_HEIGHT = 800.0

        /** Smallest width of the window. */
        const val MIN_WIDTH = 900.0

        /** Smallest height of the window. */
        const val MIN_HEIGHT = 600.0

        /** The status of a window that never remembered anything: default size, centered, not maximized. */
        val DEFAULT = MainWindowStatus()

        /** Reads the status from the entry of the main window; every missing or unusable value has its default. */
        internal fun of(document: MainWindowDocument?, problems: MutableList<String>): MainWindowStatus {
            val bounds = document?.bounds
            var x = bounds?.x
            var y = bounds?.y
            if ((x == null) != (y == null)) {
                val missing = if (x == null) "x" else "y"
                val other = if (x == null) "y" else "x"
                problems += "Key 'mainWindow.bounds.$other': a position needs '$missing' too, it is not used"
                x = null
                y = null
            }
            return MainWindowStatus(
                bounds = WindowBounds(
                    x = x,
                    y = y,
                    width = bounds?.width
                        ?.limited("mainWindow.bounds.width", problems, minimum = MIN_WIDTH) ?: DEFAULT_WIDTH,
                    height = bounds?.height
                        ?.limited("mainWindow.bounds.height", problems, minimum = MIN_HEIGHT) ?: DEFAULT_HEIGHT,
                ),
                maximized = document?.maximized ?: false,
                dividers = MainWindowDividers.of(document?.dividers, problems),
            )
        }
    }
}
