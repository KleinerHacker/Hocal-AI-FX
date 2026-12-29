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
import javafx.event.EventHandler
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.image.WritableImage
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.paint.Color
import javafx.stage.Stage

/**
 * Demo of [ImageFilterPanel]: the panel beside a sample picture. An applied filter replaces the shown picture, and the
 * reported name and data are written below it.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageFilterPanelDemoApplication : Application() {

    override fun start(stage: Stage) {
        val panel = ImageFilterPanel()
        val sample = sample()
        val view = ImageView()
        val result = Label("Choose a filter")

        // The picture can be taken away, which disables "Apply".
        val hasImage = CheckBox("Image")
        hasImage.isSelected = true
        var current = sample
        fun showImage() {
            val image = current.takeIf { hasImage.isSelected }
            view.image = image
            panel.image = image
        }
        hasImage.setOnAction { showImage() }
        panel.onApply = EventHandler { event ->
            current = event.edit.image
            showImage()
            result.text = "${event.edit.name}: ${event.edit.data}"
        }
        showImage()

        val reset = Button("Reset image")
        reset.setOnAction {
            current = sample
            showImage()
            result.text = "Image reset"
        }

        val groups = Button("Open or close the group")
        groups.setOnAction { panel.expandedGroup = if (panel.expandedGroup == null) "general" else null }

        val controls = HBox(8.0, hasImage, reset, groups, result)
        controls.padding = Insets(8.0)

        stage.title = "ImageFilterPanel demo"
        stage.scene = Scene(BorderPane().also {
            it.left = panel
            it.center = ScrollPane(view)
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
