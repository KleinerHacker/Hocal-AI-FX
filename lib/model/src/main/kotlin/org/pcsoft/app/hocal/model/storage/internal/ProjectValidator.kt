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

import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectContainer
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.ProjectNameRules
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import java.util.UUID

/**
 * Checks the rules of a project the JSON Schema cannot express, and the ones it does express, so that a
 * project built in code is held to the same rules as a loaded one.
 */
object ProjectValidator {

    /**
     * Checks [project]: every UUID is unique in the whole project, every name is valid and unique among its
     * sibling folders respectively media files without regard to case, every medium has 1 to
     * [ProjectFileFormat.HISTORY_MAX_SIZE] history entries with a valid extension, and the first one, and only
     * the first one, is the data `original`.
     *
     * @throws InvalidProjectFileException at the first broken rule.
     */
    fun validate(project: Project) {
        checkContainer(project, HashSet())
    }

    private fun checkContainer(container: ProjectContainer, ids: MutableSet<UUID>) {
        checkElements(container.folders)
        checkElements(container.media)
        val folderNames = HashSet<String>()
        for (folder in container.folders) {
            // Checked before the descent, so a folder that contains itself ends here.
            checkId(folder.id, ids)
            checkSiblingName(folder.name, folderNames)
            checkContainer(folder, ids)
        }
        val mediaNames = HashSet<String>()
        for (media in container.media) {
            checkId(media.id, ids)
            checkSiblingName(media.name, mediaNames)
            checkHistory(media, ids)
        }
    }

    private fun checkHistory(media: ProjectMedia, ids: MutableSet<UUID>) {
        checkElements(media.history)
        if (media.history.size !in ProjectFileFormat.HISTORY_MIN_SIZE..ProjectFileFormat.HISTORY_MAX_SIZE) {
            invalid("Media '${media.name}' has ${media.history.size} history entries")
        }
        if (media.history.first().data !is OriginalEntryData) {
            invalid("The first history entry of '${media.name}' is not 'original'")
        }
        if (media.history.drop(1).any { it.data is OriginalEntryData }) {
            invalid("A later history entry of '${media.name}' is 'original'")
        }
        for (entry in media.history) {
            checkId(entry.id, ids)
            if (!ProjectNameRules.isValidExtension(entry.extension)) {
                invalid("Invalid extension '${entry.extension}' in '${media.name}'")
            }
        }
    }

    // A crafted YAML can put `null` into a list, whatever the Kotlin type says.
    private fun checkElements(list: List<Any?>) {
        if (list.any { it == null }) invalid("The project contains an empty list element")
    }

    private fun checkId(id: UUID, ids: MutableSet<UUID>) {
        if (!ids.add(id)) invalid("The id $id is used more than once")
    }

    private fun checkName(name: String) {
        if (!ProjectNameRules.isValidName(name)) invalid("Invalid name '$name'")
    }

    private fun checkSiblingName(name: String, names: MutableSet<String>) {
        checkName(name)
        if (!names.add(ProjectNameRules.comparisonKey(name))) invalid("The name '$name' is used twice side by side")
    }

    private fun invalid(message: String): Nothing = throw InvalidProjectFileException(message)
}
