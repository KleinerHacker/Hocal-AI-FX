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

package org.pcsoft.app.hocal.app.util

import javafx.scene.image.Image
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.stream.MemoryCacheImageInputStream

/**
 * The pictures of an animated picture that is held in memory, here the WebP preview of a video. The [first] one is decoded
 * with [of]; every other one only when it is asked for, and it is kept until [release]. Nothing is cached on disk, so the
 * content of an encrypted project never reaches it in the clear.
 *
 * Has to be used on the FX thread.
 *
 * @property count the number of pictures
 * @property first the picture shown at rest
 */
class AnimatedPicture private constructor(private val content: ByteArray, val count: Int, val first: Image) {
    private val held = arrayOfNulls<Image>(count)
    private var reader: ImageReader? = null

    /** The picture number [index], counted from 0, or `null` if it cannot be decoded. */
    fun picture(index: Int): Image? {
        if (index == 0) return first
        held[index]?.let { return it }
        return try {
            val open = reader ?: open(content).also { reader = it }
            ImageFiles.toImage(open.read(index)).also { held[index] = it }
        } catch (_: Exception) {
            null
        }
    }

    /** Frees every picture but the first one; they are decoded anew when asked for. */
    fun release() {
        held.fill(null)
        reader?.dispose()
        reader = null
    }

    /** Creates animated pictures. */
    companion object {
        /** The pictures of [content], or `null` if it cannot be decoded. */
        fun of(content: ByteArray): AnimatedPicture? = try {
            val reader = open(content)
            try {
                AnimatedPicture(content, reader.getNumImages(true), ImageFiles.toImage(reader.read(0)))
            } finally {
                reader.dispose()
            }
        } catch (_: Exception) {
            null
        }

        // Throws if no reader knows the content.
        private fun open(content: ByteArray): ImageReader {
            val stream = MemoryCacheImageInputStream(content.inputStream())
            return ImageIO.getImageReaders(stream).next().also { it.input = stream }
        }
    }
}
