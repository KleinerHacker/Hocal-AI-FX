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

package org.pcsoft.app.hocal.app.data

import java.nio.file.Path

/**
 * The folder the application keeps its own data in: `.hocal-ai` in the home directory of the user.
 *
 * It holds the status file and the settings file; other data of the application will follow and live in the same folder.
 */
object AppHome {
    /** Name of the folder in the home directory of the user. */
    const val DIRECTORY_NAME = ".hocal-ai"

    /** Name of the file that remembers the state of the windows. */
    const val STATUS_FILE_NAME = "status.yaml"

    /** Name of the file that holds the settings. */
    const val SETTINGS_FILE_NAME = "settings.yaml"

    /** Name of the folder of the project templates of the user. */
    const val TEMPLATES_DIRECTORY_NAME = "templates"

    /** The folder of the application data; it is created when something is written into it. */
    val directory: Path
        get() = Path.of(System.getProperty("user.home"), DIRECTORY_NAME)

    /** The file that remembers the state of the windows. */
    val statusFile: Path
        get() = directory.resolve(STATUS_FILE_NAME)

    /** The file that holds the settings. */
    val settingsFile: Path
        get() = directory.resolve(SETTINGS_FILE_NAME)

    /** The folder the user puts project templates of their own into. */
    val templatesDirectory: Path
        get() = directory.resolve(TEMPLATES_DIRECTORY_NAME)
}
