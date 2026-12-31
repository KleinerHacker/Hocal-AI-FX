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
import javafx.stage.Stage

/**
 * Demo of the [MainWindow]: it opens the real window as the application does, with the sample project of [DemoProject]
 * instead of an empty one. Settings, status and templates lie in the temporary folder of the demo, never in those of the
 * user. Everything the window offers works, the editor windows of the pictures included.
 */
class MainWindowDemoApplication : Application() {
    /** Shows the main window once the sample pictures are imported; the primary stage stays unused. */
    override fun start(stage: Stage) {
        val project = DemoProject()
        project.open {
            MainWindow(project.statusFile, project.settingsFile, project.templatesDirectory, project.dragDirectory).show()
        }
    }
}
