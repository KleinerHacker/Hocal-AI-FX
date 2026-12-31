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

import org.pcsoft.app.hocal.model.project.ProjectContainer
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.MissingThumbnails

/**
 * The versions of all media below this container [store] holds no thumbnail for.
 */
fun ProjectContainer.missingThumbnails(store: MediaStore): MissingThumbnails =
    MissingThumbnails(versions().filterNot { store.hasThumbnail(it.id) }.toList())

private fun ProjectContainer.versions(): Sequence<HistoryEntry> =
    folders.asSequence().flatMap { it.versions() } + media.asSequence().flatMap { it.history }

/**
 * The ZIP entries of everything below this container, `manifest.yaml` not included: every entry name in
 * writing order, mapped to what the entry holds. Every version is followed by its thumbnail, which the ZIP does not
 * have to hold. The name of a thumbnail is listed without its kind, which belongs to the content.
 */
internal fun ProjectContainer.zipEntries(): Map<String, ZipContent> =
    LinkedHashMap<String, ZipContent>().also { collectZipEntries("", it) }

private fun ProjectContainer.collectZipEntries(path: String, entries: MutableMap<String, ZipContent>) {
    for (folder in folders) {
        val folderPath = "$path${folder.id}/"
        entries[folderPath] = ZipContent.Directory
        folder.collectZipEntries(folderPath, entries)
    }
    for (medium in media) {
        val mediaPath = "$path${medium.id}/"
        entries[mediaPath] = ZipContent.Directory
        for (version in medium.history) {
            // An extension has no dot, so the name of a version is never the one of a thumbnail.
            entries["$mediaPath${version.id}.${version.extension}"] = ZipContent.Version(version.id)
            entries["$mediaPath${version.id}${ProjectFileFormat.THUMBNAIL_INFIX}"] = ZipContent.Thumbnail(version.id)
        }
    }
}
