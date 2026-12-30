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

package org.pcsoft.app.hocal.app.ui.window

import javafx.animation.PauseTransition
import javafx.application.Application
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.util.Duration

/**
 * Demo of the [SplashWindow]: a small stage whose button shows the splash for five seconds. Texts are plain English,
 * because a demo is a tool of the developer.
 */
class SplashWindowDemoApplication : Application() {
    override fun start(stage: Stage) {
        val show = Button("Show the splash for five seconds")
        show.setOnAction {
            val splash = SplashWindow()
            splash.show()
            val pause = PauseTransition(Duration.seconds(5.0))
            pause.setOnFinished { splash.fadeOut() }
            pause.play()
        }
        val controls = VBox(show)
        controls.padding = Insets(12.0)
        stage.title = "SplashWindow demo"
        stage.scene = Scene(controls, 320.0, 80.0)
        stage.show()
    }
}
