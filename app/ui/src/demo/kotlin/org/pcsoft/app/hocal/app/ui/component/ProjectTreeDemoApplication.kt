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
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.Separator
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import java.time.Instant
import java.util.UUID

/**
 * Demo of [ProjectTree]: the tree on the left, bound to a sample project the way the main window binds it, and
 * buttons on the right that change the model in every way the component has to follow. A right click on a node opens the
 * context menu; a label tells the chosen entry, and check boxes disable the entries the way the main window does.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ProjectTreeDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private val project = ProjectProperty(sampleProject())
    private var counter = 0

    override fun start(stage: Stage) {
        val tree = ProjectTree()
        tree.projectProperty().set(project)
        tree.projectNameProperty().set("Demo Project")
        tree.setPrefWidth(300.0)

        val selection = Label()
        fun showSelection() {
            selection.text = "Selected: " + when (val selected = tree.selectedFolderProperty().get()) {
                null -> "nothing"
                is ProjectProperty -> "the project root"
                is ProjectFolderModel -> "folder '${selected.name}'"
            }
        }
        tree.selectedFolderProperty().addListener { _, _, _ -> showSelection() }
        showSelection()

        val visible = CheckBox("Tree visible (off: the tree releases the model)")
        visible.isSelected = true
        tree.visibleProperty().bind(visible.selectedProperty())

        val entry = Label("No menu entry chosen yet")
        fun chosen(name: String) = EventHandler<ActionEvent> { entry.text = "Chosen: $name" }
        tree.onNewFolder = chosen("New")
        tree.onRenameFolder = chosen("Rename")
        tree.onCutFolder = chosen("Cut")
        tree.onCopyFolder = chosen("Copy")
        tree.onPaste = chosen("Paste")
        tree.onDeleteFolder = chosen("Delete")
        tree.onShowProperties = chosen("Properties")
        tree.onMoveFolder = EventHandler { entry.text = "Dropped: folder '${it.folder.name}'" }
        tree.onMoveMedia = EventHandler { entry.text = "Dropped: media" }
        val moveDisabled = CheckBox("Moving is forbidden (no dragging)")
        tree.moveDisabledProperty().bind(moveDisabled.selectedProperty())
        tree.onDropFiles = EventHandler { event -> entry.text = "Dropped: " + event.files.joinToString { it.fileName.toString() } }
        tree.onDragOut = EventHandler { entry.text = "Dragged: folder '${it.folder?.name}'" }
        val importDisabled = CheckBox("Import is locked (no files from outside)")
        tree.importDisabledProperty().bind(importDisabled.selectedProperty())

        val changeDisabled = CheckBox("Changing runs (New and Rename off)")
        tree.changeDisabledProperty().bind(changeDisabled.selectedProperty())
        val pasteDisabled = CheckBox("Nothing to paste (Paste off)")
        tree.pasteDisabledProperty().bind(pasteDisabled.selectedProperty())
        val deleteDisabled = CheckBox("Export runs (Delete off)")
        tree.deleteDisabledProperty().bind(deleteDisabled.selectedProperty())

        val controls = VBox(
            8.0,
            selection,
            entry,
            changeDisabled,
            pasteDisabled,
            deleteDisabled,
            moveDisabled,
            importDisabled,
            Separator(),
            button("Add folder below the selection") { addFolder(tree) },
            button("Remove selected folder") { removeSelected(tree) },
            button("Rename selected node") { renameSelected(tree) },
            button("Add folder past the model, then refresh()") { addPastModel() },
            Separator(),
            button("Select the project root") { tree.selectedFolderProperty().set(project) },
            button("Remove the project name (default text)") { tree.projectNameProperty().set(null) },
            button("Replace the content of the project") { project.set(sampleProject()) },
            Separator(),
            visible,
        )
        controls.padding = Insets(12.0)

        stage.title = "ProjectTree demo"
        stage.scene = Scene(BorderPane().also {
            it.left = tree
            it.center = controls
        }, 760.0, 640.0)
        stage.show()
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }

    private fun addFolder(tree: ProjectTree) {
        val target = tree.selectedFolderProperty().get() ?: project
        target.folders = target.folders + newFolder()
    }

    private fun removeSelected(tree: ProjectTree) {
        val selected = tree.selectedFolderProperty().get() as? ProjectFolderModel ?: return
        val parent = parentOf(project, selected) ?: return
        val plain = project.pojoOf(selected)
        parent.folders = parent.folders.filter { it !== plain }
    }

    private fun renameSelected(tree: ProjectTree) {
        when (val selected = tree.selectedFolderProperty().get()) {
            null -> Unit
            is ProjectProperty -> tree.projectNameProperty().set("Renamed Project ${++counter}")
            is ProjectFolderModel -> selected.name = "Renamed ${++counter}"
        }
    }

    /** Writes at the plain object, which the model cannot notice, and tells it with `refresh()`. */
    private fun addPastModel() {
        project.get()?.folders?.add(newFolder())
        project.refresh()
    }

    private fun parentOf(container: ProjectContainerModel, target: ProjectFolderModel): ProjectContainerModel? {
        for (child in container.folderModels) {
            if (child === target) return container
            parentOf(child, target)?.let { return it }
        }
        return null
    }

    private fun newFolder(): ProjectFolder = ProjectFolder(UUID.randomUUID(), "Folder ${++counter}")

    private fun sampleProject(): Project = Project(
        ProjectInfo(stamp, stamp),
        mutableListOf(
            folder("Landscapes", folder("Mountains"), folder("Sea")),
            folder("Portraits", folder("Studio")),
            folder("Archive"),
        ),
    )

    private fun folder(name: String, vararg children: ProjectFolder): ProjectFolder =
        ProjectFolder(UUID.randomUUID(), name, children.toMutableList())
}
