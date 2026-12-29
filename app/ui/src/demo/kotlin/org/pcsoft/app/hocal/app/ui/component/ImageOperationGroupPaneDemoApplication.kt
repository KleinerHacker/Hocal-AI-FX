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
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.ui.component.provider.editor.GeneralOperationGroup
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool

/**
 * Demo of [ImageOperationGroupPane]: one pane with the buttons of the tools, and a control that takes the group away.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageOperationGroupPaneDemoApplication : Application() {

    override fun start(stage: Stage) {
        val pane = ImageOperationGroupPane()
        pane.group = GeneralOperationGroup
        pane.buttons.setAll(ImageTool.standard().map { tool -> ImageOperationButton().also { it.operation = tool } })

        val titled = CheckBox("Show group")
        titled.isSelected = true
        titled.setOnAction { pane.group = if (titled.isSelected) GeneralOperationGroup else null }

        val root = VBox(8.0, titled, pane)
        root.padding = Insets(12.0)

        stage.title = "ImageOperationGroupPane demo"
        stage.scene = Scene(root, 360.0, 220.0)
        stage.show()
    }
}
