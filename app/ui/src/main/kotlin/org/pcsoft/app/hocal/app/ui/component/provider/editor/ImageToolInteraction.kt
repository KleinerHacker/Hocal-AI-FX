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
import org.pcsoft.app.hocal.app.ui.component.ImageInteraction

/**
 * Joins an [ImageTool] to the image view: the gestures of the view go to the tool, and the edit a gesture asks for
 * goes to [onEdit].
 *
 * @param tool The tool that is used.
 * @param onEdit Takes over the edit a gesture asks for.
 */
internal class ImageToolInteraction(
    private val tool: ImageTool,
    private val onEdit: (ImageEditRequest) -> Unit,
) : ImageInteraction {
    override val overlay: Node? get() = tool.overlay

    override fun press(image: Image, point: Point2D) = tool.press(image, point)

    override fun drag(image: Image, point: Point2D) = tool.drag(image, point)

    override fun release(image: Image, point: Point2D) {
        tool.release(image, point)?.let(onEdit)
    }
}
