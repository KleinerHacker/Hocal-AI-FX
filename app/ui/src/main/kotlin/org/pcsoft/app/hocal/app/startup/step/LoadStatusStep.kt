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
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.startup.StartupKey
import org.pcsoft.app.hocal.app.startup.StartupStep
import java.nio.file.Path

/**
 * Reads the state of the main window from the status file.
 *
 * @param file the file of the state of the windows; tests give a file of their own
 */
class LoadStatusStep(private val file: Path = AppHome.statusFile) : StartupStep {
    override val messageKey = "window.splash.step.status"

    override fun run(context: StartupContext) {
        context[STATUS] = StatusStore(file).load()
    }

    companion object {
        /** The remembered state of the main window. */
        val STATUS = StartupKey<MainWindowStatus>("status")
    }
}
