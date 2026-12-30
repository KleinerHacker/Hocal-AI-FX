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
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.ProjectTemplateStore
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.startup.StartupKey
import org.pcsoft.app.hocal.app.startup.StartupStep
import java.nio.file.Path

/**
 * Creates the folder of the project templates of the user if it is missing, and reads all templates.
 *
 * @param directory the folder of the templates of the user; tests give a folder of their own
 */
class LoadTemplatesStep(private val directory: Path = AppHome.templatesDirectory) : StartupStep {
    override val messageKey = "window.splash.step.templates"

    override fun run(context: StartupContext) {
        val store = ProjectTemplateStore(directory)
        store.createDirectory()
        context[TEMPLATES] = store.load()
    }

    companion object {
        /** The project templates, those of the application and those of the user. */
        val TEMPLATES = StartupKey<List<ProjectTemplate>>("templates")
    }
}
