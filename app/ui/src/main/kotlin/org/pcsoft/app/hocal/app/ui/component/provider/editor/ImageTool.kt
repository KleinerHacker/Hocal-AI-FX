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
import java.util.ResourceBundle

/**
 * An [ImageOperation] that is used with the mouse on the image.
 *
 * Whoever shows the image forwards the gestures of the primary mouse button to the active tool, with every point in
 * pixels of the image, so a tool stays right whatever the zoom is. A tool cannot change the image itself: the only way
 * to a changed image is the [ImageEditRequest] that ends a gesture; it is computed later and gives an [ImageEdit],
 * which always carries the data of its history entry. A tool that changes nothing ends its gestures without one.
 *
 * A tool keeps the state of a running gesture, so every editor needs tools of its own. A tool that works on a region
 * the user drags is a [RegionImageTool]; the form inside that region is its [RegionShape].
 */
interface ImageTool : ImageOperation {
    /**
     * What the tool draws over the image, in pixels of the image, or `null` for a tool without. The node takes no
     * mouse input and stays the same for the life of the tool.
     */
    val overlay: Node? get() = null

    /** The mouse was pressed at [point] on [image]. */
    fun press(image: Image, point: Point2D)

    /** The pressed mouse was moved to [point]; the point may lie outside of [image]. */
    fun drag(image: Image, point: Point2D)

    /**
     * The mouse was released at [point], which may lie outside of [image].
     *
     * @return the edit the gesture asks for, or `null` if it changes nothing.
     */
    fun release(image: Image, point: Point2D): ImageEditRequest?

    /** The registration place of the tools. */
    companion object {
        /**
         * New instances of all tools of the application, in the order they are shown; the groups follow the order of
         * their first tool. A further tool is added here only.
         */
        fun standard(resources: ResourceBundle = ResourceBundle.getBundle("messages/bundle")): List<ImageTool> =
            listOf(CropTool(resources))
    }
}
