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
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.layout.BorderPane
import javafx.stage.Stage

/**
 * Demo of [ImageAiPanel]: the empty panel beside a note, so its place can be told from the rest of the window.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class ImageAiPanelDemoApplication : Application() {

    override fun start(stage: Stage) {
        val panel = ImageAiPanel()
        panel.prefWidth = 250.0
        panel.style = "-fx-border-color: gray;"

        stage.title = "ImageAiPanel demo"
        stage.scene = Scene(BorderPane().also {
            it.left = panel
            it.center = Label("The panel on the left is empty")
        }, 600.0, 400.0)
        stage.show()
    }
}
