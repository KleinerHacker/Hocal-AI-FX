/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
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
import javafx.beans.binding.Bindings
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.data.AppSettings
import java.nio.file.Files
import java.nio.file.Path

/**
 * Demo of the [SettingsWindow]: it opens the window over its own stage and shows the values the application has taken
 * over. It works on a settings file in a new temporary folder, never on the one of the user. Texts are plain English,
 * because a demo is a tool of the developer.
 */
class SettingsWindowDemoApplication : Application() {
    private lateinit var folder: Path
    private var recentFiles = 0

    override fun start(stage: Stage) {
        folder = Files.createTempDirectory("hocal-settings-demo")
        val file = folder.resolve("settings.yaml")
        AppSettings.load(file)
        addRecentFile()

        val values = Label()
        values.textProperty().bind(
            Bindings.createStringBinding(
                {
                    "Maximum of recent files: ${AppSettings.maxOpenRecentProperty.get()}\n" +
                        "Tile scale: ${AppSettings.tileScaleProperty.get()}\n" +
                        "Hover zoom: ${AppSettings.hoverZoomProperty.get()}\n" +
                        "History refresh: ${AppSettings.historyRefreshSecondsProperty.get()} s\n" +
                        "Zoom step of the image editor: ${AppSettings.imageEditorZoomStepProperty.get()}\n" +
                        "Recently opened: ${AppSettings.openRecent.size}\n" +
                        "Recently saved: ${AppSettings.recentlySaved.size}"
                },
                AppSettings.maxOpenRecentProperty,
                AppSettings.tileScaleProperty,
                AppSettings.hoverZoomProperty,
                AppSettings.historyRefreshSecondsProperty,
                AppSettings.imageEditorZoomStepProperty,
                AppSettings.openRecent,
                AppSettings.recentlySaved,
            ),
        )
        val controls = VBox(
            8.0,
            button("Open the settings window") { open(stage) },
            button("Add a recent file") { addRecentFile() },
            values,
            Label("Settings file: $file").also { it.isWrapText = true },
        )
        controls.padding = Insets(12.0)
        stage.title = "SettingsWindow demo"
        stage.scene = Scene(controls, 720.0, 520.0)
        stage.show()
    }

    private fun open(owner: Stage) {
        val window = SettingsWindow()
        window.initOwner(owner)
        window.show()
    }

    private fun addRecentFile() {
        recentFiles++
        AppSettings.recordSaved(folder.resolve("example-$recentFiles.hai"))
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
