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
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.Separator
import javafx.scene.control.Slider
import javafx.scene.control.TextField
import javafx.scene.layout.BorderPane
import javafx.scene.layout.VBox
import javafx.stage.Stage

/**
 * Demo of [EntryButton]: the template variant and the list variant with a long path, and controls on the right that
 * change the first list entry and the first template in every way the component has to follow.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class EntryButtonDemoApplication : Application() {
    private val status = Label("Nothing chosen yet")

    override fun start(stage: Stage) {
        val templates = listOf(
            template("template-empty", "Empty Project", "A project without any folder or medium, to be filled by you."),
            template(
                "template-media-types",
                "Media Types",
                "A project with one folder per type of media, so that images, videos and sounds stay apart from the start.",
            ),
        )
        val recent = listOf(
            entry("project-file", "Holiday.hai", "/home/user/projects/Holiday.hai"),
            entry(
                "folder",
                "A folder with a very long path",
                "/home/user/documents/projects/2026/customers/example/campaign/summer/drafts/images/final/selected",
            ),
        )

        val title = TextField(recent[0].title)
        recent[0].titleProperty().bind(title.textProperty())
        val description = TextField(recent[0].description)
        recent[0].descriptionProperty().bind(description.textProperty())
        val wrap = CheckBox("Wrap description")
        recent[0].wrapDescriptionProperty().bind(wrap.selectedProperty())
        val folderIcon = CheckBox("Folder icon")
        folderIcon.selectedProperty().addListener { _, _, selected -> recent[0].icon = if (selected) "folder" else "project-file" }
        val height = Slider(100.0, 220.0, 150.0)
        templates[0].entryHeightProperty().bind(height.valueProperty())
        val titleSize = Slider(12.0, 30.0, 20.0)
        templates[0].titleSizeProperty().bind(titleSize.valueProperty())
        val disabled = CheckBox("First entry disabled")
        recent[0].disableProperty().bind(disabled.selectedProperty())

        val controls = VBox(
            8.0,
            Label("Title of the first list entry"),
            title,
            Label("Description of the first list entry"),
            description,
            wrap,
            folderIcon,
            disabled,
            Separator(),
            Label("Height of the first template"),
            height,
            Label("Title size of the first template"),
            titleSize,
        )
        controls.padding = Insets(12.0)

        val entries = VBox(8.0, Label("Templates"), *templates.toTypedArray(), Label("Recent"), *recent.toTypedArray())
        entries.padding = Insets(12.0)

        stage.title = "EntryButton demo"
        stage.scene = Scene(BorderPane().also {
            it.center = entries
            it.right = controls
            it.bottom = status
        }, 800.0, 600.0)
        stage.show()
    }

    private fun entry(iconName: String, titleText: String, descriptionText: String): EntryButton =
        EntryButton().also {
            it.icon = iconName
            it.title = titleText
            it.description = descriptionText
            it.setOnAction { _ -> status.text = "Chosen: ${it.title}" }
        }

    private fun template(iconName: String, titleText: String, descriptionText: String): EntryButton =
        entry(iconName, titleText, descriptionText).also {
            it.iconSize = 128
            it.entryHeight = 150.0
            it.titleSize = 20.0
            it.wrapDescription = true
        }
}
