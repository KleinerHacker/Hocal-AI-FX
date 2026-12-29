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
import javafx.scene.control.ToggleGroup
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool

/**
 * Demo of [ImageOperationButton]: two buttons of one toggle group, and a control that disables the first one.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageOperationButtonDemoApplication : Application() {

    override fun start(stage: Stage) {
        val group = ToggleGroup()
        // Two buttons of the same tool, because there is only one so far.
        val (first, second) = List(2) {
            ImageOperationButton().also {
                it.operation = ImageTool.standard().first()
                it.toggleGroup = group
            }
        }
        first.isSelected = true

        val disabled = CheckBox("First button disabled")
        first.disableProperty().bind(disabled.selectedProperty())

        val root = VBox(8.0, HBox(8.0, first, second), disabled)
        root.padding = Insets(12.0)

        stage.title = "ImageOperationButton demo"
        stage.scene = Scene(root, 360.0, 160.0)
        stage.show()
    }
}
