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

package org.pcsoft.app.hocal.app.startup

import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.Settings
import java.nio.file.Path

/**
 * What the [StartupStep]s of one start work with: the files they read and the results they hand to the first window.
 *
 * The results are written by the steps on the startup thread and may be read once [Startup.run] has reported the end.
 * A step that produces something new adds its result here.
 *
 * @property statusFile the file of the state of the windows; tests give a file of their own
 * @property settingsFile the file of the settings; tests give a file of their own
 * @property templatesDirectory the folder of the project templates of the user; tests give a folder of their own
 */
class StartupContext(
    val statusFile: Path = AppHome.statusFile,
    val settingsFile: Path = AppHome.settingsFile,
    val templatesDirectory: Path = AppHome.templatesDirectory,
) {
    // Set by [Startup] for the step that runs; outside of a start a report goes nowhere.
    internal var onReport: (Double, String, List<Any>) -> Unit = { _, _, _ -> }

    /**
     * Tells the splash how far the running step is, for a step that can measure it. Until a step calls this, the bar of
     * the splash runs without telling how far.
     *
     * @param fraction how much of the step is done, from 0 to 1; a value outside is limited
     * @param messageKey the key of the text in the message bundle to show from now on
     * @param arguments what the placeholders of the text stand for
     */
    fun report(fraction: Double, messageKey: String, vararg arguments: Any) {
        onReport(fraction.coerceIn(0.0, 1.0), messageKey, arguments.toList())
    }

    /** The settings read from [settingsFile]. */
    lateinit var settings: Settings

    /** The state of the main window read from [statusFile]. */
    lateinit var status: MainWindowStatus

    /** The project templates, those of the application and those of the user. */
    lateinit var templates: List<ProjectTemplate>
}
