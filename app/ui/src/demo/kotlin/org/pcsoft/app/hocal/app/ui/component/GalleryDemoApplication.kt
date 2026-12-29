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

import javafx.event.EventHandler
import javafx.application.Application
import javafx.beans.binding.Bindings
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.Separator
import javafx.scene.control.Slider
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.time.Instant
import java.util.*

/**
 * Demo of [Gallery]: the gallery in the middle and buttons on the right that switch the bound container and change
 * its media in every way the component has to follow, and two sliders for the size and the zoom of the tiles.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class GalleryDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private var counter = 0L

    private val project = ProjectProperty(
        Project(
            ProjectInfo(stamp, stamp),
            mutableListOf(
                ProjectFolder(
                    UUID(0L, ++counter), "Folder With Media",
                    mutableListOf(ProjectFolder(UUID(0L, ++counter), "Nested", mutableListOf(), mutableListOf(medium("Nested Picture", "png")))),
                    mutableListOf(medium("Folder Picture", "png"), medium("Folder Video", "mp4")),
                ),
                ProjectFolder(UUID(0L, ++counter), "Empty Folder", mutableListOf(), mutableListOf()),
            ),
            mutableListOf(medium("Picture", "png"), medium("Photo", "jpg"), medium("Video", "mp4"), medium("Empty")),
        ),
    )

    private val gallery = Gallery()
    private val current = Label()
    private val selected = Label()
    private val visible = CheckBox("Gallery visible (off: the gallery releases the model)")

    private val tileScale = Slider(0.75, 1.25, 1.0)
    private val hoverZoom = Slider(1.0, 1.5, 1.25)

    override fun start(stage: Stage) {
        gallery.tileScaleProperty.bind(tileScale.valueProperty())
        gallery.hoverZoomProperty.bind(hoverZoom.valueProperty())
        val moveDisabled = CheckBox("Moving is forbidden (no dragging)")
        gallery.moveDisabledProperty.bind(moveDisabled.selectedProperty())
        val importDisabled = CheckBox("Import is locked (no files from outside)")
        gallery.importDisabledProperty.bind(importDisabled.selectedProperty())
        val dropped = Label("Drag image files onto the gallery")
        gallery.onDropFiles = EventHandler { event -> dropped.text = "Dropped: " + event.files.joinToString { it.fileName.toString() } }
        gallery.onDragOut = EventHandler { event -> dropped.text = "Dragged: " + event.media.joinToString { it.name ?: "?" } }
        val activated = Label("Double click the tile of an image")
        gallery.onActivate = EventHandler { event -> activated.text = "Activated: " + (event.medium.name ?: "?") }
        visible.isSelected = true
        gallery.visibleProperty().bind(visible.selectedProperty())
        bind(project, "project root")
        // The selection is written by the user with the mouse; the buttons write it from outside, like the main window does.
        selected.textProperty().bind(
            Bindings.createStringBinding(
                { "Selected: " + gallery.selectedMediaProperty.joinToString { it.name ?: "?" }.ifEmpty { "none" } },
                gallery.selectedMediaProperty,
            ),
        )

        val controls = VBox(
            8.0,
            current,
            selected,
            Separator(),
            button("Bind the project root") { bind(project, "project root") },
            button("Bind the folder with media") { bind(project.folderModels[0], "folder with media") },
            button("Bind the empty folder") { bind(project.folderModels[1], "empty folder") },
            button("Bind no container") { bind(null, "none") },
            Separator(),
            button("Add a medium") { container()?.let { it.media = it.media + medium("Added " + ++counter, "png") } },
            button("Add a medium 'mp4'") { container()?.let { it.media = it.media + medium("Added video " + ++counter, "mp4") } },
            button("Add a medium with long name") {
                container()?.let { it.media = it.media + medium("A very long medium name that never fits into one tile " + ++counter, "png") }
            },
            button("Add 20 media (scrolling)") {
                container()?.let { c -> c.media = c.media + (1..20).map { medium("Bulk " + ++counter, if (it % 3 == 0) "mp4" else "png") } }
            },
            button("Remove the last medium") { container()?.let { it.media = it.media.dropLast(1) } },
            button("Rename the first medium") { container()?.mediaModels?.firstOrNull()?.name = "Renamed " + ++counter },
            button("Replace the first medium") {
                container()?.let { it.media = listOf(medium("Replaced " + ++counter, "png")) + it.media.drop(1) }
            },
            button("Rename past the model, then refresh()") {
                container()?.mediaModels?.firstOrNull()?.let {
                    project.pojoOf(it)?.name = "Past model " + ++counter
                    it.refresh()
                }
            },
            Separator(),
            button("Select all") { container()?.let { gallery.selectedMediaProperty.setAll(it.mediaModels.toList()) } },
            button("Select none") { gallery.selectedMediaProperty.clear() },
            button("Invert the selection") {
                container()?.let { c -> gallery.selectedMediaProperty.setAll(c.mediaModels.filter { it !in gallery.selectedMediaProperty }) }
            },
            Separator(),
            Label("Tile scale"),
            tileScale,
            Label("Hover zoom"),
            hoverZoom,
            Separator(),
            moveDisabled,
            importDisabled,
            dropped,
            activated,
            visible,
        )
        controls.padding = Insets(12.0)

        stage.title = "Gallery demo"
        stage.scene = Scene(BorderPane().also {
            it.center = gallery
            it.right = controls
        }, 960.0, 720.0)
        stage.show()
    }

    private fun container(): ProjectContainerModel? = gallery.folderProperty.get()

    private fun bind(container: ProjectContainerModel?, text: String) {
        gallery.folderProperty.set(container)
        current.text = "Bound: $text"
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }

    private fun medium(name: String, vararg extensions: String): ProjectMedia =
        ProjectMedia(UUID(0L, ++counter), name, extensions.map { HistoryEntry(UUID(0L, ++counter), it, stamp) }.toMutableList())
}
