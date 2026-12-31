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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.slf4j.event.Level
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of [ProjectTemplateStore], [ProjectTemplate] and the template schema.
 */
class ProjectTemplateStoreTest {

    @TempDir
    private lateinit var directory: Path

    private val logger = RecordingLogger()

    private fun write(file: String, content: String) {
        Files.writeString(directory.resolve(file), content.trimIndent())
    }

    private fun load(): List<ProjectTemplate> = ProjectTemplateStore(directory, logger).load()

    private fun ownTemplates(): List<ProjectTemplate> = load().drop(2)

    private fun builtInText(file: String): String =
        ProjectTemplateStore::class.java.getResourceAsStream("templates/$file")!!.use { it.readBytes().decodeToString() }

    /**
     * Use case: without files of the user the application offers its two templates, the empty one first, then the one
     * with a folder per media type, in English and in German.
     */
    @Test
    fun builtInTemplatesAreOfferedInBothLanguages() {
        val templates = ProjectTemplateStore(null, logger).load()

        assertEquals(listOf("Empty project", "Structured by media type"), templates.map { it.displayName("en") })
        assertEquals(listOf("Leeres Projekt", "Nach Medientyp gegliedert"), templates.map { it.displayName("de") })
        assertTrue(templates[0].folderStructure("de").isEmpty())
        assertEquals(listOf("Images", "Videos"), templates[1].folderStructure("en").map { it.name })
        assertEquals(listOf("Bilder", "Videos"), templates[1].folderStructure("de").map { it.name })
        assertTrue(logger.messages(Level.WARN).isEmpty())
    }

    /** Use case: the built-in templates follow the schema the application documents. */
    @Test
    fun builtInTemplatesFollowTheSchema() {
        listOf("empty.yaml", "media-types.yaml").forEach {
            assertEquals(emptyList<String>(), SchemaSupport.errors("project-template.schema.json", builtInText(it)), it)
        }
    }

    /** Use case: every offered template has an icon of the size the page "New" shows. */
    @Test
    fun templatesHaveAnIcon() {
        val icons = ProjectTemplateStore(null, logger).load().map { it.icon } + ProjectTemplate.DEFAULT_ICON

        icons.forEach { assertEquals(48.0, HocalIcons.image(it, 48).width, it) }
    }

    /**
     * Use case: the user describes a template with translations and nested folders. It is offered behind the built-in
     * ones with the default icon; a language without a translation gets the texts of the file.
     */
    @Test
    fun ownTemplateIsReadWithTranslationsAndNestedFolders() {
        write(
            "film.yaml",
            """
            name: Short film
            description: Folders for a film.
            translations:
              de:
                name: Kurzfilm
            unknownKey: ignored
            folders:
              - name: Scenes
                translations:
                  de: Szenen
                folders:
                  - name: Drafts
            """,
        )

        val template = ownTemplates().single()

        assertEquals("template-default", template.icon)
        assertEquals("Kurzfilm", template.displayName("de"))
        assertEquals("Folders for a film.", template.displayDescription("de"))
        assertEquals("Short film", template.displayName("fr"))
        assertEquals(listOf(FolderStructure("Szenen", listOf(FolderStructure("Drafts")))), template.folderStructure("de"))
        assertEquals(listOf(FolderStructure("Scenes", listOf(FolderStructure("Drafts")))), template.folderStructure("fr"))
        assertEquals(
            emptyList<String>(),
            SchemaSupport.errors("project-template.schema.json", Files.readString(directory.resolve("film.yaml"))),
        )
    }

    /** Use case: a template needs nothing but its name. */
    @Test
    fun nameAloneIsATemplate() {
        write("plain.yml", "name: Plain")

        val template = ownTemplates().single()

        assertNull(template.displayDescription("en"))
        assertTrue(template.folderStructure("en").isEmpty())
    }

    /**
     * Use case: the user has several files; they are offered in the order of their names, and files of another kind and
     * sub folders are not read.
     */
    @Test
    fun filesAreReadInTheOrderOfTheirNames() {
        write("b.yaml", "name: Second")
        write("a.yml", "name: First")
        write("notes.txt", "name: Not a template")
        Files.createDirectory(directory.resolve("folder.yaml"))

        assertEquals(listOf("First", "Second"), ownTemplates().map { it.name })
    }

    /**
     * Use case: files that are no YAML, hold no mapping, have no name, hold a value of the wrong kind or folders no
     * project can hold are left out and reported; the other templates are offered.
     */
    @Test
    fun unusableFilesAreLeftOutAndReported() {
        val unusable = listOf(
            "name: [unclosed",
            "- name: A list",
            "",
            "description: No name",
            "name: 7",
            "name: Wrong folders\nfolders: Images",
            "name: Folder without name\nfolders:\n  - translations: {}",
            "name: Invalid folder\nfolders:\n  - name: a/b",
            "name: Twice\nfolders:\n  - name: Raw\n  - name: raw",
            "name: Twice translated\nfolders:\n  - name: A\n    translations: {de: X}\n  - name: B\n    translations: {de: x}",
            "name: Wrong translation\ntranslations:\n  de: Text",
        )
        unusable.forEachIndexed { index, content -> write("bad-${index.toString().padStart(2, '0')}.yaml", content) }
        write("good.yaml", "name: Good")

        assertEquals(listOf("Good"), ownTemplates().map { it.name })
        assertEquals(unusable.size, logger.messages(Level.WARN).size)
    }

    /**
     * Use case: the templates folder does not exist yet. Only the built-in templates are offered without a warning, and
     * the folder can be created for the user.
     */
    @Test
    fun missingFolderIsCreatedOnDemand() {
        val folder = directory.resolve("templates")
        val store = ProjectTemplateStore(folder, logger)

        assertEquals(2, store.load().size)
        assertTrue(logger.messages(Level.WARN).isEmpty())
        store.createDirectory()

        assertTrue(Files.isDirectory(folder))
    }
}
