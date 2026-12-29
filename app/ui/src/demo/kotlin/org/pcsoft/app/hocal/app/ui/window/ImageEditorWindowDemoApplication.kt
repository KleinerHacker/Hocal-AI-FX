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

package org.pcsoft.app.hocal.app.ui.window

import javafx.application.Application
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.awt.Color
import java.awt.GradientPaint
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * Shows the [ImageEditorWindow] without the main window, for one drawn picture: opening it, renaming its medium and
 * saving the project, which locks editing for a moment.
 */
class ImageEditorWindowDemoApplication : Application() {
    private lateinit var folder: Path
    private lateinit var medium: ProjectMediaModel
    private var renames = 0

    override fun start(stage: Stage) {
        folder = Files.createTempDirectory("hocal-editor-demo")
        AppSettings.load(folder.resolve("settings.yaml"))
        ProjectManager.reset()
        ProjectManager.import(ProjectManager.projectProperty, listOf(picture())) {
            it.getOrThrow()
            medium = ProjectManager.projectProperty.mediaModels[0]
            open(stage)
        }

        val controls = VBox(
            8.0,
            button("Open an editor window") { open(stage) },
            button("Rename the medium") {
                renames++
                ProjectManager.renameMedia(medium, "Evening $renames")
            },
            button("Save the project") { ProjectManager.save(folder.resolve("demo.hai")) },
            Label("Project folder: $folder").also { it.isWrapText = true },
        )
        controls.padding = Insets(12.0)
        stage.title = "ImageEditorWindow demo"
        stage.scene = Scene(controls, 360.0, 200.0)
        stage.show()
    }

    private fun open(owner: Stage) {
        // A status file of the demo, so that it does not change that of the user.
        val window = ImageEditorWindow(folder.resolve("status.yaml"))
        window.media = medium
        window.centerOver(owner)
        window.show()
    }

    private fun picture(): Path {
        val image = BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply {
            paint = GradientPaint(0f, 0f, Color.ORANGE, 0f, 480f, Color.BLUE)
            fillRect(0, 0, 640, 480)
            color = Color.YELLOW
            fillOval(260, 160, 120, 120)
            dispose()
        }
        val file = folder.resolve("Sunset.png")
        check(ImageIO.write(image, "png", file.toFile()))
        return file
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
