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

package org.pcsoft.app.hocal.app.util

import javafx.scene.image.Image
import javafx.scene.image.PixelFormat
import java.awt.image.BufferedImage
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageOutputStream

/**
 * Which files are images the application takes: the file chooser of the import, the previews and the files dropped or
 * pasted from outside ask here. It also writes a picture that has no file into one.
 */
internal object ImageFiles {
    /** The file extensions the image reader of the Java runtime knows, in lower case. */
    val extensions: Set<String> = ImageIO.getReaderFileSuffixes().map { it.lowercase(Locale.ROOT) }.toSet()

    /** Whether [extension], without the dot and in any case, is one of an image. */
    fun isImageExtension(extension: String): Boolean = extension.lowercase(Locale.ROOT) in extensions

    /** Whether [file] is an existing file, not a directory, with the extension of an image. */
    fun isSupported(file: Path): Boolean =
        isImageExtension(file.fileName?.toString().orEmpty().substringAfterLast('.', "")) && Files.isRegularFile(file)

    /**
     * Writes [image] as a PNG into [file], its transparency included.
     *
     * @throws java.io.IOException if the file cannot be written.
     */
    fun writePng(image: Image, file: Path) {
        check(ImageIO.write(buffered(image), "png", file.toFile())) { "No writer for PNG" }
    }

    /** [image] as the bytes of a PNG, its transparency included; nothing is cached on disk. */
    fun encodePng(image: Image): ByteArray {
        val bytes = ByteArrayOutputStream()
        MemoryCacheImageOutputStream(bytes).use {
            check(ImageIO.write(buffered(image), "png", it)) { "No writer for PNG" }
        }
        return bytes.toByteArray()
    }

    private fun buffered(image: Image): BufferedImage {
        val width = image.width.toInt()
        val height = image.height.toInt()
        val pixels = IntArray(width * height)
        val reader = checkNotNull(image.pixelReader) { "The picture cannot be read" }
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width)
        val buffered = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        buffered.setRGB(0, 0, width, height, pixels, 0, width)
        return buffered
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
