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

import javafx.application.Application
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.scene.layout.HBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter

/**
 * Demo of the [ImageFilterWindow]: a small stage with one button per filter, which opens the real window over it for a
 * drawn sample picture. "Apply" only closes the window, because there is no medium to change.
 */
class ImageFilterWindowDemoApplication : Application() {
    /** Shows the stage with the buttons. */
    override fun start(stage: Stage) {
        val picture = picture()
        val buttons = ImageFilter.standard().map { filter ->
            Button(filter.id).apply {
                setOnAction {
                    ImageFilterWindow().also {
                        it.initOwner(stage)
                        it.filter = filter
                        it.image = picture
                        it.show()
                    }
                }
            }
        }
        stage.title = "Image filter window"
        stage.scene = Scene(HBox(8.0, *buttons.toTypedArray()).apply { padding = Insets(16.0) }, 800.0, 600.0)
        stage.show()
    }

    // A colour gradient, so that a threshold has something to decide.
    private fun picture(): Image = WritableImage(WIDTH, HEIGHT).also {
        for (x in 0 until WIDTH) for (y in 0 until HEIGHT) {
            val red = 255 * x / WIDTH
            val green = 255 * y / HEIGHT
            it.pixelWriter.setArgb(x, y, (0xFF shl 24) or (red shl 16) or (green shl 8) or (255 - red))
        }
    }

    private companion object {
        const val WIDTH = 640
        const val HEIGHT = 480
    }
}
