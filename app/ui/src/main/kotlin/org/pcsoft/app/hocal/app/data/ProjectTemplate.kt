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

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonSetter
import com.fasterxml.jackson.annotation.Nulls
import org.pcsoft.app.hocal.fx.model.FolderStructure

/**
 * A template a new project can be started from, as a template file describes it, see `project-template.schema.json`.
 *
 * Unlike the settings a template is taken completely or not at all: a value of the wrong kind, a missing name or a
 * folder structure no project can hold makes the whole file unusable. Keys that are unknown are ignored.
 *
 * The texts of the template and of its folders are those of the file itself; a translation replaces one of them for the
 * language of the user interface.
 *
 * @property name the name of the template
 * @property description what the template is for; `null` without one
 * @property translations the texts per language code, for instance "de"
 * @property folders the folders of the project root, in their order
 * @property icon the name of the icon of the template as `HocalIcons` knows it; it is not part of the file
 */
data class ProjectTemplate(
    val name: String,
    val description: String? = null,
    val translations: Map<String, ProjectTemplateTexts> = emptyMap(),
    val folders: List<ProjectTemplateFolder> = emptyList(),
    @get:JsonIgnore val icon: String = DEFAULT_ICON,
) {
    /** The name in [language], the name of the file without a translation. */
    fun displayName(language: String): String = translations[language]?.name ?: name

    /** The description in [language], the description of the file without a translation. */
    fun displayDescription(language: String): String? = translations[language]?.description ?: description

    /** The folders a project of this template starts with, named in [language]. */
    fun folderStructure(language: String): List<FolderStructure> = folders.map { it.structure(language) }

    /** The values a template has without saying otherwise, and the way it is read from its file. */
    companion object {
        /** The icon of a template the user defined. */
        const val DEFAULT_ICON = "template-default"

        /**
         * The template a file describes, with the default icon; a key that is missing or has no value counts as not
         * given.
         *
         * @throws IllegalArgumentException if the name is missing or the folders are no structure a project can hold
         */
        @JsonCreator
        @JvmStatic
        fun of(
            @JsonProperty("name") name: String?,
            @JsonProperty("description") description: String?,
            @JsonProperty("translations") @JsonSetter(contentNulls = Nulls.FAIL)
            translations: Map<String, ProjectTemplateTexts>?,
            @JsonProperty("folders") @JsonSetter(contentNulls = Nulls.FAIL) folders: List<ProjectTemplateFolder>?,
        ): ProjectTemplate {
            val template = ProjectTemplate(
                name = requireNotNull(name) { "The template has no name" },
                description = description,
                translations = translations.orEmpty(),
                folders = folders.orEmpty(),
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
    }
}

/**
 * The texts of a template in one language.
 *
 * @property name the name; `null` keeps the name of the template
 * @property description the description; `null` keeps the description of the template
 */
data class ProjectTemplateTexts @JsonCreator constructor(
    @param:JsonProperty("name") val name: String? = null,
    @param:JsonProperty("description") val description: String? = null,
)

/**
 * A folder of a template.
 *
 * @property name the name of the folder
 * @property translations the name per language code
 * @property folders the folders inside of it, in their order
 */
data class ProjectTemplateFolder(
    val name: String,
    val translations: Map<String, String> = emptyMap(),
    val folders: List<ProjectTemplateFolder> = emptyList(),
) {
    /** The folder and everything inside of it, named in [language]. */
    fun structure(language: String): FolderStructure =
        FolderStructure(translations[language] ?: name, folders.map { it.structure(language) })

    /** The way a folder is read from a template file. */
    companion object {
        /**
         * The folder a template file describes.
         *
         * @throws IllegalArgumentException if the name is missing
         */
        @JsonCreator
        @JvmStatic
        fun of(
            @JsonProperty("name") name: String?,
            @JsonProperty("translations") @JsonSetter(contentNulls = Nulls.FAIL) translations: Map<String, String>?,
            @JsonProperty("folders") @JsonSetter(contentNulls = Nulls.FAIL) folders: List<ProjectTemplateFolder>?,
        ) = ProjectTemplateFolder(
            name = requireNotNull(name) { "A folder has no name" },
            translations = translations.orEmpty(),
            folders = folders.orEmpty(),
        )
    }
}
