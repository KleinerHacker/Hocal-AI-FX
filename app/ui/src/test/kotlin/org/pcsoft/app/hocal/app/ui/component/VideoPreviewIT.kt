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

package org.pcsoft.app.hocal.app.ui.component

import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.ScrollPane
import javafx.scene.layout.Region
import javafx.scene.layout.StackPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.colorOf
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.pictures
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.shownColor
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.view
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/**
 * Integration test of the preview of a video, shown in a real stage inside a scroll pane that is lower than its content.
 */
@ExtendWith(ApplicationExtension::class)
class VideoPreviewIT {

    private lateinit var stage: Stage
    private lateinit var preview: VideoPreview
    private lateinit var box: VBox
    private lateinit var scroll: ScrollPane

    /**
     * Shows a preview of three pictures at the top of a scroll pane that can be scrolled past it.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        preview = VideoPreview()
        preview.picture = pictures()
        preview.setMinSize(64.0, 36.0)
        preview.setPrefSize(64.0, 36.0)
        preview.setMaxSize(64.0, 36.0)
        box = VBox(preview, Region().apply { minHeight = 600.0 })
        scroll = ScrollPane(box)
        scroll.setPrefSize(120.0, 100.0)
        scroll.setMaxSize(120.0, 100.0)
        stage.scene = Scene(StackPane(Group(scroll)), 200.0, 150.0)
        stage.show()
    }

    // Every colour the preview shows from now on, in its order.
    private fun record(): List<String> {
        val colors = CopyOnWriteArrayList<String>()
        onFx { view(preview).imageProperty().addListener { _, _, image -> colorOf(image)?.let(colors::add) } }
        return colors
    }

    private fun await(condition: () -> Boolean) {
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { condition() }
    }

    // The preview has moved on a few times, so every picture has been shown.
    private fun awaitMoving() {
        val colors = record()
        await { colors.size >= 3 }
    }

    // Several pictures would have passed in this time.
    private fun assertStill() {
        val colors = record()
        WaitForAsyncUtils.sleep(600, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(emptyList<String>(), colors.toList())
        assertEquals("red", onFx { shownColor(preview) })
    }

    /** Use case: at rest the preview shows its first picture and does not move. */
    @Test
    fun showsTheFirstPictureAtRest() {
        assertStill()
    }

    /** Use case: an animated preview shows all pictures in their order, again and again. */
    @Test
    fun loopsThroughAllPictures() {
        val colors = record()

        onFx { preview.animated = true }

        await { colors.size >= 7 }
        assertEquals(listOf("green", "blue", "red", "green", "blue", "red", "green"), colors.take(7))
    }

    /** Use case: a preview that stops moving shows its first picture again. */
    @Test
    fun returnsToTheFirstPicture() {
        onFx { preview.animated = true }
        awaitMoving()
        await { onFx { shownColor(preview) } != "red" }

        onFx { preview.animated = false }

        assertStill()
    }

    /** Use case: an invisible preview does not move; visible again it does. */
    @Test
    fun invisiblePreviewStandsStill() {
        onFx { preview.animated = true }
        awaitMoving()

        onFx { preview.isVisible = false }
        assertStill()

        onFx { preview.isVisible = true }
        awaitMoving()
    }

    /** Use case: a preview that is taken out of the scene does not move; back in it does. */
    @Test
    fun removedPreviewStandsStill() {
        onFx { preview.animated = true }
        awaitMoving()
        val view = onFx { view(preview) }

        onFx { box.children.remove(preview) }
        val colors = CopyOnWriteArrayList<String>()
        onFx { view.imageProperty().addListener { _, _, image -> colorOf(image)?.let(colors::add) } }
        WaitForAsyncUtils.sleep(600, TimeUnit.MILLISECONDS)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(emptyList<String>(), colors.toList())
        assertEquals("red", onFx { colorOf(view.image) })

        onFx { box.children.add(0, preview) }
        awaitMoving()
    }

    /** Use case: the preview of a hidden window does not move; shown again it does. */
    @Test
    fun previewOfAHiddenWindowStandsStill() {
        onFx { preview.animated = true }
        awaitMoving()

        onFx { stage.hide() }
        assertStill()

        onFx { stage.show() }
        awaitMoving()
    }

    /** Use case: a preview that is scrolled out of view does not move; scrolled back it does. */
    @Test
    fun previewScrolledOutOfViewStandsStill() {
        onFx { preview.animated = true }
        awaitMoving()

        onFx { scroll.vvalue = 1.0 }
        await { onFx { shownColor(preview) } == "red" }
        assertStill()

        onFx { scroll.vvalue = 0.0 }
        awaitMoving()
    }

    /** Use case: a preview without pictures shows nothing, also while it is animated. */
    @Test
    fun withoutPicturesNothingIsShown() {
        onFx {
            preview.animated = true
            preview.picture = null
        }

        assertNull(onFx { view(preview).image })
    }
}
