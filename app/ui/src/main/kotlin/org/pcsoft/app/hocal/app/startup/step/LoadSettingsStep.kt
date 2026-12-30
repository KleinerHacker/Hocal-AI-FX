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

package org.pcsoft.app.hocal.app.startup.step

import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.startup.StartupKey
import org.pcsoft.app.hocal.app.startup.StartupStep
import java.nio.file.Path

/**
 * Reads the settings file. The values are taken over by the first window, on the FX thread.
 *
 * @param file the file of the settings; tests give a file of their own
 */
class LoadSettingsStep(private val file: Path = AppHome.settingsFile) : StartupStep {
    override val messageKey = "window.splash.step.settings"

    override fun run(context: StartupContext) {
        context[SETTINGS] = SettingsStore(file).load()
    }

    companion object {
        /** The settings read from the file. */
        val SETTINGS = StartupKey<Settings>("settings")
    }
}
