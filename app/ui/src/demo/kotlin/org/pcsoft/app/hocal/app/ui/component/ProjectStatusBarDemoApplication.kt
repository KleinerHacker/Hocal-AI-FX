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

import javafx.animation.PauseTransition
import javafx.application.Application
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.Separator
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.util.Duration
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.time.Instant
import java.util.UUID

/**
 * Demo of [ProjectStatusBar]: the bar at the bottom of a resizable window and buttons on the right that write the
 * selection and change the model in every way the bar has to follow. The model of the project and the
 * selection, owned by the demo like the project tree owns it in the real window, are passed to the bar once; only
 * the project inside the model is exchanged.
 *
 * Folders are looked up by name when they are selected, so the buttons also work after folders were removed; the
 * button "Exchange the Project inside the model" brings the sample folders back.
 *
 * The three check boxes start and end an operation by hand; the buttons below them run scenarios with several operations
 * that start and end at different times, so the popup of the running operations can be watched while it grows, shrinks
 * and the named operation changes.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ProjectStatusBarDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private var counter = 0L

    private val project = ProjectProperty(createProject())
    private val selection: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(project)
    private val bar = ProjectStatusBar().also {
        it.projectProperty.set(project)
        it.selectedFolderProperty.bind(selection)
    }
    private val current = Label()
    private val visible = CheckBox("Bar visible (off: the bar releases the model)")
    private val saving = CheckBox("Save runs")
    private val importing = CheckBox("Import runs")
    private val exporting = CheckBox("Export runs")
    private val gpu = CheckBox("GPU acceleration (off: warning)")

    // An operation of the scenarios: the check box is ticked after [startSeconds] and cleared after [endSeconds].
    private class Run(val box: CheckBox, val startSeconds: Double, val endSeconds: Double)

    // The timers of the running scenario; a new scenario stops them first.
    private val timers = mutableListOf<PauseTransition>()

    private fun run(scenario: List<Run>) {
        timers.forEach(PauseTransition::stop)
        timers.clear()
        listOf(saving, importing, exporting).forEach { it.isSelected = false }
        for (item in scenario) {
            schedule(item.startSeconds) { item.box.isSelected = true }
            schedule(item.endSeconds) { item.box.isSelected = false }
        }
    }

    private fun schedule(seconds: Double, action: () -> Unit) {
        val timer = PauseTransition(Duration.seconds(seconds))
        timer.setOnFinished { action() }
        timers.add(timer)
        timer.play()
    }

    override fun start(stage: Stage) {
        visible.isSelected = true
        gpu.isSelected = true
        bar.gpuAvailableProperty.bind(gpu.selectedProperty())
        bar.visibleProperty().bind(visible.selectedProperty())
        bar.savingProperty.bind(saving.selectedProperty())
        bar.importingProperty.bind(importing.selectedProperty())
        bar.exportingProperty.bind(exporting.selectedProperty())
        select(project, "project root")

        val controls = VBox(
            8.0,
            current,
            Separator(),
            button("Exchange the Project inside the model") {
                project.set(createProject())
                select(project, "project root")
            },
            Separator(),
            button("Select the project root") { select(project, "project root") },
            button("Select the folder with media") { selectFolder("Folder With Media") },
            button("Select the nested folder") { selectFolder("Nested") },
            button("Select the empty folder") { selectFolder("Empty Folder") },
            button("Select nothing") { select(null, "none") },
            Separator(),
            button("Add a medium to the selected folder") { container()?.let { it.media = it.media + medium("Added " + ++counter, "png") } },
            button("Remove the last medium of the selected folder") { container()?.let { it.media = it.media.dropLast(1) } },
            button("Add a folder with media to the selected folder") {
                container()?.let {
                    it.folders = it.folders + ProjectFolder(UUID(0L, ++counter), "Added", mutableListOf(), mutableListOf(medium("In added", "png")))
                }
            },
            button("Remove the last folder of the selected folder") { container()?.let { it.folders = it.folders.dropLast(1) } },
            button("Write past the model, then refresh()") {
                project.get()?.media?.add(medium("Past model " + ++counter, "png"))
                project.refresh()
            },
            Separator(),
            visible,
            gpu,
            Separator(),
            saving,
            importing,
            exporting,
            Separator(),
            button("Run all three, ending one after the other") {
                // Importing ends first, then saving, then exporting: the named operation changes while the popup is open.
                run(listOf(Run(importing, 0.0, 3.0), Run(saving, 0.0, 6.0), Run(exporting, 0.0, 9.0)))
            },
            button("Run all three, starting one after the other") {
                // Each operation starts 2 s after the previous one and runs 5 s; the popup grows and shrinks while it is open.
                run(listOf(Run(saving, 0.0, 5.0), Run(importing, 2.0, 7.0), Run(exporting, 4.0, 9.0)))
            },
            button("Stop all operations") { run(emptyList()) },
        )
        controls.padding = Insets(12.0)

        stage.title = "ProjectStatusBar demo"
        stage.scene = Scene(BorderPane().also {
            it.right = controls
            it.bottom = bar
        }, 800.0, 480.0)
        stage.show()
    }

    private fun container(): ProjectContainerModel? = selection.get()

    private fun select(container: ProjectContainerModel?, text: String) {
        selection.set(container)
        current.text = "Selected: $text"
    }

    private fun selectFolder(name: String) {
        val folder = find(project, name)
        if (folder == null) current.text = "No folder named '$name' (exchange the Project to get it back)" else select(folder, name)
    }

    private fun find(container: ProjectContainerModel, name: String): ProjectFolderModel? =
        container.folderModels.firstNotNullOfOrNull { if (it.name == name) it else find(it, name) }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }

    private fun createProject(): Project =
        Project(
            ProjectInfo(stamp, stamp),
            mutableListOf(
                ProjectFolder(
                    UUID(0L, ++counter), "Folder With Media",
                    mutableListOf(
                        ProjectFolder(UUID(0L, ++counter), "Nested", mutableListOf(), mutableListOf(medium("Nested Picture", "png"), medium("Nested Video", "mp4"))),
                    ),
                    mutableListOf(medium("Folder Picture", "png"), medium("Folder Video", "mp4"), medium("Folder Photo", "jpg")),
                ),
                ProjectFolder(UUID(0L, ++counter), "Empty Folder", mutableListOf(), mutableListOf()),
            ),
            mutableListOf(medium("Picture", "png"), medium("Photo", "jpg")),
        )

    private fun medium(name: String, vararg extensions: String): ProjectMedia =
        ProjectMedia(UUID(0L, ++counter), name, extensions.map { HistoryEntry(UUID(0L, ++counter), it, stamp) }.toMutableList())
}
