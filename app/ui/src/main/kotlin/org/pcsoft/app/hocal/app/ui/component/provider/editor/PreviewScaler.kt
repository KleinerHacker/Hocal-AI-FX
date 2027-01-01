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

import javafx.scene.image.Image
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import kotlin.math.roundToInt

/** Makes the small copy of a picture that a preview works on. */
object PreviewScaler {
    /** The largest width of a preview in pixels. */
    const val MAX_WIDTH: Int = 400

    /** The largest height of a preview in pixels. */
    const val MAX_HEIGHT: Int = 340

    /**
     * [image] made small enough for [MAX_WIDTH] x [MAX_HEIGHT], with its ratio kept; every pixel is the mean of the
     * pixels it stands for. A picture that fits already is returned as it is, it is never enlarged.
     */
    fun scale(image: Image): Image {
        val width = image.width.toInt()
        val height = image.height.toInt()
        val factor = minOf(MAX_WIDTH.toDouble() / width, MAX_HEIGHT.toDouble() / height)
        if (factor >= 1.0) return image
        val targetWidth = (width * factor).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * factor).roundToInt().coerceAtLeast(1)

        // Premultiplied, so that the colour of a transparent pixel does not show in the mean.
        val format = PixelFormat.getIntArgbPreInstance()
        val source = IntArray(width * height)
        checkNotNull(image.pixelReader) { "The picture cannot be read" }
            .getPixels(0, 0, width, height, format, source, 0, width)
        val target = IntArray(targetWidth * targetHeight)
        for (y in 0 until targetHeight) {
            val rows = y * height / targetHeight until (y + 1) * height / targetHeight
            for (x in 0 until targetWidth) {
                val columns = x * width / targetWidth until (x + 1) * width / targetWidth
                target[y * targetWidth + x] = mean(source, width, columns, rows)
            }
        }
        return WritableImage(targetWidth, targetHeight).also {
            it.pixelWriter.setPixels(0, 0, targetWidth, targetHeight, format, target, 0, targetWidth)
        }
    }

    private fun mean(pixels: IntArray, width: Int, columns: IntRange, rows: IntRange): Int {
        var alpha = 0L
        var red = 0L
        var green = 0L
        var blue = 0L
        for (y in rows) for (x in columns) {
            val argb = pixels[y * width + x]
            alpha += argb ushr 24
            red += argb ushr 16 and 0xFF
            green += argb ushr 8 and 0xFF
            blue += argb and 0xFF
        }
        val count = (columns.last - columns.first + 1L) * (rows.last - rows.first + 1L)
        fun part(sum: Long) = ((sum + count / 2) / count).toInt()
        return (part(alpha) shl 24) or (part(red) shl 16) or (part(green) shl 8) or part(blue)
    }
}
