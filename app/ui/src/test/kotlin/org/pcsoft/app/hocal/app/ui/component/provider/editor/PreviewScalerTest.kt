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

import javafx.scene.image.WritableImage
import javafx.scene.paint.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension

/** Test of the small copy of a picture that a preview works on. */
@ExtendWith(ApplicationExtension::class)
class PreviewScalerTest {
    private fun picture(width: Int, height: Int, colour: (x: Int, y: Int) -> Int = { _, _ -> -1 }) =
        WritableImage(width, height).also {
            for (x in 0 until width) for (y in 0 until height) it.pixelWriter.setArgb(x, y, colour(x, y))
        }

    /**
     * Use case: a picture that fits into the preview is shown as it is, it is not enlarged.
     */
    @Test
    fun smallPictureStays() {
        val image = picture(PreviewScaler.MAX_WIDTH, PreviewScaler.MAX_HEIGHT)

        assertSame(image, PreviewScaler.scale(image))
    }

    /**
     * Use case: a wide and a high picture are made small enough, each with its ratio kept.
     */
    @Test
    fun largePictureKeepsItsRatio() {
        val wide = PreviewScaler.scale(picture(800, 400))
        val high = PreviewScaler.scale(picture(400, 680))

        assertEquals(400.0 to 200.0, wide.width to wide.height)
        assertEquals(200.0 to 340.0, high.width to high.height)
    }

    /**
     * Use case: every pixel of the small picture is the mean of the pixels it stands for.
     */
    @Test
    fun pixelsAreAveraged() {
        val stripes = picture(800, 2) { x, _ -> if (x % 2 == 0) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }

        val scaled = PreviewScaler.scale(stripes)

        assertEquals(0xFF808080.toInt(), scaled.pixelReader.getArgb(0, 0))
    }

    /**
     * Use case: the colour of a transparent pixel does not show in the mean, as after a crop.
     */
    @Test
    fun transparentPixelsBringNoColour() {
        val halves = picture(800, 2) { x, _ -> if (x % 2 == 0) 0x0000FF00 else 0xFFFF0000.toInt() }

        val colour = PreviewScaler.scale(halves).pixelReader.getColor(0, 0)

        assertEquals(Color.RED.red, colour.red, 0.01)
        assertEquals(0.0, colour.green, 0.01)
        assertEquals(0.5, colour.opacity, 0.01)
    }
}
