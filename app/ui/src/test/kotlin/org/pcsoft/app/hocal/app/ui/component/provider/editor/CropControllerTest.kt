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
import javafx.scene.shape.PathElement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.testfx.framework.junit5.ApplicationExtension

/**
 * Tests of [CropController]: the cut of an image without the tool and its overlay.
 */
@ExtendWith(ApplicationExtension::class)
class CropControllerTest {

    private val image by lazy {
        WritableImage(10, 8).also {
            for (x in 0 until 10) {
                for (y in 0 until 8) it.pixelWriter.setArgb(x, y, color(x, y))
            }
        }
    }

    /**
     * Use case: the cut has the size of the region, holds its pixels and is described by the region.
     */
    @Test
    fun theRegionIsCutOut() {
        val request = CropController(RectangleShape).request(ImageRegion(2, 1, 4, 3), "Crop")

        val edit = request.compute(image)

        assertEquals(TaskKinds.CROP, request.kind)
        assertEquals("Crop", edit.name)
        assertEquals(CropEntryData(2, 1, 4, 3), edit.data)
        assertEquals(4.0, edit.image.width)
        assertEquals(3.0, edit.image.height)
        assertEquals(color(2, 1), edit.image.pixelReader.getArgb(0, 0))
        assertEquals(color(5, 3), edit.image.pixelReader.getArgb(3, 2))
    }

    /**
     * Use case: what lies outside of the cut shape is transparent.
     */
    @Test
    fun outsideOfTheShapeIsTransparent() {
        val edit = CropController(FirstColumnShape).request(ImageRegion(2, 1, 4, 3), "Crop").compute(image)

        assertEquals(color(2, 1), edit.image.pixelReader.getArgb(0, 0))
        assertEquals(0, edit.image.pixelReader.getArgb(1, 0))
    }

    private fun color(x: Int, y: Int): Int = (0xFF shl 24) or (x shl 16) or (y shl 8)

    /** A form that covers the first column of a region only. */
    private object FirstColumnShape : RegionShape {
        override fun outline(region: ImageRegion): List<PathElement> = emptyList()

        override fun covers(region: ImageRegion, x: Int, y: Int): Boolean = x == region.x
    }
}
