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

package org.pcsoft.app.hocal.fx.model

import org.pcsoft.app.hocal.model.project.ProjectContainer
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.internal.allFolders
import org.pcsoft.app.hocal.model.project.internal.allMedia
import java.util.UUID

/**
 * The content of one type of media files.
 *
 * @property type the file extension in lower case; `jpeg` counts as `jpg` and `tiff` as `tif`
 * @property count how many files of the type there are
 * @property size their size in bytes
 */
data class TypeStatistics(val type: String, val count: Int, val size: Long)

/**
 * What a folder or the project holds, everything below it included.
 *
 * @property folderCount the folders below it, at any depth
 * @property mediaCount the media files
 * @property versionCount the versions of all media files
 * @property currentSize the size of the current versions in bytes
 * @property totalSize the size of all versions in bytes
 * @property currentTypes the media files by the type of their current version, ordered by type
 * @property versionTypes all versions by their type, ordered by type
 */
data class FolderStatistics(
    val folderCount: Int,
    val mediaCount: Int,
    val versionCount: Int,
    val currentSize: Long,
    val totalSize: Long,
    val currentTypes: List<TypeStatistics>,
    val versionTypes: List<TypeStatistics>,
) {
    internal companion object {
        private val ALIASES = mapOf("jpeg" to "jpg", "tiff" to "tif")

        // Counts what lies below [container]; [sizeOf] gives the size of the content of a history entry.
        fun of(container: ProjectContainer, sizeOf: (UUID) -> Long): FolderStatistics {
            val media = container.allMedia()
            val versions = media.flatMap { it.history }
            val current = byType(media.mapNotNull { it.history.lastOrNull() }, sizeOf)
            val all = byType(versions, sizeOf)
            return FolderStatistics(
                folderCount = container.allFolders().size,
                mediaCount = media.size,
                versionCount = versions.size,
                currentSize = current.sumOf { it.size },
                totalSize = all.sumOf { it.size },
                currentTypes = current,
                versionTypes = all,
            )
        }

        private fun byType(entries: List<HistoryEntry>, sizeOf: (UUID) -> Long): List<TypeStatistics> =
            entries.groupBy { ALIASES[it.extension] ?: it.extension }
                .map { (type, ofType) -> TypeStatistics(type, ofType.size, ofType.sumOf { sizeOf(it.id) }) }
                .sortedBy { it.type }
    }
}
