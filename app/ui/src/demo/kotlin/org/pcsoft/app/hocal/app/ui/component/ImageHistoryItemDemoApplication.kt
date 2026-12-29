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
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.util.Duration
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.resources.AppClock
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import java.time.Duration as TimeSpan

/**
 * Demo of [ImageHistoryItem]: one version with buttons that rename it, also past the model, and move the time it was
 * created. The clock stands still until it is moved; the item notices that at its interval. The tooltip of the age names
 * the exact time.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageHistoryItemDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")

    private val project = ProjectProperty(
        Project(
            ProjectInfo(stamp, stamp),
            mutableListOf(),
            mutableListOf(
                ProjectMedia(
                    UUID(1L, 0L),
                    "Picture",
                    mutableListOf(HistoryEntry(UUID(2L, 1L), "png", stamp, OriginalEntryData)),
                ),
            ),
        ),
    )

    override fun start(stage: Stage) {
        AppClock.clock = Clock.fixed(stamp, ZoneOffset.UTC)
        val medium = project.mediaModels[0]
        val entry = medium.historyModels[0]
        val item = ImageHistoryItem()
        item.entry = entry

        val fast = CheckBox("Refresh every 2 seconds (off: every 30)")
        fast.selectedProperty().addListener { _, _, on -> item.refreshInterval = Duration.seconds(if (on) 2.0 else 30.0) }
        val visible = CheckBox("Item visible")
        visible.isSelected = true
        item.visibleProperty().bind(visible.selectedProperty())

        val controls = VBox(
            8.0,
            button("Created just now") { entry.created = stamp },
            button("Created 5 minutes ago") { entry.created = stamp.minus(TimeSpan.ofMinutes(5)) },
            button("Created 3 hours ago") { entry.created = stamp.minus(TimeSpan.ofHours(3)) },
            button("Created 2 weeks ago") { entry.created = stamp.minus(TimeSpan.ofDays(14)) },
            button("Give it a name") { entry.name = "Sunset" },
            button("Remove the name past the model, then refresh()") {
                project.pojoOf(medium)!!.history.first().name = ""
                medium.refresh()
            },
            button("Show no version") { item.entry = null },
            button("Show the version") { item.entry = entry },
            button("Move the clock one hour ahead") { AppClock.clock = Clock.offset(AppClock.clock, TimeSpan.ofHours(1)) },
            fast,
            visible,
        )
        controls.padding = Insets(8.0)

        stage.title = "ImageHistoryItem demo"
        stage.scene = Scene(BorderPane().also {
            it.top = item
            it.bottom = controls
        }, 360.0, 520.0)
        stage.show()
    }

    private fun button(text: String, action: () -> Unit): Button = Button(text).also { it.setOnAction { action() } }
}
