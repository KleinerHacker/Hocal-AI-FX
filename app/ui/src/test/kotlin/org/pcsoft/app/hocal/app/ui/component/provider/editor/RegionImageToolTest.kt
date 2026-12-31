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
import javafx.scene.Node
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.scene.layout.Pane
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension

/**
 * Tests of [RegionImageTool] with a tool that only marks a region, a selection.
 */
@ExtendWith(ApplicationExtension::class)
class RegionImageToolTest {

    // Created on first use, when the toolkit of the test run is ready.
    private val tool by lazy { SelectionTool() }
    private val image by lazy { WritableImage(100, 80) }

    /**
     * Use case: the user drags a selection; the image is not changed, the region is known to the tool and stays shown
     * as it was released.
     */
    @Test
    fun selectionChangesNothingAndStaysShown() {
        tool.press(image, Point2D(10.0, 20.0))
        tool.drag(image, Point2D(30.0, 30.0))

        assertNull(tool.release(image, Point2D(40.0, 60.0)))

        assertEquals(ImageRegion(10, 20, 30, 40), tool.selection)
        assertEquals(ImageRegion(10, 20, 30, 40), tool.shown)
        assertTrue(tool.overlay.isVisible)
    }

    /**
     * Use case: a click beside a selection removes it.
     */
    @Test
    fun clickRemovesTheSelection() {
        tool.press(image, Point2D(10.0, 20.0))
        tool.drag(image, Point2D(40.0, 60.0))
        tool.release(image, Point2D(40.0, 60.0))

        tool.press(image, Point2D(70.0, 70.0))
        tool.release(image, Point2D(70.0, 70.0))

        assertNull(tool.selection)
        assertFalse(tool.overlay.isVisible)
    }

    /** A tool that marks a region and leaves the image as it is. */
    private class SelectionTool : RegionImageTool(RectangleShape) {
        override val id: String = "selection"
        override val textKey: String = "component.imageToolPanel.tool.crop"
        override val icon: String = "crop"
        override val group: ImageOperationGroup = GeneralOperationGroup
        override val overlay: Node = Pane().apply { isVisible = false }
        override val keepsRegion: Boolean get() = true

        var selection: ImageRegion? = null
        var shown: ImageRegion? = null

        override fun draw(image: Image, region: ImageRegion?) {
            shown = region
        }

        override fun apply(image: Image, region: ImageRegion?): ImageEditRequest? {
            selection = region
            return null
        }
    }
}
