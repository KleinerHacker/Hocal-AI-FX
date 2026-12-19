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

package org.pcsoft.app.hocal.model.storage.internal

import org.pcsoft.app.hocal.model.project.ProjectContainer
import java.util.UUID

/**
 * The ZIP entries of everything below this container, `manifest.yaml` not included: every entry name in
 * writing order, mapped to the id of the history entry whose content it holds, or to `null` for a directory.
 */
internal fun ProjectContainer.zipEntries(): Map<String, UUID?> =
    LinkedHashMap<String, UUID?>().also { collectZipEntries("", it) }

private fun ProjectContainer.collectZipEntries(path: String, entries: MutableMap<String, UUID?>) {
    for (folder in folders) {
        val folderPath = "$path${folder.id}/"
        entries[folderPath] = null
        folder.collectZipEntries(folderPath, entries)
    }
    for (medium in media) {
        val mediaPath = "$path${medium.id}/"
        entries[mediaPath] = null
        for (version in medium.history) {
            entries["$mediaPath${version.id}.${version.extension}"] = version.id
        }
    }
}
