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

package org.pcsoft.app.hocal.app.ui.component

import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.image.Image

/**
 * What is done on the picture of a [ZoomImageView] from outside: it draws over the picture and takes the gestures of
 * the primary mouse button. Everything is given in pixels of the picture, so it stays right whatever the zoom is. The
 * view knows nothing else about it.
 */
interface ImageInteraction {
    /**
     * What is drawn over the picture, in pixels of the picture, or `null` for nothing. It takes no mouse input and is
     * read once, when the interaction is handed to the view.
     */
    val overlay: Node? get() = null

    /** The mouse was pressed at [point] on [image]. */
    fun press(image: Image, point: Point2D)

    /** The pressed mouse was moved to [point]; the point may lie outside of [image]. */
    fun drag(image: Image, point: Point2D)

    /** The mouse was released at [point], which may lie outside of [image]. */
    fun release(image: Image, point: Point2D)
}
