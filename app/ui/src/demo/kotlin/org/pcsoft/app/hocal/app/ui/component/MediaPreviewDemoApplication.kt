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
import javafx.scene.control.Label
import javafx.scene.control.Separator
import javafx.scene.layout.BorderPane
import javafx.scene.layout.StackPane
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.component.provider.preview.MediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.time.Instant
import java.util.ResourceBundle
import java.util.UUID

/**
 * Demo of [MediaPreview]: the preview in the middle and buttons on the right that change the medium in every way
 * the component has to follow.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class MediaPreviewDemoApplication : Application() {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private var counter = 0L

    private val project = ProjectProperty(
        Project(
            ProjectInfo(stamp, stamp),
            mutableListOf(),
            mutableListOf(
                medium("Picture", "png"),
                medium("Photo", "jpg"),
                medium("Video", "mp4"),
                medium("Notes", "txt"),
                medium("Empty"),
            ),
        ),
    )

    private val holder = StackPane().also { it.alignment = Pos.CENTER }
    private val current = Label()
    private val visible = CheckBox("Preview visible (off: the preview releases the medium)")
    private lateinit var preview: MediaPreview

    override fun start(stage: Stage) {
        visible.isSelected = true
        show(MediaPreview(), null)

        val controls = VBox(
            8.0,
            current,
            Separator(),
            *project.mediaModels.map { model -> button("Choose '${model.name}'") { preview.mediaProperty.set(model) } }
                .toTypedArray<Node>(),
            Separator(),
            button("Append a filtered version to the medium") {
                medium()?.takeIf { it.history.isNotEmpty() }?.let {
                    it.history = it.history + entry("png", FilterEntryData("negative"))
                }
            },
            button("Change the last extension to 'gif' past the model, then refresh()") { changePastModel() },
            button("Set no medium") { preview.mediaProperty.set(null) },
            button("Switch the fit of a picture between cover and contain") {
                val fit = preview.fitProperty
                fit.set(if (fit.get() == PreviewFit.COVER) PreviewFit.CONTAIN else PreviewFit.COVER)
            },
            button("Put a provider for 'txt' before the others") {
                show(MediaPreview(listOf(TextProvider()) + MediaPreviewProvider.standard()), medium())
            },
            Separator(),
            visible,
        )
        controls.padding = Insets(12.0)

        stage.title = "MediaPreview demo"
        stage.scene = Scene(BorderPane().also {
            it.center = holder
            it.right = controls
        }, 760.0, 520.0)
        stage.show()
    }

    /** The providers are fixed at construction, so a preview with other providers replaces the old one. */
    private fun show(next: MediaPreview, medium: ProjectMediaModel?) {
        next.setPrefSize(160.0, 160.0)
        next.visibleProperty().bind(visible.selectedProperty())
        next.mediaProperty.addListener { _, _, _ -> showCurrent() }
        holder.children.setAll(next)
        preview = next
        next.mediaProperty.set(medium)
        showCurrent()
    }

    private fun showCurrent() {
        current.text = "Medium: " + (medium()?.let { "'${it.name}', ${it.history.size} version(s)" } ?: "none")
    }

    private fun medium(): ProjectMediaModel? = preview.mediaProperty.get()

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }

    /** Writes at the plain object, which the model cannot notice, and tells it with `refresh()`. */
    private fun changePastModel() {
        val model = medium() ?: return
        project.pojoOf(model)?.history?.lastOrNull()?.extension = "gif"
        model.refresh()
    }

    private fun entry(extension: String, data: HistoryEntryData = OriginalEntryData): HistoryEntry =
        HistoryEntry(UUID(0L, ++counter), extension, stamp, data)

    private fun medium(name: String, vararg extensions: String): ProjectMedia =
        ProjectMedia(UUID(0L, ++counter), name, extensions.map { entry(it) }.toMutableList())

    /** Demo provider for the extension "txt". */
    private class TextProvider : MediaPreviewProvider {
        override fun handles(extension: String): Boolean = extension == "txt"
        override fun createNode(resources: ResourceBundle): Node = Label("TXT")
    }
}
