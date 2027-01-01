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

package org.pcsoft.app.hocal.thumbnail

import org.pcsoft.app.hocal.video.ContentSource
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.channels.Channels
import java.util.Locale
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream
import javax.imageio.stream.MemoryCacheImageOutputStream
import kotlin.math.roundToInt

/**
 * Creates the thumbnails of images in every format ImageIO reads. A thumbnail is a PNG of at most [MAX_WIDTH] x
 * [MAX_HEIGHT] pixels; the ratio of width and height is kept and nothing is ever enlarged.
 *
 * Nothing is cached on disk, so the content of an encrypted project never reaches it in the clear.
 */
class ImageThumbnailCreator : ThumbnailCreator {

    override val type: ThumbnailType = ThumbnailType.IMAGE

    // A reader of WebP is installed for the previews of videos only, WebP is no picture format of a project.
    private val extensions: Set<String> =
        ImageIO.getReaderFileSuffixes().map { it.lowercase(Locale.ROOT) }.filter(String::isNotEmpty).toSet() -
            WEBP_SUFFIXES

    override fun supports(extension: String): Boolean = extension.lowercase(Locale.ROOT) in extensions

    override fun create(content: ContentSource): Thumbnail = Thumbnail(type, encode(shrink(decode(content))))

    // A PNG inside the box that can be decoded completely.
    override fun isUsable(thumbnail: Thumbnail): Boolean {
        val reader = ImageIO.getImageReadersByFormatName(FORMAT).next()
        return try {
            MemoryCacheImageInputStream(thumbnail.content.inputStream()).use { input ->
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

    private fun decode(content: ContentSource): BufferedImage {
        // Read ahead of the decoding, so a content that fails is not taken for a damaged picture.
        val bytes = content.open().use { Channels.newInputStream(it).readAllBytes() }
        val image = try {
            ImageIO.read(MemoryCacheImageInputStream(bytes.inputStream()))
        } catch (e: IOException) {
            throw ThumbnailException("The image is damaged", e)
        } catch (e: RuntimeException) {
            // The decoders answer some damaged pictures with exceptions of their own arithmetic.
            throw ThumbnailException("The image is damaged", e)
        }
        return image ?: throw ThumbnailException("The content is no image of a known format")
    }

    private fun shrink(image: BufferedImage): BufferedImage {
        val scale = minOf(
            1.0,
            MAX_WIDTH.toDouble() / image.width,
            MAX_HEIGHT.toDouble() / image.height,
        )
        val width = scaled(image.width, scale, MAX_WIDTH)
        val height = scaled(image.height, scale, MAX_HEIGHT)
        // Halved step by step: a single large step would skip most of the pixels and flicker with fine patterns.
        var current = image
        while (current.width / 2 >= width && current.height / 2 >= height) {
            current = draw(current, current.width / 2, current.height / 2)
        }
        return draw(current, width, height)
    }

    // An extremely long and narrow picture keeps at least one pixel.
    private fun scaled(length: Int, scale: Double, limit: Int): Int = (length * scale).roundToInt().coerceIn(1, limit)

    private fun draw(image: BufferedImage, width: Int, height: Int): BufferedImage {
        val target = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val graphics = target.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            graphics.drawImage(image, 0, 0, width, height, null)
        } finally {
            graphics.dispose()
        }
        return target
    }

    private fun encode(image: BufferedImage): ByteArray {
        val bytes = ByteArrayOutputStream()
        MemoryCacheImageOutputStream(bytes).use { check(ImageIO.write(image, FORMAT, it)) { "No writer for PNG" } }
        return bytes.toByteArray()
    }

    /** The size of a thumbnail of an image. */
    companion object {
        /** Largest width of a thumbnail in pixels. */
        const val MAX_WIDTH: Int = 256

        /** Largest height of a thumbnail in pixels. */
        const val MAX_HEIGHT: Int = 72

        private const val FORMAT = "png"

        // Every file ending the reader of WebP announces.
        private val WEBP_SUFFIXES = setOf("webp", "wbp")
    }
}
