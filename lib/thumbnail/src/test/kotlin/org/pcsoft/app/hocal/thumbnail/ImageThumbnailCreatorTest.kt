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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.imageio.ImageIO

/**
 * Tests of [ImageThumbnailCreator] and of the choice of a creator in [ThumbnailCreator].
 */
class ImageThumbnailCreatorTest {

    private val creator = ImageThumbnailCreator()

    /** A picture of one color in the given format. */
    private fun picture(
        width: Int,
        height: Int,
        format: String = "png",
        type: Int = BufferedImage.TYPE_INT_RGB,
        color: Color = Color.RED,
    ): ByteArray {
        val image = BufferedImage(width, height, type)
        for (y in 0 until height) for (x in 0 until width) image.setRGB(x, y, color.rgb)
        return encoded(image, format)
    }

    private fun encoded(image: BufferedImage, format: String = "png"): ByteArray =
        ByteArrayOutputStream().also { check(ImageIO.write(image, format, it)) }.toByteArray()

    private fun create(content: ByteArray): BufferedImage {
        val created = creator.create(content.inputStream())
        assertEquals(ThumbnailType.IMAGE to "png", created.type to created.format)
        val thumbnail = created.content
        assertArrayEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), thumbnail.copyOf(4))
        return ImageIO.read(thumbnail.inputStream())
    }

    /**
     * Use case: a picture of any size becomes a PNG inside the box of 256 x 72 pixels. The side that reaches the box
     * first decides, the ratio is kept, and an extremely long picture keeps at least one pixel of its short side.
     */
    @ParameterizedTest
    @CsvSource(
        "512, 144, 256, 72",
        "1920, 1080, 128, 72",
        "1000, 2000, 36, 72",
        "1000, 100, 256, 26",
        "257, 72, 256, 72",
        "3000, 2, 256, 1",
        "2, 3000, 1, 72",
    )
    fun `a large picture is shrunk into the box`(width: Int, height: Int, expectedWidth: Int, expectedHeight: Int) {
        val thumbnail = create(picture(width, height))

        assertEquals(expectedWidth to expectedHeight, thumbnail.width to thumbnail.height)
    }

    /**
     * Use case: a picture that fits into the box keeps its size and its pixels; it is never enlarged.
     */
    @ParameterizedTest
    @CsvSource("1, 1", "20, 10", "256, 72")
    fun `a small picture is not enlarged`(width: Int, height: Int) {
        val thumbnail = create(picture(width, height))

        assertEquals(width to height, thumbnail.width to thumbnail.height)
        assertEquals(Color.RED.rgb, thumbnail.getRGB(0, 0))
        assertEquals(Color.RED.rgb, thumbnail.getRGB(width - 1, height - 1))
    }

    /**
     * Use case: every pixel of the picture counts. A fine pattern of black and white columns becomes an even gray
     * instead of plain black or plain white, which a scaling that skips pixels would give.
     */
    @Test
    fun `a fine pattern is averaged`() {
        val image = BufferedImage(1024, 288, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until 288) for (x in 0 until 1024) image.setRGB(x, y, if (x % 2 == 0) 0 else 0xFFFFFF)

        val thumbnail = create(encoded(image))

        val red = Color(thumbnail.getRGB(128, 36)).red
        assertTrue(red in 120..135) { "Expected a medium gray but was $red" }
    }

    /**
     * Use case: a transparent picture has a transparent thumbnail.
     */
    @Test
    fun `transparency is kept`() {
        val thumbnail = create(picture(600, 300, type = BufferedImage.TYPE_INT_ARGB, color = Color(0, 0, 0, 0)))

        assertEquals(0, thumbnail.getRGB(10, 10) ushr 24)
    }

    /**
     * Use case: the thumbnail is a PNG, whatever the format of the picture is.
     */
    @ParameterizedTest
    @ValueSource(strings = ["png", "jpg", "gif", "bmp", "tiff"])
    fun `every format gives a png`(format: String) {
        val thumbnail = create(picture(512, 144, format))

        assertEquals(256 to 72, thumbnail.width to thumbnail.height)
    }

    /**
     * Use case: content that is no picture, empty content and a picture cut off in the middle are reported as an error
     * of their own type, so the caller can go on without a thumbnail.
     */
    @Test
    fun `content that cannot be decoded is reported`() {
        val cut = picture(300, 300).let { it.copyOf(it.size / 2) }

        for (content in listOf("no image".toByteArray(), ByteArray(0), cut)) {
            assertThrows(ThumbnailException::class.java) { creator.create(content.inputStream()) }
        }
    }

    /**
     * Use case: a stored thumbnail is checked before it is used. What a creator made passes, up to the full size of the
     * box.
     */
    @ParameterizedTest
    @CsvSource("1, 1", "512, 144", "1000, 2000")
    fun `a created thumbnail is recognized`(width: Int, height: Int) {
        val created = creator.create(picture(width, height).inputStream())

        assertTrue(creator.isUsable(created))
        assertNotNull(ThumbnailCreator.restore(created.format, created.content))
    }

    /**
     * Use case: a stored thumbnail is damaged although it begins like a PNG: it is cut off behind the signature, in
     * the header or in the pixels. It does not pass, and neither does anything that is no PNG at all.
     */
    @Test
    fun `a damaged thumbnail is refused`() {
        val thumbnail = picture(100, 50)
        val damaged = listOf(8, 20, thumbnail.size / 2).map { thumbnail.copyOf(it) }

        for (content in damaged + listOf(ByteArray(0), "no image".toByteArray(), picture(100, 50, "jpg"))) {
            assertNull(ThumbnailCreator.restore("png", content)) { "Accepted ${content.size} bytes" }
        }
    }

    /**
     * Use case: a picture larger than the box, on either side, was made by something else and is no thumbnail.
     */
    @ParameterizedTest
    @CsvSource("257, 72", "256, 73")
    fun `a picture outside of the box is no thumbnail`(width: Int, height: Int) {
        assertNull(ThumbnailCreator.restore("png", picture(width, height)))
    }

    /**
     * Use case: a stored thumbnail has a format no kind knows, for instance one of a newer version of the application. It
     * cannot be shown, whatever it holds; a thumbnail cannot even be built with a format that is not its own.
     */
    @Test
    fun `an unknown format is refused`() {
        assertNull(ThumbnailCreator.restore("wave", picture(10, 10)))
        assertNull(ThumbnailType.forFormat("wave"))
        assertEquals(ThumbnailType.IMAGE, ThumbnailType.forFormat("png"))
        assertThrows(IllegalArgumentException::class.java) { Thumbnail(ThumbnailType.IMAGE, "wave", ByteArray(1)) }
    }

    /**
     * Use case: a stream that fails while it is read is a problem of the source, not of the picture; its own error
     * arrives at the caller.
     */
    @Test
    fun `a failing stream keeps its error`() {
        val failure = IOException("disk failure")
        val failing = object : InputStream() {
            override fun read(): Int = throw failure
        }

        assertSame(failure, assertThrows(IOException::class.java) { creator.create(failing) })
    }

    /**
     * Use case: the stream belongs to the caller and is not closed.
     */
    @Test
    fun `the given stream stays open`() {
        var closed = false
        val input = object : ByteArrayInputStream(picture(4, 4)) {
            override fun close() {
                closed = true
            }
        }

        creator.create(input)

        assertFalse(closed)
    }

    /**
     * Use case: the type of a medium decides by its extension, in any case, whether it gets a thumbnail.
     */
    @ParameterizedTest
    @ValueSource(strings = ["png", "PNG", "jpg", "jpeg", "gif", "bmp", "tif"])
    fun `image extensions are supported`(extension: String) {
        assertTrue(creator.supports(extension))
        assertNotNull(ThumbnailCreator.forExtension(extension))
    }

    /**
     * Use case: sound, video, unknown types and a missing extension have no creator and therefore no thumbnail.
     */
    @ParameterizedTest
    @ValueSource(strings = ["mp3", "mp4", "txt", ".png", ""])
    fun `other extensions are refused`(extension: String) {
        assertFalse(creator.supports(extension))
        assertNull(ThumbnailCreator.forExtension(extension))
    }
}
