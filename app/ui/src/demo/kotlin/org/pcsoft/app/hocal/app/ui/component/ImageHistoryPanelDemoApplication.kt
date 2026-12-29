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
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.time.Instant
import java.util.UUID

/**
 * Demo of [ImageHistoryPanel]: the history of a sample picture with buttons that add and rename versions, also past the
 * model. Below the panel the selected version is written.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageHistoryPanelDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private var counter = 0L

    private val project = ProjectProperty(
        Project(
            ProjectInfo(stamp, stamp),
            mutableListOf(),
            mutableListOf(ProjectMedia(UUID(1L, 0L), "Picture", mutableListOf(entry(OriginalEntryData)))),
        ),
    )

    override fun start(stage: Stage) {
        val medium = project.mediaModels[0]
        val panel = ImageHistoryPanel()
        panel.media = medium

        val selected = Label()
        selected.textProperty().bind(panel.selectedEntryProperty.map { "Selected: ${it?.id}" }.orElse("No selection"))
        val visible = CheckBox("Panel visible (off: the panel releases the medium)")
        visible.isSelected = true
        panel.visibleProperty().bind(visible.selectedProperty())

        val controls = VBox(
            8.0,
            selected,
            button("Add a filtered version") {
                medium.historyProperty.add(entry(FilterEntryData("negative"), "Negative"))
            },
            button("Add a cropped version without a name") {
                medium.historyProperty.add(entry(CropEntryData(0, 0, 10, 10)))
            },
            button("Rename the newest version") { medium.historyModels.last().name = "Renamed" },
            button("Rename the original past the model, then refresh()") {
                project.pojoOf(medium)!!.history.first().name = "Written past the model"
                medium.refresh()
            },
            visible,
        )
        controls.padding = Insets(8.0)

        stage.title = "ImageHistoryPanel demo"
        stage.scene = Scene(BorderPane().also {
            it.center = panel
            it.bottom = controls
        }, 420.0, 600.0)
        stage.show()
    }

    private fun button(text: String, action: () -> Unit): Button = Button(text).also { it.setOnAction { action() } }

    private fun entry(data: HistoryEntryData, name: String = ""): HistoryEntry =
        HistoryEntry(UUID(2L, ++counter), "png", stamp, data, name)
}
