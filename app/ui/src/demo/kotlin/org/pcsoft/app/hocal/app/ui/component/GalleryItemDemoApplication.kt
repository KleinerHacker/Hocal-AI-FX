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
import javafx.geometry.Pos
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Separator
import javafx.scene.layout.BorderPane
import javafx.scene.layout.StackPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.time.Instant
import java.util.*

/**
 * Demo of [GalleryItem]: one item the size of a tile in the middle and buttons on the right that change the medium
 * in every way the component has to follow.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class GalleryItemDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private var counter = 0L

    private val project = ProjectProperty(
        Project(
            ProjectInfo("Demo Project", stamp, stamp),
            mutableListOf(),
            mutableListOf(
                medium("Picture", "png"),
                medium("Video", "mp4"),
                medium("Empty"),
                medium("A very long medium name that never fits into one single tile of the gallery wall", "jpg"),
            ),
        ),
    )

    private val item = GalleryItem().also { it.setPrefSize(132.0, 142.0); it.setMinSize(132.0, 142.0); it.setMaxSize(132.0, 142.0) }
    private val visible = CheckBox("Item visible")

    override fun start(stage: Stage) {
        visible.isSelected = true
        item.visibleProperty().bind(visible.selectedProperty())
        item.mediaProperty().set(project.mediaModels[0])

        val controls = VBox(
            8.0,
            *project.mediaModels.map { model -> button("Choose '${model.name}'") { item.mediaProperty().set(model) } }
                .toTypedArray<Node>(),
            Separator(),
            button("Rename the medium") { item.mediaProperty().get()?.let { it.name = "Renamed " + ++counter } },
            button("Rename past the model, then refresh()") {
                item.mediaProperty().get()?.let {
                    project.pojoOf(it)?.name = "Past model " + ++counter
                    it.refresh()
                }
            },
            button("Set no medium") { item.mediaProperty().set(null) },
            Separator(),
            visible,
        )
        controls.padding = Insets(12.0)

        stage.title = "GalleryItem demo"
        stage.scene = Scene(BorderPane().also {
            it.center = StackPane(item).also { p -> p.alignment = Pos.CENTER }
            it.right = controls
        }, 640.0, 420.0)
        stage.show()
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }

    private fun medium(name: String, vararg extensions: String): ProjectMedia =
        ProjectMedia(UUID(0L, ++counter), name, extensions.map { HistoryEntry(UUID(0L, ++counter), it, stamp) }.toMutableList())
}
