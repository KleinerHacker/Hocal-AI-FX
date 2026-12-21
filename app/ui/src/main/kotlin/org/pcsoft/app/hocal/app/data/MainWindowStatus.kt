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

import java.util.Properties

/**
 * What the application remembers of the main window between two runs.
 *
 * All keys of the main window start with `window.main.`; every further window gets a status class and a prefix of its
 * own. The bounds are those of the window in its normal state, also while it is maximized, so that the window comes
 * back in the size it had before.
 *
 * @property x left edge of the window; `null` while the window has no remembered position and is centered
 * @property y top edge of the window; `null` while the window has no remembered position and is centered
 * @property width width of the window, never below [MIN_WIDTH]
 * @property height height of the window, never below [MIN_HEIGHT]
 * @property maximized `true` if the window was maximized
 * @property treeGalleryDividerPosition position of the divider between the project tree and the gallery, from `0.0`
 * to `1.0` of the width of the split pane
 */
data class MainWindowStatus(
    val x: Double? = null,
    val y: Double? = null,
    val width: Double = DEFAULT_WIDTH,
    val height: Double = DEFAULT_HEIGHT,
    val maximized: Boolean = false,
    val treeGalleryDividerPosition: Double = DEFAULT_TREE_GALLERY_DIVIDER_POSITION,
) {

    /**
     * The result of reading a status from properties.
     *
     * @property status the status; every key that was missing or unusable has its default value
     * @property problems one text per key that was present but unusable; empty if everything was usable
     */
    data class ReadResult(val status: MainWindowStatus, val problems: List<String>)

    companion object {
        /** Key of the left edge of the window. */
        const val KEY_X = "window.main.bounds.x"

        /** Key of the top edge of the window. */
        const val KEY_Y = "window.main.bounds.y"

        /** Key of the width of the window. */
        const val KEY_WIDTH = "window.main.bounds.width"

        /** Key of the height of the window. */
        const val KEY_HEIGHT = "window.main.bounds.height"

        /** Key of the maximized state of the window. */
        const val KEY_MAXIMIZED = "window.main.state.maximized"

        /** Key of the position of the divider between the project tree and the gallery. */
        const val KEY_TREE_GALLERY_DIVIDER_POSITION = "window.main.split.tree-gallery.position"

        /** Default width of the window. */
        const val DEFAULT_WIDTH = 1280.0

        /** Default height of the window. */
        const val DEFAULT_HEIGHT = 800.0

        /** Smallest width of the window. */
        const val MIN_WIDTH = 900.0

        /** Smallest height of the window. */
        const val MIN_HEIGHT = 600.0

        /** Default position of the divider between the project tree and the gallery. */
        const val DEFAULT_TREE_GALLERY_DIVIDER_POSITION = 0.25

        /** The status of a window that never remembered anything: default size, centered, not maximized. */
        val DEFAULT = MainWindowStatus()

        /**
         * Reads the status from [properties]. A key that is missing gets its default value silently; a key with an
         * unusable value gets it too and is reported in the result.
         *
         * @param properties the properties to read
         * @return the status and the problems found
         */
        fun readFrom(properties: Properties): ReadResult {
            val problems = mutableListOf<String>()

            fun number(key: String): Double? {
                val text = properties.getProperty(key)?.trim() ?: return null
                val value = text.toDoubleOrNull()?.takeIf { it.isFinite() }
                if (value == null) problems += "Value '$text' of key '$key' is not a number"
                return value
            }

            val x = number(KEY_X)
            val y = number(KEY_Y)
            val hasPosition = x != null && y != null
            if ((x != null) != (y != null)) problems += "Keys '$KEY_X' and '$KEY_Y' must be given together"

            val width = number(KEY_WIDTH)?.coerceAtLeast(MIN_WIDTH) ?: DEFAULT_WIDTH
            val height = number(KEY_HEIGHT)?.coerceAtLeast(MIN_HEIGHT) ?: DEFAULT_HEIGHT
            val divider = number(KEY_TREE_GALLERY_DIVIDER_POSITION)?.coerceIn(0.0, 1.0)
                ?: DEFAULT_TREE_GALLERY_DIVIDER_POSITION

            val maximizedText = properties.getProperty(KEY_MAXIMIZED)?.trim()
            val maximized = when (maximizedText?.lowercase()) {
                null -> false
                "true" -> true
                "false" -> false
                else -> {
                    problems += "Value '$maximizedText' of key '$KEY_MAXIMIZED' is not true or false"
                    false
                }
            }

            val status = MainWindowStatus(
                x = if (hasPosition) x else null,
                y = if (hasPosition) y else null,
                width = width,
                height = height,
                maximized = maximized,
                treeGalleryDividerPosition = divider,
            )
            return ReadResult(status, problems)
        }

        /**
         * Writes the values of [status] under their keys into [properties], the counterpart of [readFrom]. Keys of other
         * windows or of other data stay as they are; without a position the keys of the position are removed.
         *
         * @param properties the properties to write into
         * @param status the status to write
         */
        fun writeTo(properties: Properties, status: MainWindowStatus) {
            if (status.x != null && status.y != null) {
                properties.setProperty(KEY_X, status.x.toString())
                properties.setProperty(KEY_Y, status.y.toString())
            } else {
                properties.remove(KEY_X)
                properties.remove(KEY_Y)
            }
            properties.setProperty(KEY_WIDTH, status.width.toString())
            properties.setProperty(KEY_HEIGHT, status.height.toString())
            properties.setProperty(KEY_MAXIMIZED, status.maximized.toString())
            properties.setProperty(KEY_TREE_GALLERY_DIVIDER_POSITION, status.treeGalleryDividerPosition.toString())
        }
    }
}
