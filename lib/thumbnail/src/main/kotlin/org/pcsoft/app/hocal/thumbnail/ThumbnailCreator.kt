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

package org.pcsoft.app.hocal.thumbnail

import java.io.IOException
import java.io.InputStream
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

/**
 * Creates the thumbnails of one kind of media. A thumbnail is a PNG of at most [MAX_WIDTH] x [MAX_HEIGHT] pixels.
 *
 * A creator holds no state, so several threads may use it at once.
 */
interface ThumbnailCreator {

    /**
     * Whether this creator reads files with [extension], given without the dot; capitals do not matter.
     */
    fun supports(extension: String): Boolean

    /**
     * Creates the thumbnail of the media file in [content] and returns it as the bytes of a PNG. The ratio of width
     * and height is kept and nothing is ever enlarged. The stream is read, but left open.
     *
     * @throws ThumbnailException if [content] cannot be decoded.
     * @throws java.io.IOException if [content] cannot be read.
     */
    fun create(content: InputStream): ByteArray

    /** The size of a thumbnail and the known creators. */
    companion object {
        /** Largest width of a thumbnail in pixels. */
        const val MAX_WIDTH: Int = 256

        /** Largest height of a thumbnail in pixels. */
        const val MAX_HEIGHT: Int = 72

        private val creators: List<ThumbnailCreator> = listOf(ImageThumbnailCreator())

        /**
         * The creator for files with [extension], given without the dot, or `null` if media of this type get no
         * thumbnail.
         */
        fun forExtension(extension: String): ThumbnailCreator? = creators.firstOrNull { it.supports(extension) }

        /**
         * Whether [content] is a thumbnail as a creator makes it: a PNG of at most [MAX_WIDTH] x [MAX_HEIGHT] pixels that
         * can be decoded completely. One that is not has to be created again.
         */
        fun isThumbnail(content: ByteArray): Boolean {
            val reader = ImageIO.getImageReadersByFormatName("png").next()
            return try {
                MemoryCacheImageInputStream(content.inputStream()).use { input ->
                    reader.input = input
                    // The size comes first: a damaged header may promise a picture that does not fit into the memory.
                    reader.getWidth(0) <= MAX_WIDTH && reader.getHeight(0) <= MAX_HEIGHT && reader.read(0) != null
                }
            } catch (_: IOException) {
                false
            } catch (_: RuntimeException) {
                // The decoder answers some damaged pictures with exceptions of its own arithmetic.
                false
            } finally {
                reader.dispose()
            }
        }
    }
}
