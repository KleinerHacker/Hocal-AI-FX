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

import javafx.event.Event
import javafx.fxml.FXMLLoader
import javafx.geometry.Bounds
import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Tooltip
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.image.WritableImage
import javafx.scene.input.MouseButton
import javafx.scene.input.ScrollEvent
import javafx.scene.shape.Rectangle
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.TOOLTIP_KEY
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.CropTool
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEdit
import org.pcsoft.app.hocal.app.ui.component.provider.editor.compute
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.io.ByteArrayInputStream
import java.util.ResourceBundle

/**
 * Integration test of the zoomable picture, shown in a real stage and operated with the mouse and the wheel.
 */
@ExtendWith(ApplicationExtension::class)
class ZoomImageViewIT {

    private lateinit var stage: Stage
    private lateinit var view: ZoomImageView

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows the view with a small picture.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        view = ZoomImageView()
        view.image = WritableImage(WIDTH, HEIGHT)
        stage.scene = Scene(view, 400.0, 300.0)
        stage.show()
    }

    /** Use case: a picture smaller than the view is shown at 100 % in its middle. */
    @Test
    fun showsThePictureCentredAt100Percent() {
        layout()

        assertEquals(1.0, view.zoom)
        assertPicture(WIDTH.toDouble(), HEIGHT.toDouble())
        assertCentred()
    }

    /** Use case: a small picture stays in the middle of the view at every zoom. */
    @Test
    fun keepsASmallPictureCentredAtEveryZoom() {
        for (zoom in listOf(0.5, 0.75, 1.0, 1.5, 2.0)) {
            fx { view.zoom = zoom }
            layout()

            assertPicture(WIDTH * zoom, HEIGHT * zoom)
            assertCentred()
        }
    }

    /** Use case: the wheel with Ctrl zooms in steps and stops at 200 % and at 50 %. */
    @Test
    fun zoomsWithCtrlAndWheelInsideTheLimits() {
        layout()

        wheel(STEP, control = true)
        assertEquals(1.1, view.zoom)
        repeat(12) { wheel(STEP, control = true) }
        assertEquals(2.0, view.zoom)

        wheel(-STEP, control = true)
        assertEquals(1.9, view.zoom)
        repeat(20) { wheel(-STEP, control = true) }
        assertEquals(0.5, view.zoom)
    }

    /**
     * Use case: the caller offers the zoom with buttons of its own. Every step size counts from 100 %, so the way back
     * meets 100 % again, and the limits are reached although they are no whole step away.
     */
    @Test
    fun zoomsByTheStepOfTheCaller() {
        assertSteps(0.05, listOf(1.05, 1.1, 1.15), listOf(0.95, 0.9, 0.85))
        assertSteps(0.1, listOf(1.1, 1.2, 1.3), listOf(0.9, 0.8, 0.7))
        assertSteps(0.25, listOf(1.25, 1.5, 1.75, 2.0), listOf(0.75, 0.5))
        assertSteps(0.3, listOf(1.3, 1.6, 1.9, 2.0, 2.0), listOf(0.7, 0.5, 0.5))
        assertSteps(0.5, listOf(1.5, 2.0, 2.0), listOf(0.5, 0.5))

        fx {
            view.zoomStep = 0.3
            view.zoom = 2.0
            view.zoomOut()
        }
        assertEquals(1.9, view.zoom)
        fx { repeat(3) { view.zoomOut() } }
        assertEquals(1.0, view.zoom)
    }

    /** Use case: the wheel zooms by the step of the caller as well. */
    @Test
    fun wheelUsesTheStepOfTheCaller() {
        fx { view.zoomStep = 0.5 }
        layout()

        wheel(STEP, control = true)

        assertEquals(1.5, view.zoom)
    }

    /** Use case: a restored zoom lies between two steps. The next step leads to the neighbouring one, not past it. */
    @Test
    fun aZoomBetweenTwoStepsGoesToTheNextOne() {
        fx {
            view.zoom = 1.25
            view.zoomIn()
        }
        assertEquals(1.3, view.zoom)

        fx {
            view.zoom = 0.75
            view.zoomOut()
        }
        assertEquals(0.7, view.zoom)
    }

    /** Use case: the user goes back to 100 % at once, from a larger as from a smaller zoom. */
    @Test
    fun resetsTheZoom() {
        for (zoom in listOf(2.0, 0.55)) {
            fx {
                view.zoom = zoom
                view.resetZoom()
            }
            layout()

            assertEquals(1.0, view.zoom)
            assertPicture(WIDTH.toDouble(), HEIGHT.toDouble())
        }
    }

    /** Use case: the caller disables its buttons with the states of the view, which follow every change of the zoom. */
    @Test
    fun tellsWhichStepsArePossible() {
        fun disabled() = listOf(view.zoomInDisabledProperty, view.zoomOutDisabledProperty, view.resetZoomDisabledProperty)
            .map { it.get() }

        assertEquals(listOf(false, false, true), disabled())
        fx { view.zoom = 2.0 }
        assertEquals(listOf(true, false, false), disabled())
        fx { view.zoom = 0.5 }
        assertEquals(listOf(false, true, false), disabled())
        fx { view.zoomIn() }
        assertEquals(listOf(false, false, false), disabled())
    }

    /** Use case: the wheel alone scrolls a large picture and leaves the zoom as it is. */
    @Test
    fun scrollsWithTheWheelAlone() {
        fx { view.image = WritableImage(800, 600) }
        layout()
        val before = view.vvalue

        wheel(-STEP, control = false)

        assertEquals(1.0, view.zoom)
        assertTrue(view.vvalue > before, "The view did not scroll")
    }

    /** Use case: a zoom written from outside, a saved one for instance, is limited to the range of the view. */
    @Test
    fun limitsAZoomWrittenFromOutside() {
        fx { view.zoomProperty.set(5.0) }
        assertEquals(2.0, view.zoom)

        fx { view.zoom = 0.1 }
        assertEquals(0.5, view.zoom)
    }

    /**
     * Use case: a gesture of the primary button reaches the interaction in pixels of the picture, also after zooming
     * and also when it ends outside of the picture.
     *
     * @param robot the robot that moves the mouse
     */
    @Test
    fun handsGesturesOnInPixelsOfThePicture(robot: FxRobot) {
        val recorder = Recorder()
        fx {
            view.interaction = recorder
            view.zoom = 2.0
        }
        layout()

        drag(robot, Point2D(10.0, 20.0), Point2D(-10.0, 30.0))

        assertEquals("press" to Point2D(10.0, 20.0), recorder.events.first().rounded())
        assertEquals("release" to Point2D(-10.0, 30.0), recorder.events.last().rounded())
        assertTrue(recorder.events.any { it.first == "drag" })
    }

    /**
     * Use case: the other mouse buttons are not handed to the interaction.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun handsOnlyThePrimaryButtonOn(robot: FxRobot) {
        val recorder = Recorder()
        fx { view.interaction = recorder }
        layout()

        robot.clickOn(picture(), MouseButton.SECONDARY)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(emptyList<Pair<String, Point2D>>(), recorder.events)
    }

    /**
     * Use case: dragging with the crop tool cuts the same pixels at 50 % and at 200 % zoom.
     *
     * @param robot the robot that drags
     */
    @Test
    fun cutsTheSamePixelsAtEveryZoom(robot: FxRobot) {
        for (zoom in listOf(0.5, 2.0)) {
            val edits = mutableListOf<ImageEdit>()
            fx {
                view.interaction = CropInteraction(CropTool(bundle), edits)
                view.zoom = zoom
            }
            layout()

            drag(robot, Point2D(20.0, 10.0), Point2D(120.0, 70.0))

            assertEquals(CropEntryData(20, 10, 100, 60), edits.single().data, "Zoom $zoom")
        }
    }

    /**
     * Use case: the overlay of an interaction covers the same part of the picture at every zoom, and it goes away with
     * its interaction.
     */
    @Test
    fun laysTheOverlayOnThePicture() {
        val recorder = Recorder(Rectangle(WIDTH.toDouble(), HEIGHT.toDouble()))
        fx { view.interaction = recorder }

        for (zoom in listOf(0.5, 1.0, 2.0)) {
            fx { view.zoom = zoom }
            layout()
            assertSameArea(bounds(node("#imgImage")), bounds(recorder.overlay!!))
        }

        fx { view.interaction = null }
        assertEquals(null, recorder.overlay!!.parent)
    }

    /**
     * Use case: a picture that cannot be loaded shows the icon "content cannot be displayed" with its tooltip and takes
     * no gestures; a good picture replaces the icon.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun showsAnIconForABrokenPicture(robot: FxRobot) {
        val recorder = Recorder()
        fx {
            view.interaction = recorder
            view.image = Image(ByteArrayInputStream(byteArrayOf(1, 2, 3)))
        }
        layout()

        val icon = node("#imgUnsupported")
        assertTrue(icon.isVisible)
        assertEquals(bundle.getString("component.mediaPreview.unsupported"), (icon.properties[TOOLTIP_KEY] as Tooltip).text)
        robot.clickOn(icon)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(emptyList<Pair<String, Point2D>>(), recorder.events)

        fx { view.image = WritableImage(WIDTH, HEIGHT) }
        layout()
        assertFalse(icon.isVisible)
        assertPicture(WIDTH.toDouble(), HEIGHT.toDouble())
    }

    /** Use case: an FXML file of a caller declares the view without arguments; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.ZoomImageView?>
            <ZoomImageView xmlns:fx="http://javafx.com/fxml" fx:id="pnlImageView"/>
        """.trimIndent()
        lateinit var loaded: ZoomImageView
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("pnlImageView", loaded.id)
        assertEquals(1.0, loaded.zoom)
    }

    // Zooms from 100 % once per expected value, first in and then out.
    private fun assertSteps(step: Double, larger: List<Double>, smaller: List<Double>) {
        fun zoomed(count: Int, action: () -> Unit): List<Double> {
            val values = mutableListOf<Double>()
            fx {
                view.zoomStep = step
                view.resetZoom()
                repeat(count) {
                    action()
                    values.add(view.zoom)
                }
            }
            return values
        }
        assertEquals(larger, zoomed(larger.size) { view.zoomIn() }, "In by $step")
        assertEquals(smaller, zoomed(smaller.size) { view.zoomOut() }, "Out by $step")
    }

    private fun layout() {
        fx {
            view.applyCss()
            view.layout()
        }
    }

    private fun node(query: String): Node = view.lookup(query)

    private fun picture(): Node = node("#imgImage")

    private fun bounds(node: Node): Bounds = node.localToScene(node.boundsInLocal)

    private fun assertPicture(width: Double, height: Double) {
        val shown = bounds(picture())
        assertTrue(picture() is ImageView)
        assertEquals(width, shown.width, DELTA)
        assertEquals(height, shown.height, DELTA)
    }

    private fun assertCentred() {
        val shown = bounds(picture())
        assertEquals(view.scene.width / 2, shown.centerX, DELTA)
        assertEquals(view.scene.height / 2, shown.centerY, DELTA)
    }

    private fun assertSameArea(expected: Bounds, actual: Bounds) {
        assertEquals(expected.minX, actual.minX, DELTA)
        assertEquals(expected.minY, actual.minY, DELTA)
        assertEquals(expected.width, actual.width, DELTA)
        assertEquals(expected.height, actual.height, DELTA)
    }

    /** Sends one notch of the wheel to the picture. */
    private fun wheel(deltaY: Double, control: Boolean) {
        fx {
            val event = ScrollEvent(
                ScrollEvent.SCROLL, 200.0, 150.0, 200.0, 150.0, false, control, false, false, false, false,
                0.0, deltaY, 0.0, deltaY, ScrollEvent.HorizontalTextScrollUnits.NONE, 0.0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0.0, 0, null,
            )
            Event.fireEvent(picture(), event)
        }
    }

    /**
     * Drags with the primary button between two pixels of the picture; their places on the screen follow from the place
     * of the picture and the zoom.
     */
    private fun drag(robot: FxRobot, from: Point2D, to: Point2D) {
        val shown = picture().localToScreen(picture().boundsInLocal)
        fun place(pixel: Point2D) = Point2D(shown.minX + pixel.x * view.zoom, shown.minY + pixel.y * view.zoom)
        robot.moveTo(place(from)).press(MouseButton.PRIMARY).moveTo(place(to)).release(MouseButton.PRIMARY)
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun Pair<String, Point2D>.rounded(): Pair<String, Point2D> =
        first to Point2D(Math.round(second.x).toDouble(), Math.round(second.y).toDouble())

    /** An interaction that writes down what reaches it. */
    private class Recorder(override val overlay: Node? = null) : ImageInteraction {
        val events = mutableListOf<Pair<String, Point2D>>()

        override fun press(image: Image, point: Point2D) {
            events.add("press" to point)
        }

        override fun drag(image: Image, point: Point2D) {
            events.add("drag" to point)
        }

        override fun release(image: Image, point: Point2D) {
            events.add("release" to point)
        }
    }

    /** The crop tool joined to the view, as a window does it; the edits are collected. */
    private class CropInteraction(private val tool: CropTool, private val edits: MutableList<ImageEdit>) :
        ImageInteraction {
        override val overlay: Node = tool.overlay

        override fun press(image: Image, point: Point2D) = tool.press(image, point)

        override fun drag(image: Image, point: Point2D) = tool.drag(image, point)

        override fun release(image: Image, point: Point2D) {
            tool.release(image, point)?.let { edits.add(it.compute(image)) }
        }
    }

    private companion object {
        const val WIDTH = 160
        const val HEIGHT = 100
        const val STEP = 40.0
        const val DELTA = 1.0
    }
}
