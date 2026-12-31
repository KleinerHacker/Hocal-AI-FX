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

import org.pcsoft.app.hocal.model.project.ProjectFileFormat

/**
 * Bounds of a project file. They keep a crafted file from exhausting memory or disk, and writing applies
 * the same ones, so that nothing is written that could not be read again.
 *
 * @property maxEntries Largest number of ZIP entries, directories and `manifest.yaml` included. Thumbnails do not
 * count: there is at most one per version, so they are bounded along with the versions.
 * @property maxManifestSize Largest size of `manifest.yaml` in bytes, at most [ProjectFileFormat.MANIFEST_MAX_SIZE].
 * @property maxMediaSize Largest size of one media file version in bytes.
 * @property maxThumbnailSize Largest size of one thumbnail in bytes.
 */
data class StorageLimits(
    val maxEntries: Int = 100_000,
    val maxManifestSize: Int = ProjectFileFormat.MANIFEST_MAX_SIZE,
    val maxMediaSize: Int = 512 * 1024 * 1024,
    val maxThumbnailSize: Int = 1024 * 1024,
) {
    init {
        val limits = listOf(maxEntries, maxManifestSize, maxMediaSize, maxThumbnailSize)
        require(limits.all { it in 1 until Int.MAX_VALUE }) {
            "Every limit must be positive and smaller than Int.MAX_VALUE"
        }
        require(maxManifestSize <= ProjectFileFormat.MANIFEST_MAX_SIZE) {
            "${ProjectFileFormat.MANIFEST_ENTRY_NAME} cannot be read beyond " +
                "${ProjectFileFormat.MANIFEST_MAX_SIZE} bytes"
        }
    }
}
