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
import javafx.scene.control.Label
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.fx.model.ProjectManager
import java.awt.Color
import java.awt.GradientPaint
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * Demo of [EntryThumbnail]: buttons import pictures into an empty project and show their version, so the thumbnail is
 * created while it is on screen; a large picture takes long enough to see the indicator.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class EntryThumbnailDemoApplication : Application() {
    private lateinit var directory: Path

    override fun start(stage: Stage) {
        directory = Files.createTempDirectory("hocal-thumbnail-demo")
        val thumbnail = EntryThumbnail()
        thumbnail.setPrefSize(264.0, 284.0)
        thumbnail.setMaxSize(264.0, 284.0)
        val state = Label()

        val visible = CheckBox("Thumbnail visible")
        visible.isSelected = true
        thumbnail.visibleProperty().bind(visible.selectedProperty())

        val controls = VBox(
            8.0,
            button("Import a large picture") { import(picture("large.png", 6000, 4000), thumbnail, state) },
            button("Import a small picture") { import(picture("small.png", 64, 48), thumbnail, state) },
            button("Import a picture that cannot be decoded") { import(broken(), thumbnail, state) },
            button("Show no version") { thumbnail.entry = null },
            button("Smaller indicator") { thumbnail.indicatorSize = 24.0 },
            visible,
            state,
        )
        controls.padding = Insets(8.0)

        stage.title = "EntryThumbnail demo"
        stage.scene = Scene(BorderPane(thumbnail).also { it.bottom = controls }, 360.0, 580.0)
        stage.show()
    }

    override fun stop() {
        // While an import runs the project cannot be replaced; its files are removed with the process anyway.
        if (!ProjectManager.isBusy) ProjectManager.reset()
        directory.toFile().deleteRecursively()
    }

    private fun import(file: Path, thumbnail: EntryThumbnail, state: Label) {
        if (ProjectManager.isBusy) return
        ProjectManager.import(ProjectManager.projectProperty, listOf(file)) { result ->
            result.onFailure { state.text = it.message }
            result.onSuccess { thumbnail.entry = ProjectManager.projectProperty.mediaModels.last().historyModels.last() }
        }
    }

    private fun picture(name: String, width: Int, height: Int): Path {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        graphics.paint = GradientPaint(0f, 0f, Color(40, 90, 180), width.toFloat(), height.toFloat(), Color(240, 120, 60))
        graphics.fillRect(0, 0, width, height)
        graphics.dispose()
        val file = directory.resolve(name)
        check(ImageIO.write(image, "png", file.toFile())) { "No writer for $file" }
        return file
    }

    private fun broken(): Path =
        Files.write(directory.resolve("broken.png"), Files.readAllBytes(picture("whole.png", 64, 48)).copyOf(40))

    private fun button(text: String, action: () -> Unit): Button = Button(text).also { it.setOnAction { action() } }
}
