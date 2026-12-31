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

package org.pcsoft.app.hocal.app.ui.window

import javafx.scene.control.Label
import javafx.scene.control.ProgressBar
import javafx.scene.control.ProgressIndicator
import javafx.scene.effect.DropShadow
import javafx.scene.image.ImageView
import javafx.scene.layout.Pane
import javafx.scene.paint.Color
import javafx.scene.shape.Ellipse
import javafx.stage.Modality
import javafx.stage.Screen
import javafx.stage.Stage
import javafx.stage.StageStyle
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.text.NumberFormat
import java.util.concurrent.TimeUnit

/**
 * Integration test of the splash: its transparent window, the picture with its shadow, the ring, the status and the fade
 * out.
 */
@ExtendWith(ApplicationExtension::class)
class SplashWindowIT {
    private lateinit var window: SplashWindow

    /**
     * Shows the splash.
     *
     * @param stage the stage the test framework provides; unused, because the splash is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        window = SplashWindow()
        window.show()
    }

    /** Closes the splash. */
    @AfterEach
    fun closeWindow() {
        fx { window.hide() }
    }

    private fun ring() = window.scene.lookup("#elpRing") as Ellipse

    /** Waits until the dots have moved, which they only do while the animation runs. */
    private fun assertRingTurns() {
        val before = ring().strokeDashOffset
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { ring().strokeDashOffset != before }
    }

    /** Waits for some frames and checks that the dots did not move. */
    private fun assertRingStands(ring: Ellipse) {
        val before = ring.strokeDashOffset
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
        assertEquals(before, ring.strokeDashOffset)
    }

    /** Use case: only the picture is seen: no frame, a transparent background, on top and in the middle of the screen. */
    @Test
    fun windowHasNoFrameAndIsCentered() {
        assertEquals(StageStyle.TRANSPARENT, window.style)
        assertEquals(Color.TRANSPARENT, window.scene.fill)
        assertEquals(Modality.NONE, window.modality)
        assertTrue(window.isAlwaysOnTop)
        assertEquals("Hocal AI", window.title)
        assertFalse(window.icons.isEmpty())
        val screen = Screen.getPrimary().visualBounds
        assertEquals(screen.minX + (screen.width - window.width) / 2, window.x, 1.0)
        assertEquals(screen.minY + (screen.height - window.height) / 2, window.y, 1.0)
    }

    /** Use case: the picture of the application is shown with a drop shadow. */
    @Test
    fun pictureHasADropShadow() {
        val picture = window.scene.lookup("#imgSplash") as ImageView

        assertNotNull(picture.image)
        assertFalse(picture.image.isError)
        assertEquals(360.0, picture.fitWidth)
        assertTrue(picture.effect is DropShadow)
    }

    /**
     * Use case: the dotted circle in the ear turns as long as the splash is on screen, and stops when it is hidden,
     * taken out of the scene or closed.
     */
    @Test
    fun ringTurnsWhileTheSplashIsOnScreen() {
        val root = window.scene.root as Pane
        val ring = ring()
        assertRingTurns()

        fx { root.isVisible = false }
        assertRingStands(ring)
        fx { root.isVisible = true }
        assertRingTurns()

        fx { window.scene.root = Pane() }
        assertRingStands(ring)
        fx { window.scene.root = root }
        assertRingTurns()

        fx { window.hide() }
        assertRingStands(ring)
    }

    /**
     * Use case: the splash shows what the start is doing. Without a progress its bar runs without telling how far and
     * there is no percentage; with one, bar and percentage follow it, forwards and back.
     */
    @Test
    fun statusFollowsItsProperties() {
        val message = window.scene.lookup("#lblMessage") as Label
        val percent = window.scene.lookup("#lblPercent") as Label
        val bar = window.scene.lookup("#prgStartup") as ProgressBar
        val format = NumberFormat.getPercentInstance()
        assertTrue(bar.isIndeterminate)
        assertEquals("", percent.text)

        fx {
            window.messageProperty.set("Loading settings...")
            window.progressProperty.set(0.5)
        }

        assertEquals("Loading settings...", message.text)
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { bar.progress == 0.5 }
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(format.format(0.5), percent.text)

        fx { window.progressProperty.set(0.25) }

        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { bar.progress == 0.25 }
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(format.format(0.25), percent.text)

        fx { window.progressProperty.set(ProgressIndicator.INDETERMINATE_PROGRESS) }

        assertTrue(bar.isIndeterminate)
        assertEquals("", percent.text)
    }

    /** Use case: the start is over, the splash fades out and closes. */
    @Test
    fun fadeOutClosesTheWindow() {
        fx { window.fadeOut() }

        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { !window.isShowing }
        assertEquals(0.0, window.scene.root.opacity)
    }
}
