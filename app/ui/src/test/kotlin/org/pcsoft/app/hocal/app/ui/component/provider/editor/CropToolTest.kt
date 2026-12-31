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

import javafx.geometry.Point2D
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.scene.shape.ClosePath
import javafx.scene.shape.LineTo
import javafx.scene.shape.MoveTo
import javafx.scene.shape.PathElement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.testfx.framework.junit5.ApplicationExtension
import java.io.ByteArrayInputStream
import java.util.ResourceBundle
import javax.imageio.ImageIO

/**
 * Tests of [CropTool].
 */
@ExtendWith(ApplicationExtension::class)
class CropToolTest {

    private val bundle = ResourceBundle.getBundle("messages/bundle")
    // Created on first use, when the toolkit of the test run is ready.
    private val tool by lazy { CropTool(bundle) }
    private val image by lazy { picture(100, 80) }

    /**
     * Use case: the user drags a rectangle over the image; the result is the cut image as PNG, named after the tool,
     * with the rectangle as data of the history entry.
     */
    @Test
    fun dragCutsTheImage() {
        val edit = checkNotNull(crop(Point2D(10.0, 20.0), Point2D(40.0, 60.0)))

        assertEquals(bundle.getString("component.imageToolPanel.tool.crop"), edit.name)
        assertEquals(CropEntryData(10, 20, 30, 40), edit.data)
        assertEquals(30.0, edit.image.width)
        assertEquals(40.0, edit.image.height)
        val decoded = ImageIO.read(ByteArrayInputStream(edit.content))
        assertEquals(30, decoded.width)
        assertEquals(40, decoded.height)
        assertEquals(color(10, 20), decoded.getRGB(0, 0))
        assertEquals(color(39, 59), decoded.getRGB(29, 39))
    }

    /**
     * Use case: the user drags from the lower right to the upper left corner; the rectangle is the same.
     */
    @Test
    fun directionOfTheDragDoesNotMatter() {
        assertEquals(CropEntryData(10, 20, 30, 40), crop(Point2D(40.0, 60.0), Point2D(10.0, 20.0))?.data)
    }

    /**
     * Use case: the user drags over the edge of the image; the rectangle ends at the edge.
     */
    @Test
    fun rectangleIsClippedToTheImage() {
        assertEquals(CropEntryData(0, 0, 50, 30), crop(Point2D(-20.0, -5.0), Point2D(50.0, 30.0))?.data)
        assertEquals(CropEntryData(60, 40, 40, 40), crop(Point2D(60.0, 40.0), Point2D(500.0, 500.0))?.data)
    }

    /**
     * Use case: a click without an area, or a rectangle beside the image, changes nothing.
     */
    @Test
    fun rectangleWithoutPixelChangesNothing() {
        assertNull(crop(Point2D(10.0, 20.0), Point2D(10.0, 20.0)))
        assertNull(crop(Point2D(10.0, 20.0), Point2D(10.0, 60.0)))
        assertNull(crop(Point2D(200.0, 200.0), Point2D(300.0, 300.0)))
    }

    /**
     * Use case: while the user drags, everything outside of the rectangle is darkened and the rectangle stays clear;
     * after the release the darkening is gone.
     */
    @Test
    fun overlayDarkensTheOutsideWhileDragging() {
        assertFalse(tool.overlay.isVisible)
        tool.press(image, Point2D(10.0, 20.0))
        assertFalse(tool.overlay.isVisible)

        tool.drag(image, Point2D(40.0, 60.0))

        assertTrue(tool.overlay.isVisible)
        assertTrue(tool.overlay.isMouseTransparent)
        listOf(Point2D(25.0, 10.0), Point2D(25.0, 70.0), Point2D(5.0, 40.0), Point2D(70.0, 40.0)).forEach {
            assertTrue(tool.overlay.contains(it), "Outside point $it")
        }
        listOf(Point2D(10.5, 20.5), Point2D(25.0, 40.0), Point2D(39.5, 59.5)).forEach {
            assertFalse(tool.overlay.contains(it), "Inside point $it")
        }

        tool.release(image, Point2D(40.0, 60.0))

        assertFalse(tool.overlay.isVisible)
    }

    /**
     * Use case: the tool cuts another form than a rectangle; the darkening follows the form, and what lies outside of
     * it is transparent in the result.
     */
    @Test
    fun anotherShapeDecidesWhatStays() {
        val triangle = CropTool(bundle, TriangleShape)
        triangle.press(image, Point2D(10.0, 20.0))
        triangle.drag(image, Point2D(40.0, 60.0))

        assertTrue(triangle.overlay.contains(Point2D(35.0, 25.0)), "In the region, outside of the triangle")
        assertFalse(triangle.overlay.contains(Point2D(15.0, 55.0)), "Inside of the triangle")

        val edit = checkNotNull(triangle.release(image, Point2D(40.0, 60.0))).compute(image)

        val decoded = ImageIO.read(ByteArrayInputStream(edit.content))
        assertEquals(color(10, 59), decoded.getRGB(0, 39))
        assertEquals(0, decoded.getRGB(29, 0) ushr 24)
        assertEquals(CropEntryData(10, 20, 30, 40), edit.data)
    }

    /**
     * Use case: the application offers the crop tool in the group "General".
     */
    @Test
    fun cropIsTheStandardToolOfTheGeneralGroup() {
        val standard = ImageTool.standard(bundle)

        assertEquals(listOf("crop"), standard.map { it.id })
        assertEquals(GeneralOperationGroup, standard.single().group)
    }

    private fun crop(from: Point2D, to: Point2D): ImageEdit? {
        tool.press(image, from)
        tool.drag(image, to)
        return tool.release(image, to)?.compute(image)
    }

    private fun color(x: Int, y: Int): Int = (0xFF shl 24) or (x shl 16) or (y shl 8)

    private fun picture(width: Int, height: Int): Image {
        val picture = WritableImage(width, height)
        for (x in 0 until width) {
            for (y in 0 until height) {
                picture.pixelWriter.setArgb(x, y, color(x, y))
            }
        }
        return picture
    }

    /** The lower left half of a region, a form that does not fill it. */
    private object TriangleShape : RegionShape {
        override fun outline(region: ImageRegion): List<PathElement> {
            val left = region.x.toDouble()
            val top = region.y.toDouble()
            return listOf(
                MoveTo(left, top),
                LineTo(left, top + region.height),
                LineTo(left + region.width, top + region.height),
                ClosePath(),
            )
        }

        override fun covers(region: ImageRegion, x: Int, y: Int): Boolean =
            (x - region.x + 0.5) / region.width <= (y - region.y + 0.5) / region.height
    }
}
