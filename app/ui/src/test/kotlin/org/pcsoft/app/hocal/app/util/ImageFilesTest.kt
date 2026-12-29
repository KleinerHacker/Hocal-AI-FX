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

import javafx.scene.image.WritableImage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import org.testfx.framework.junit5.ApplicationExtension
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * Tests of [ImageFiles].
 */
@ExtendWith(ApplicationExtension::class)
class ImageFilesTest {

    /**
     * Use case: image files are taken whatever the case of their extension; other files count as no image, directories
     * and missing files as unreadable.
     */
    @Test
    fun splitDividesByWhatCanBeImported(@TempDir directory: Path) {
        val lower = Files.createFile(directory.resolve("one.png"))
        val upper = Files.createFile(directory.resolve("two.JPG"))
        val text = Files.createFile(directory.resolve("notes.txt"))
        val folder = Files.createDirectory(directory.resolve("folder.png"))
        val missing = directory.resolve("gone.png")

        val (supported, failures) = ImageFiles.split(listOf(lower, text, folder, upper, missing))

        assertEquals(listOf(lower, upper), supported)
        assertEquals(
            listOf(
                ImportFailure(text, ImportFailureReason.NOT_AN_IMAGE),
                ImportFailure(folder, ImportFailureReason.UNREADABLE),
                ImportFailure(missing, ImportFailureReason.UNREADABLE),
            ),
            failures,
        )
    }

    /**
     * Use case: the supported formats are exactly what the runtime reads, and each of them can be written.
     */
    @Test
    fun formatsMatchTheImageSupportOfTheRuntime() {
        assertEquals(ImageIO.getReaderFileSuffixes().map { it.lowercase() }.toSet(), ImageFiles.extensions)
        ImageFormat.entries.forEach {
            assertTrue(ImageIO.getImageWritersByFormatName(it.formatName).hasNext(), "Writer of $it")
        }
    }

    /**
     * Use case: a picture is turned into bytes or a file of every format and can be read again.
     */
    @Test
    fun everyFormatIsEncodedAndWritten(@TempDir directory: Path) {
        val picture = WritableImage(8, 6)

        ImageFormat.entries.forEach { format ->
            val encoded = ImageIO.read(ByteArrayInputStream(ImageFiles.encode(picture, format)))
            assertEquals(8 to 6, encoded.width to encoded.height, "Encoded $format")

            val file = directory.resolve("picture.${format.extensions.first()}")
            ImageFiles.write(picture, file, format)
            val written = ImageIO.read(file.toFile())
            assertEquals(8 to 6, written.width to written.height, "Written $format")
        }
    }

    /**
     * Use case: PNG keeps the transparency of a picture; a format without transparency shows it white.
     */
    @Test
    fun transparencyBecomesWhiteWithoutAlpha() {
        // A new picture is transparent everywhere.
        val picture = WritableImage(8, 8)

        fun pixel(format: ImageFormat) =
            ImageIO.read(ByteArrayInputStream(ImageFiles.encode(picture, format))).getRGB(0, 0)

        assertEquals(0, pixel(ImageFormat.PNG) ushr 24)
        assertEquals(-1, pixel(ImageFormat.BMP))
        assertEquals(-1, pixel(ImageFormat.JPEG))
    }
}

