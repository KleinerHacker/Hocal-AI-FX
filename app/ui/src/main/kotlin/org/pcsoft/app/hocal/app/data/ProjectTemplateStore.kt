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
import tools.jackson.databind.module.SimpleModule
import tools.jackson.dataformat.yaml.YAMLMapper
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension

/**
 * Reads the project templates: the ones the application brings along, YAML files among its resources, and the ones the
 * user put as `*.yaml` or `*.yml` files into [directory].
 *
 * Nothing here ever throws to the caller: a file that cannot be read or is no usable template is left out and reported
 * in the log.
 *
 * @property directory the folder of the templates of the user, normally [AppHome.templatesDirectory]; `null` for none
 * @param logger the logger to report to
 */
class ProjectTemplateStore(
    val directory: Path? = null,
    private val logger: Logger = LoggerFactory.getLogger(ProjectTemplateStore::class.java),
) {
    private val mapper = YAMLMapper.builder()
        .addModule(SimpleModule().addDeserializer(String::class.java, StrictTextDeserializer()))
        .build()

    /**
     * Reads all templates anew.
     *
     * @return the templates of the application in their fixed order, then those of the user in the order of their file
     * names
     */
    fun load(): List<ProjectTemplate> = builtInTemplates() + userTemplates()

    /** Creates the folder of the templates of the user if it is missing, so the user finds it. */
    fun createDirectory() {
        val folder = directory ?: return
        try {
            Files.createDirectories(folder)
        } catch (e: Exception) {
            logger.warn("Folder of the project templates {} cannot be created", folder, e)
        }
    }

    private fun builtInTemplates(): List<ProjectTemplate> = BUILT_IN.mapNotNull { (file, icon) ->
        read("templates/$file") {
            val stream = requireNotNull(ProjectTemplateStore::class.java.getResourceAsStream("templates/$file")) {
                "The resource is missing"
            }
            stream.use { it.readBytes().toString(StandardCharsets.UTF_8) }
        }?.copy(icon = icon)
    }

    private fun userTemplates(): List<ProjectTemplate> {
        val folder = directory ?: return emptyList()
        if (!Files.isDirectory(folder)) return emptyList()
        val files = try {
            Files.list(folder).use { entries ->
                entries.filter { Files.isRegularFile(it) && it.extension.lowercase() in EXTENSIONS }.toList()
            }
        } catch (e: Exception) {
            logger.warn("Folder of the project templates {} cannot be read", folder, e)
            return emptyList()
        }
        return files.sortedBy { it.fileName.toString() }
            .mapNotNull { file -> read(file.toString()) { Files.readString(file, StandardCharsets.UTF_8) } }
    }

    private fun read(source: String, text: () -> String): ProjectTemplate? = try {
        mapper.readValue(text(), ProjectTemplate::class.java)
    } catch (e: Exception) {
        logger.warn("Project template {} is left out: {}", source, e.message, e)
        null
    }

    private companion object {
        // The templates of the application with their icons, in the order they are offered.
        private val BUILT_IN = listOf(
            "empty.yaml" to "template-empty",
            "media-types.yaml" to "template-media-types",
        )

        private val EXTENSIONS = setOf("yaml", "yml")
    }
}
