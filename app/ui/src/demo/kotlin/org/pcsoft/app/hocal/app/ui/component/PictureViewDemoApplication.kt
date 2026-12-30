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
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit

/**
 * Demo of [PictureView]: buttons exchange the picture and a box changes the fit; the window can be resized to see the
 * picture follow its space.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class PictureViewDemoApplication : Application() {

    override fun start(stage: Stage) {
        val view = PictureView()
        view.image = picture(400, 200)

        val contain = CheckBox("Show the whole picture")
        view.fitProperty.bind(contain.selectedProperty().map { if (it) PreviewFit.CONTAIN else PreviewFit.COVER })

        val controls = VBox(
            8.0,
            button("Landscape picture") { view.image = picture(400, 200) },
            button("Portrait picture") { view.image = picture(200, 400) },
            button("No picture") { view.image = null },
            contain,
        )
        controls.padding = Insets(8.0)

        stage.title = "PictureView demo"
        stage.scene = Scene(BorderPane(view).also { it.bottom = controls }, 420.0, 520.0)
        stage.show()
    }

    // Stripes and a frame, so that it is visible which part of the picture is shown.
    private fun picture(width: Int, height: Int): Image = WritableImage(width, height).also { image ->
        for (x in 0 until width) {
            for (y in 0 until height) {
                val frame = x < 8 || y < 8 || x >= width - 8 || y >= height - 8
                val color = if (frame) Color.BLACK else if ((x / 40) % 2 == 0) Color.STEELBLUE else Color.ORANGE
                image.pixelWriter.setColor(x, y, color)
            }
        }
    }

    private fun button(text: String, action: () -> Unit): Button = Button(text).also { it.setOnAction { action() } }
}
