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
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.fx.model.ProjectManager

/**
 * Demo of the [ImageEditorWindow]: it opens the real window for the first picture of the sample project of
 * [DemoProject], without the main window. What needs both windows, such as renaming the medium or saving the project
 * while it is edited, is tried in the demo of the [MainWindow].
 */
class ImageEditorWindowDemoApplication : Application() {
    /** Shows the editor window once the sample pictures are imported; the primary stage stays unused. */
    override fun start(stage: Stage) {
        val project = DemoProject()
        AppSettings.load(project.settingsFile)
        project.open {
            val window = ImageEditorWindow(project.statusFile)
            window.media = ProjectManager.projectProperty.mediaModels[0]
            window.show()
        }
    }
}
