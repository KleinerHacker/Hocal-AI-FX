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

package org.pcsoft.app.hocal.app.ui.window

import javafx.geometry.Rectangle2D

/**
 * Decides whether a remembered window position and size still fit the screens of the machine; the screens may have
 * changed since the position was remembered.
 */
internal object WindowPlacement {
    /** Width of the title bar part that must lie on a screen so the user can still grab the window. */
    private const val MIN_VISIBLE_WIDTH = 100.0

    /** Height of the title bar part that must lie on a screen. */
    private const val MIN_VISIBLE_HEIGHT = 30.0

    /**
     * Tells whether the title bar of a window at the given position can be reached on one of the screens: at least
     * [MIN_VISIBLE_WIDTH] x [MIN_VISIBLE_HEIGHT] of its top edge lie inside the usable area of a screen.
     *
     * @param x left edge of the window
     * @param y top edge of the window
     * @param width width of the window
     * @param screens the usable areas of all screens
     * @return `true` if the position can be used
     */
    fun isReachable(x: Double, y: Double, width: Double, screens: List<Rectangle2D>): Boolean =
        screens.any { screen ->
            val visibleWidth = minOf(x + width, screen.maxX) - maxOf(x, screen.minX)
            val visibleHeight = minOf(y + MIN_VISIBLE_HEIGHT, screen.maxY) - maxOf(y, screen.minY)
            visibleWidth >= MIN_VISIBLE_WIDTH && visibleHeight >= MIN_VISIBLE_HEIGHT
        }

    /**
     * Limits a size to the largest screen, but never below the minimum size of the window.
     *
     * @param width the remembered width
     * @param height the remembered height
     * @param minWidth the smallest width of the window
     * @param minHeight the smallest height of the window
     * @param screens the usable areas of all screens; without a screen the size stays as it is
     * @return the width and the height to use
     */
    fun limitSize(
        width: Double,
        height: Double,
        minWidth: Double,
        minHeight: Double,
        screens: List<Rectangle2D>,
    ): Pair<Double, Double> {
        val maxWidth = screens.maxOfOrNull { it.width } ?: Double.MAX_VALUE
        val maxHeight = screens.maxOfOrNull { it.height } ?: Double.MAX_VALUE
        return width.coerceIn(minWidth, maxOf(minWidth, maxWidth)) to
            height.coerceIn(minHeight, maxOf(minHeight, maxHeight))
    }
}
