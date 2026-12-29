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
import javafx.beans.InvalidationListener
import javafx.collections.FXCollections
import javafx.geometry.Insets
import javafx.geometry.Point2D
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.image.WritableImage
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.paint.Color
import javafx.stage.Stage

/**
 * Demo of [ImageToolPanel]: the panel beside a sample image with the overlay of the active tool. The primary mouse
 * button is forwarded to the active tool in pixels of the image, at every zoom.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageToolPanelDemoApplication : Application() {

    override fun start(stage: Stage) {
        val panel = ImageToolPanel()
        val sample = sample()
        val view = ImageView(sample)
        // Its coordinates are pixels of the image; the zoom scales it as a whole.
        val canvas = Group()
        val result = Label("Drag over the image")

        fun showOverlay() {
            canvas.children.setAll(listOfNotNull(view, panel.activeTool?.overlay))
        }
        panel.activeToolProperty.addListener(InvalidationListener { showOverlay() })
        showOverlay()

        fun point(event: MouseEvent) = Point2D(event.x, event.y)
        canvas.setOnMousePressed { event ->
            if (event.button == MouseButton.PRIMARY) panel.activeTool?.press(view.image, point(event))
        }
        canvas.setOnMouseDragged { event ->
            if (event.button == MouseButton.PRIMARY) panel.activeTool?.drag(view.image, point(event))
        }
        canvas.setOnMouseReleased { event ->
            if (event.button == MouseButton.PRIMARY) {
                panel.activeTool?.release(view.image, point(event))?.let { edit ->
                    view.image = edit.image
                    result.text = "${edit.name}: ${edit.data}"
                }
            }
        }

        val zoom = ComboBox(FXCollections.observableArrayList(50, 100, 200))
        zoom.value = 100
        val factor = zoom.valueProperty().map { it / 100.0 }
        canvas.scaleXProperty().bind(factor)
        canvas.scaleYProperty().bind(factor)

        val reset = Button("Reset image")
        reset.setOnAction {
            view.image = sample
            result.text = "Image reset"
        }

        val groups = Button("Open or close the group")
        groups.setOnAction { panel.expandedGroup = if (panel.expandedGroup == null) "general" else null }

        val controls = HBox(8.0, Label("Zoom %"), zoom, reset, groups, result)
        controls.padding = Insets(8.0)

        stage.title = "ImageToolPanel demo"
        stage.scene = Scene(BorderPane().also {
            it.left = panel
            // The outer group makes the scroll pane see the scaled size.
            it.center = ScrollPane(Group(canvas))
            it.bottom = controls
        }, 900.0, 650.0)
        stage.show()
    }

    private fun sample(): Image {
        val image = WritableImage(SAMPLE_WIDTH, SAMPLE_HEIGHT)
        for (x in 0 until SAMPLE_WIDTH) {
            for (y in 0 until SAMPLE_HEIGHT) {
                val light = if ((x / 40 + y / 40) % 2 == 0) 1.0 else 0.6
                image.pixelWriter.setColor(
                    x,
                    y,
                    Color.color(light * x / SAMPLE_WIDTH, light * y / SAMPLE_HEIGHT, light * 0.7),
                )
            }
        }
        return image
    }

    private companion object {
        const val SAMPLE_WIDTH = 400
        const val SAMPLE_HEIGHT = 300
    }
}
