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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.image.Image
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The base of every tool that works on a region the user drags. It follows the gesture and works out the pixels; a
 * region reaching over the edge of the image ends there, one without a pixel of the image - a click - changes nothing.
 *
 * The region is not the form: which part of it the tool means is its [shape]. What the user sees while dragging is not
 * shared either: every tool brings its own [overlay] and draws into it with [draw].
 *
 * @param shape The form inside the dragged region.
 */
abstract class RegionImageTool(protected val shape: RegionShape) : ImageTool {
    abstract override val overlay: Node

    private var anchor: Point2D? = null

    /**
     * Shows the [shape] inside [region] of [image] in the [overlay] in the way of this tool; `null` while the dragged
     * region holds no pixel. The overlay is shown and hidden by the base class.
     */
    protected abstract fun draw(image: Image, region: ImageRegion?)

    /** What the tool does with the [shape] inside [region] of [image]. */
    protected abstract fun apply(image: Image, region: ImageRegion): ImageEdit

    final override fun press(image: Image, point: Point2D) {
        anchor = point
    }

    final override fun drag(image: Image, point: Point2D) {
        val start = anchor ?: return
        draw(image, region(image, start, point))
        overlay.isVisible = true
    }

    final override fun release(image: Image, point: Point2D): ImageEdit? {
        val start = anchor ?: return null
        anchor = null
        overlay.isVisible = false
        return region(image, start, point)?.let { apply(image, it) }
    }

    /** The whole pixels of [image] between [from] and [to], or `null` if there is none. */
    private fun region(image: Image, from: Point2D, to: Point2D): ImageRegion? {
        val width = image.width.toInt()
        val height = image.height.toInt()
        val minX = min(from.x, to.x).roundToInt().coerceIn(0, width)
        val maxX = max(from.x, to.x).roundToInt().coerceIn(0, width)
        val minY = min(from.y, to.y).roundToInt().coerceIn(0, height)
        val maxY = max(from.y, to.y).roundToInt().coerceIn(0, height)
        if (maxX <= minX || maxY <= minY) return null
        return ImageRegion(minX, minY, maxX - minX, maxY - minY)
    }
}
