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

import javafx.scene.Node
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.app.util.AnimatedPicture

/**
 * The preview of a video the tests show: `fixtures/video-preview.webp`, three pictures of one colour each, red, green
 * and blue in this order, encoded the way the application encodes its previews.
 */
internal object VideoPreviewTestData {

    /** The bytes of the preview. */
    fun content(): ByteArray =
        VideoPreviewTestData::class.java.getResourceAsStream("/fixtures/video-preview.webp")!!.use { it.readBytes() }

    /** The pictures of the preview. */
    fun pictures(): AnimatedPicture = checkNotNull(AnimatedPicture.of(content()))

    /** "red", "green" or "blue", whatever [image] shows in its middle; `null` without a picture. */
    fun colorOf(image: Image?): String? {
        val color = image?.pixelReader?.getColor((image.width / 2).toInt(), (image.height / 2).toInt()) ?: return null
        return when (maxOf(color.red, color.green, color.blue)) {
            color.red -> "red"
            color.green -> "green"
            else -> "blue"
        }
    }

    /** The view of the picture the preview inside [node] shows. */
    fun view(node: Node): ImageView = node.lookup("#imgPicture") as ImageView

    /** The colour of the picture the preview inside [node] shows. */
    fun shownColor(node: Node): String? = colorOf(view(node).image)
}
