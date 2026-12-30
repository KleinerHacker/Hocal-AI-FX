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

import javafx.application.Application
import javafx.geometry.Insets
import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.Slider
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool
import java.io.ByteArrayInputStream

/**
 * Demo of [ZoomImageView]: pictures of different sizes, a broken one and none, with the crop tool to be switched on.
 * Buttons zoom like the wheel does, a slider sets how far one step goes. Below the view the zoom and what the crop tool did are written.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ZoomImageViewDemoApplication : Application() {

    override fun start(stage: Stage) {
        val view = ZoomImageView()
        val zoom = Label()
        zoom.textProperty().bind(view.zoomProperty.map { "Zoom ${(it.toDouble() * 100).toInt()} %" })
        val result = Label("Ctrl + wheel zooms")

        val small = sample(SMALL_WIDTH, SMALL_HEIGHT)
        val large = sample(LARGE_WIDTH, LARGE_HEIGHT)
        view.image = small

        val tool = ImageTool.standard().first()
        val crop = CheckBox("Crop")
        crop.setOnAction {
            view.interaction = if (!crop.isSelected) {
                null
            } else {
                object : ImageInteraction {
                    override val overlay: Node? = tool.overlay
                    override fun press(image: Image, point: Point2D) = tool.press(image, point)
                    override fun drag(image: Image, point: Point2D) = tool.drag(image, point)
                    override fun release(image: Image, point: Point2D) {
                        val edit = tool.release(image, point) ?: return
                        view.image = edit.image
                        result.text = "${edit.name}: ${edit.data}"
                    }
                }
            }
        }

        val images = HBox(
            8.0,
            button("Small picture") { view.image = small },
            button("Large picture") { view.image = large },
            button("Broken picture") { view.image = Image(ByteArrayInputStream(byteArrayOf(1, 2, 3))) },
            button("No picture") { view.image = null },
        )
        val zoomIn = button("Zoom in") { view.zoomIn() }
        zoomIn.disableProperty().bind(view.zoomInDisabledProperty)
        val zoomOut = button("Zoom out") { view.zoomOut() }
        zoomOut.disableProperty().bind(view.zoomOutDisabledProperty)
        val reset = button("Reset zoom") { view.resetZoom() }
        reset.disableProperty().bind(view.resetZoomDisabledProperty)
        val step = Slider(5.0, 50.0, view.zoomStep * 100).apply {
            majorTickUnit = 5.0
            minorTickCount = 0
            isSnapToTicks = true
            isShowTickMarks = true
        }
        view.zoomStepProperty.bind(step.valueProperty().divide(100.0))
        val stepText = Label()
        stepText.textProperty().bind(step.valueProperty().map { "Step ${it.toInt()} %" })
        val zooming = HBox(8.0, zoomIn, zoomOut, reset, step, stepText, zoom)
        val state = HBox(8.0, crop, result)
        val controls = VBox(8.0, images, zooming, state)
        controls.padding = Insets(8.0)

        stage.title = "ZoomImageView demo"
        stage.scene = Scene(BorderPane().also {
            it.center = view
            it.bottom = controls
        }, 800.0, 600.0)
        stage.show()
    }

    private fun button(text: String, action: () -> Unit): Button = Button(text).also { it.setOnAction { action() } }

    private fun sample(width: Int, height: Int): Image {
        val image = WritableImage(width, height)
        for (x in 0 until width) {
            for (y in 0 until height) {
                val light = if ((x / 40 + y / 40) % 2 == 0) 1.0 else 0.6
                image.pixelWriter.setColor(x, y, Color.color(light * x / width, light * y / height, light * 0.7))
            }
        }
        return image
    }

    private companion object {
        const val SMALL_WIDTH = 320
        const val SMALL_HEIGHT = 240
        const val LARGE_WIDTH = 1600
        const val LARGE_HEIGHT = 1200
    }
}
