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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.image.Image
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The base of every tool that works on a region the user drags. It follows the gesture and works out the pixels; a
 * region reaching over the edge of the image ends there, one without a pixel of the image - a click - holds nothing.
 *
 * The region is not the form: which part of it the tool means is its [shape]. What the user sees while dragging is not
 * shared either: every tool brings its own [overlay] and draws into it with [draw].
 *
 * A region tool need not change the image: one that only marks a region, a selection for instance, ends its gesture
 * without an [ImageEditRequest] and keeps its overlay with [keepsRegion].
 *
 * @param shape The form inside the dragged region.
 */
abstract class RegionImageTool(protected val shape: RegionShape) : ImageTool {
    abstract override val overlay: Node

    /** Whether the overlay goes on showing the region after the gesture; by default it is hidden. */
    protected open val keepsRegion: Boolean get() = false

    private var anchor: Point2D? = null

    /**
     * Shows the [shape] inside [region] of [image] in the [overlay] in the way of this tool; `null` while the dragged
     * region holds no pixel. The overlay is shown and hidden by the base class.
     */
    protected abstract fun draw(image: Image, region: ImageRegion?)

    /**
     * Ends a gesture: what the tool does with the [shape] inside [region] of [image]. `null` stands for a gesture
     * without a pixel, a click for instance.
     *
     * @return the change of the image to compute, or `null` if the tool changes nothing.
     */
    protected abstract fun apply(image: Image, region: ImageRegion?): ImageEditRequest?

    final override fun press(image: Image, point: Point2D) {
        anchor = point
    }

    final override fun drag(image: Image, point: Point2D) {
        val start = anchor ?: return
        draw(image, region(image, start, point))
        overlay.isVisible = true
    }

    final override fun release(image: Image, point: Point2D): ImageEditRequest? {
        val start = anchor ?: return null
        anchor = null
        val region = region(image, start, point)
        val stays = keepsRegion && region != null
        // The release may lie elsewhere than the last drag.
        if (stays) draw(image, region)
        overlay.isVisible = stays
        return apply(image, region)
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
