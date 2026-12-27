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

package org.pcsoft.app.hocal.model.project.internal

import org.pcsoft.app.hocal.model.project.ProjectContainer
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import java.util.UUID

/**
 * A deep copy of a folder.
 *
 * @property folder the copy; every folder, medium and history entry of it carries a new id
 * @property contentIds the id of every copied history entry of the original, mapped to the id of its copy. The
 * content of the media store is addressed by these ids, so it has to be copied along.
 */
class FolderCopy(val folder: ProjectFolder, val contentIds: Map<UUID, UUID>)

/**
 * Copies this folder with everything below it. Names, extensions, creation times and data of the history entries are
 * kept, every id is new. The original stays untouched.
 */
fun ProjectFolder.deepCopy(): FolderCopy {
    val contentIds = LinkedHashMap<UUID, UUID>()
    return FolderCopy(copyInto(contentIds), contentIds)
}

/** Every folder below this container, at any depth, the container itself not included. */
fun ProjectContainer.allFolders(): List<ProjectFolder> = folders.flatMap { listOf(it) + it.allFolders() }

/** Every medium of this container and of every folder below it. */
fun ProjectContainer.allMedia(): List<ProjectMedia> = media + folders.flatMap { it.allMedia() }

/**
 * The container that holds [folder] directly, this one or a folder below it; `null` if [folder] does not lie below this
 * container. The folder is matched by identity, never by value.
 */
fun ProjectContainer.parentOf(folder: ProjectFolder): ProjectContainer? =
    if (folders.any { it === folder }) this else folders.firstNotNullOfOrNull { it.parentOf(folder) }

private fun ProjectFolder.copyInto(contentIds: MutableMap<UUID, UUID>): ProjectFolder = ProjectFolder(
    name = name,
    folders = folders.mapTo(mutableListOf()) { it.copyInto(contentIds) },
    media = media.mapTo(mutableListOf()) { it.copyInto(contentIds) },
)

private fun ProjectMedia.copyInto(contentIds: MutableMap<UUID, UUID>): ProjectMedia = ProjectMedia(
    name = name,
    history = history.mapTo(mutableListOf()) { entry ->
        entry.copy(id = UUID.randomUUID()).also { contentIds[entry.id] = it.id }
    },
)
