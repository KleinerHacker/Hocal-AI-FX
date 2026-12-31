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

import javafx.scene.shape.ClosePath
import javafx.scene.shape.LineTo
import javafx.scene.shape.MoveTo
import javafx.scene.shape.PathElement

/**
 * The form a [RegionImageTool] has inside its region: the region says where and how large, the shape says which of it
 * belongs to the form. A further form - an ellipse or a star - is one more implementation and works with every region
 * tool.
 */
interface RegionShape {
    /** The closed outline of the shape inside [region], in pixels of the image; new elements with every call. */
    fun outline(region: ImageRegion): List<PathElement>

    /** Whether the pixel at [x], [y] of the image belongs to the shape inside [region]. */
    fun covers(region: ImageRegion, x: Int, y: Int): Boolean
}

/** The shape that fills its whole region. */
data object RectangleShape : RegionShape {
    override fun outline(region: ImageRegion): List<PathElement> {
        val left = region.x.toDouble()
        val top = region.y.toDouble()
        val right = left + region.width
        val bottom = top + region.height
        return listOf(MoveTo(left, top), LineTo(right, top), LineTo(right, bottom), LineTo(left, bottom), ClosePath())
    }

    override fun covers(region: ImageRegion, x: Int, y: Int): Boolean =
        x >= region.x && x < region.x + region.width && y >= region.y && y < region.y + region.height
}
