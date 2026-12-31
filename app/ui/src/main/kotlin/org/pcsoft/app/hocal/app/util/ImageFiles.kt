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
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import java.awt.Color
import java.awt.image.BufferedImage
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream
import javax.imageio.stream.MemoryCacheImageOutputStream

/**
 * Which files are images the application takes: the file chooser of the import, the previews and the files dropped or
 * pasted from outside ask here. It also reads a picture from a stream and writes one into a file or into bytes, see
 * [ImageFormat].
 */
internal object ImageFiles {
    /** The file extensions of all supported formats, in lower case. */
    val extensions: Set<String> = ImageFormat.entries.flatMap { it.extensions }.toSet()

    /** Whether [extension], without the dot and in any case, is one of an image. */
    fun isImageExtension(extension: String): Boolean = extension.lowercase(Locale.ROOT) in extensions

    /** Whether [file] is an existing file, not a directory, with the extension of an image. */
    fun isSupported(file: Path): Boolean =
        isImageExtension(file.fileName?.toString().orEmpty().substringAfterLast('.', "")) && Files.isRegularFile(file)

    /**
     * The picture in [content], in any supported format, or `null` if it cannot be decoded. Nothing is cached on disk,
     * so decrypted content never reaches it in the clear.
     */
    fun read(content: InputStream): Image? {
        val buffered = try {
            ImageIO.read(MemoryCacheImageInputStream(content))
        } catch (_: Exception) {
            null
        } ?: return null
        val width = buffered.width
        val height = buffered.height
        val pixels = buffered.getRGB(0, 0, width, height, null, 0, width)
        return WritableImage(width, height).also {
            it.pixelWriter.setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width)
        }
    }

    /**
     * Writes [image] in [format] into [file]. A format without transparency shows the transparent parts white.
     *
     * @throws java.io.IOException if the file cannot be written.
     */
    fun write(image: Image, file: Path, format: ImageFormat) {
        check(ImageIO.write(buffered(image, format), format.formatName, file.toFile())) {
            "No writer for ${format.formatName}"
        }
    }

    /** [image] as the bytes of a file in [format], see [write]; nothing is cached on disk. */
    fun encode(image: Image, format: ImageFormat): ByteArray {
        val bytes = ByteArrayOutputStream()
        MemoryCacheImageOutputStream(bytes).use {
            check(ImageIO.write(buffered(image, format), format.formatName, it)) { "No writer for ${format.formatName}" }
        }
        return bytes.toByteArray()
    }

    private fun buffered(image: Image, format: ImageFormat): BufferedImage {
        val width = image.width.toInt()
        val height = image.height.toInt()
        val pixels = IntArray(width * height)
        val reader = checkNotNull(image.pixelReader) { "The picture cannot be read" }
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width)
        val buffered = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        buffered.setRGB(0, 0, width, height, pixels, 0, width)
        if (format.imageType == BufferedImage.TYPE_INT_ARGB) return buffered

        val opaque = BufferedImage(width, height, format.imageType)
        val graphics = opaque.createGraphics()
        try {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, width, height)
            graphics.drawImage(buffered, 0, 0, null)
        } finally {
            graphics.dispose()
        }
        return opaque
    }

    /**
     * Divides [files] into those to import and the failures of the others, both in the order of [files]. A directory or
     * a missing file counts as unreadable, any other unsupported one as no image.
     */
    fun split(files: List<Path>): Pair<List<Path>, List<ImportFailure>> {
        val (supported, others) = files.partition(::isSupported)
        val failures = others.map {
            val reason = if (Files.isRegularFile(it)) ImportFailureReason.NOT_AN_IMAGE else ImportFailureReason.UNREADABLE
            ImportFailure(it, reason)
        }
        return supported to failures
    }
}
