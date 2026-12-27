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

package org.pcsoft.app.hocal.app.data

import org.pcsoft.app.hocal.fx.model.FolderStructure
import tools.jackson.databind.JsonNode

/**
 * Reads a template from the tree of a YAML document.
 *
 * Unlike the settings a template is taken completely or not at all: a value of the wrong kind, a missing name or a folder
 * structure no project can hold makes the whole template unusable. Keys that are unknown are ignored.
 */
internal object ProjectTemplateReader {

    /**
     * Reads the template.
     *
     * @param root the root of the document
     * @return the template, with the default icon
     * @throws IllegalArgumentException if the document is no usable template; the message says why
     */
    fun read(root: JsonNode): ProjectTemplate {
        require(root.isObject) { "The file holds no mapping" }
        val template = ProjectTemplate(
            name = requireNotNull(root.stringOf("name")) { "The template has no name" },
            description = root.stringOf("description"),
            translations = root.translations { key, node ->
                require(node.isObject) { "The translation '$key' is not a mapping" }
                ProjectTemplateTexts(node.stringOf("name"), node.stringOf("description"))
            },
            folders = root.folders(),
        )
        // Every language a folder is translated into has to give a structure a project can hold.
        (languages(template.folders) + "").forEach { language ->
            val problem = FolderStructure.problem(template.folderStructure(language))
            require(problem == null) { problem.orEmpty() }
        }
        return template
    }

    private fun languages(folders: List<ProjectTemplateFolder>): Set<String> =
        folders.flatMapTo(mutableSetOf()) { it.translations.keys + languages(it.folders) }

    private fun JsonNode.folders(): List<ProjectTemplateFolder> {
        val list = value("folders") ?: return emptyList()
        require(list.isArray) { "'folders' is not a list" }
        return list.values().map { folder ->
            require(folder.isObject) { "A folder is not a mapping: $folder" }
            ProjectTemplateFolder(
                name = requireNotNull(folder.stringOf("name")) { "A folder has no name: $folder" },
                translations = folder.translations { key, node -> node.requireString(key) },
                folders = folder.folders(),
            )
        }
    }

    private fun <T> JsonNode.translations(convert: (String, JsonNode) -> T): Map<String, T> {
        val mapping = value("translations") ?: return emptyMap()
        require(mapping.isObject) { "'translations' is not a mapping" }
        return mapping.properties().associate { (language, node) -> language to convert(language, node) }
    }

    // A key without a value counts as a missing key.
    private fun JsonNode.value(key: String): JsonNode? = get(key)?.takeUnless { it.isNull }

    private fun JsonNode.stringOf(key: String): String? = value(key)?.requireString(key)

    private fun JsonNode.requireString(key: String): String {
        require(isString && stringValue().isNotBlank()) { "'$key' is not a text" }
        return stringValue()
    }
}
