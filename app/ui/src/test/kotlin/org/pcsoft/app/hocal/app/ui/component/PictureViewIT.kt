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

package org.pcsoft.app.hocal.app.ui.component

import javafx.beans.property.SimpleObjectProperty
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.image.ImageView
import javafx.scene.image.WritableImage
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/** Integration test of the picture view, shown in a real stage with a picture of 40 x 20 pixels. */
@ExtendWith(ApplicationExtension::class)
class PictureViewIT {

    private lateinit var stage: Stage
    private lateinit var view: PictureView
    private val picture = WritableImage(40, 20)

    /**
     * Shows a view without a picture. A group never resizes its child beyond the preferred size, which a test chooses.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        view = PictureView()
        stage.scene = Scene(Group(view), 300.0, 300.0)
        stage.show()
    }

    private fun space(width: Double, height: Double) = fx {
        view.setPrefSize(width, height)
        stage.scene.root.applyCss()
        stage.scene.root.layout()
    }

    private fun shown(): ImageView = view.lookup("#imgPicture") as ImageView

    /**
     * Use case: the view asks for no size of its own, so it never keeps its parent from becoming smaller, also with a
     * large picture.
     */
    @Test
    fun asksForNoSize() {
        fx { view.image = WritableImage(400, 400) }

        assertEquals(0.0, view.minWidth(-1.0))
        assertEquals(0.0, view.minHeight(-1.0))
        assertEquals(0.0, view.prefWidth(-1.0))
        assertEquals(0.0, view.prefHeight(-1.0))
    }

    /**
     * Use case: by default the picture fills the space. A narrow and high space cuts it at its sides: the part shown
     * has the proportions of the space, lies in the middle and is as high as the picture.
     */
    @Test
    fun fillsANarrowSpaceByDefault() {
        fx { view.image = picture }
        space(100.0, 200.0)

        assertSame(picture, shown().image)
        assertEquals(PreviewFit.COVER, view.fit)
        assertEquals(100.0, shown().fitWidth)
        assertEquals(200.0, shown().fitHeight)
        assertFalse(shown().isPreserveRatio)
        val part = shown().viewport
        assertEquals(10.0, part.width, 0.001)
        assertEquals(20.0, part.height, 0.001)
        assertEquals(15.0, part.minX, 0.001)
        assertEquals(0.0, part.minY, 0.001)
    }

    /**
     * Use case: the space changes while the picture is shown. A wide and low space cuts the picture at its upper and
     * lower edge.
     */
    @Test
    fun followsItsSpace() {
        fx { view.image = picture }
        space(100.0, 200.0)

        space(200.0, 50.0)

        val part = shown().viewport
        assertEquals(40.0, part.width, 0.001)
        assertEquals(10.0, part.height, 0.001)
        assertEquals(5.0, part.minY, 0.001)
    }

    /**
     * Use case: the fit is changed to "contain" and back. "Contain" shows the whole picture with its proportions,
     * "cover" cuts it again.
     */
    @Test
    fun followsTheFit() {
        fx { view.image = picture }
        space(100.0, 200.0)

        fx { view.fit = PreviewFit.CONTAIN }
        assertNull(shown().viewport)
        assertTrue(shown().isPreserveRatio)

        fx { view.fit = PreviewFit.COVER }
        assertEquals(10.0, shown().viewport.width, 0.001)
        assertFalse(shown().isPreserveRatio)
    }

    /**
     * Use case: the fit is bound to a property of the caller, as the media preview does. Also a change made before the
     * view has a space, and every later one, reaches the picture.
     */
    @Test
    fun followsABoundFit() {
        val fit = SimpleObjectProperty(PreviewFit.COVER)
        fx {
            view.fitProperty.bind(fit)
            view.image = picture
            fit.set(PreviewFit.CONTAIN)
        }
        space(100.0, 200.0)
        assertNull(shown().viewport)

        fx { fit.set(PreviewFit.COVER) }

        assertEquals(10.0, shown().viewport.width, 0.001)
    }

    /**
     * Use case: the picture is exchanged while shown, also against no picture. The part shown is that of the new one.
     */
    @Test
    fun followsThePicture() {
        fx { view.image = picture }
        space(100.0, 100.0)

        val other = WritableImage(20, 40)
        fx { view.image = other }
        assertSame(other, shown().image)
        assertEquals(10.0, shown().viewport.minY, 0.001)
        assertEquals(20.0, shown().viewport.height, 0.001)

        fx { view.image = null }
        assertNull(shown().image)
    }
}
