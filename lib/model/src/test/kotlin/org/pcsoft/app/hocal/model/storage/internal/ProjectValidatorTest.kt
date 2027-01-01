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

package org.pcsoft.app.hocal.model.storage.internal

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.model.project.manifest.ManifestReader
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException

/**
 * Tests of [ProjectValidator].
 */
class ProjectValidatorTest {

    private fun example(name: String) =
        ProjectValidatorTest::class.java.getResourceAsStream("/org/pcsoft/app/hocal/model/project/$name")!!

    private fun assertInvalid(change: Project.() -> Unit) {
        val project = TestProjects.project().apply(change)

        assertThrows(InvalidProjectFileException::class.java) { ProjectValidator.validate(project) }
    }

    /**
     * Use case: the reference project and an empty project are valid.
     */
    @Test
    fun `valid projects pass`() {
        assertDoesNotThrow { ProjectValidator.validate(TestProjects.project()) }
        assertDoesNotThrow { ProjectValidator.validate(Project()) }
    }

    /**
     * Use case: the examples that pass the schema but use a name or an id twice, whose first entry is no
     * `original` or whose later entry is one, are refused.
     */
    @ParameterizedTest
    @ValueSource(
        strings = [
            "semantic/duplicate-name.yaml",
            "semantic/duplicate-uuid.yaml",
            "semantic/first-entry-not-original.yaml",
            "semantic/later-entry-original.yaml",
        ],
    )
    fun `semantic examples are refused`(name: String) {
        val project = ManifestReader.read(example(name))

        assertThrows(InvalidProjectFileException::class.java) { ProjectValidator.validate(project) }
    }

    /**
     * Use case: a history has to start with data of type `original`, also in a project built in code.
     */
    @Test
    fun `first history entry has to be original`() {
        assertInvalid { media[0].history[0].data = FilterEntryData(NegativeFilterSettings) }
    }

    /**
     * Use case: only the first entry of a history is the `original`, also in a project built in code.
     */
    @Test
    fun `later history entry must not be original`() {
        assertInvalid { folders[0].media[0].history[1].data = OriginalEntryData }
    }

    /**
     * Use case: a later entry may carry any other data.
     */
    @Test
    fun `later history entry may carry other data`() {
        val project = TestProjects.project()
        project.folders[0].media[0].history[1].data = FilterEntryData(NegativeFilterSettings)

        assertDoesNotThrow { ProjectValidator.validate(project) }
    }

    /**
     * Use case: the name of a folder and of a media file follows the name rules.
     */
    @Test
    fun `invalid names are refused`() {
        assertInvalid { folders[0].name = "a/b" }
        assertInvalid { media[0].name = " Sunset" }
    }

    /**
     * Use case: folders side by side, or media files side by side, cannot differ in case only.
     */
    @Test
    fun `sibling names are unique regardless of case`() {
        assertInvalid { folders.add(ProjectFolder(name = "PORTRAITS")) }
        assertInvalid {
            media.add(ProjectMedia(name = "sunset", history = mutableListOf(HistoryEntry(extension = "png"))))
        }
    }

    /**
     * Use case: a folder and a media file may share a name, and so may entries of different folders.
     */
    @Test
    fun `names may repeat between kinds and folders`() {
        val project = TestProjects.project()
        project.folders[0].name = "Sunset"
        project.folders[0].media[0].name = "Sunset"

        assertDoesNotThrow { ProjectValidator.validate(project) }
    }

    /**
     * Use case: one id is used once in the whole project, whatever it names.
     */
    @Test
    fun `ids are unique across folders, media and history`() {
        assertInvalid { media[0].id = TestProjects.PORTRAITS }
        assertInvalid { media[0].history[0].id = TestProjects.ANNA }
    }

    /**
     * Use case: a folder that contains itself is refused instead of being walked for ever.
     */
    @Test
    fun `folder cycle is refused`() {
        assertInvalid { folders[0].folders.add(folders[0]) }
    }

    /**
     * Use case: a media file has 1 to 1000 history entries.
     */
    @Test
    fun `history size is limited`() {
        assertInvalid { media[0].history.clear() }
        assertInvalid {
            val history = media[0].history
            repeat(1000) { history.add(HistoryEntry(extension = "png", data = FilterEntryData(NegativeFilterSettings))) }
        }
    }

    /**
     * Use case: an extension consists of lower case letters and digits.
     */
    @Test
    fun `invalid extension is refused`() {
        assertInvalid { media[0].history[0].extension = "PNG" }
    }

    /**
     * Use case: a `null` a crafted YAML puts into a list is reported as invalid, not as a crash.
     */
    @Test
    fun `null list element is refused`() {
        @Suppress("UNCHECKED_CAST")
        assertInvalid { (folders as MutableList<ProjectFolder?>).add(null) }
    }
}
