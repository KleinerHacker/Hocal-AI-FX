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

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.nio.file.Path

/**
 * Reads and writes the settings file, a YAML file in UTF-8 described by `settings.schema.json`.
 *
 * Nothing here ever throws to the caller: a file that is missing or cannot be read gives the default values and is
 * written anew; a single missing or unusable value gives its default, a value outside of its limits is limited; keys
 * that are unknown are ignored. A file that cannot be written is reported in the log and the application goes on.
 *
 * @property file the settings file, normally [AppHome.settingsFile]
 * @param logger the logger to report to
 */
class SettingsStore(
    val file: Path,
    private val logger: Logger = LoggerFactory.getLogger(SettingsStore::class.java),
) {
    private val yaml = YamlFile(file, "Settings", logger)

    /**
     * Reads the settings. If the file is missing or cannot be read, the default settings are returned and written into
     * the file, which is created or overwritten.
     *
     * @return the settings
     */
    fun load(): Settings {
        val problems = mutableListOf<String>()
        val document = yaml.read(SettingsDocument::class.java, problems) ?: return Settings().also(::save)
        val settings = Settings(
            general = GeneralSettings.of(document.general, problems),
            appearance = AppearanceSettings.of(document.appearance, problems),
            imageEditor = ImageEditorSettings.of(document.imageEditor, problems),
        )
        problems.forEach { logger.warn("Settings file {}: {}", file, it) }
        logger.info("Settings file {} was read", file)
        logger.debug("Settings read from {}: {}", file, settings)
        return settings
    }

    /**
     * Writes the settings; the file is written as a whole.
     *
     * @param settings the settings to write
     */
    fun save(settings: Settings) {
        yaml.write(settings)
    }
}
