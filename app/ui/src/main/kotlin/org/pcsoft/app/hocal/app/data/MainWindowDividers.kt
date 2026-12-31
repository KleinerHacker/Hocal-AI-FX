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

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The positions of the dividers of the main window.
 *
 * @property treeGallery position of the divider between the project tree and the gallery, from `0.0` to `1.0` of the
 * width of the split pane
 */
data class MainWindowDividers(
    @get:JsonProperty("treeGallery") val treeGallery: Double = DEFAULT_TREE_GALLERY,
) {

    companion object {
        /** Default position of the divider between the project tree and the gallery. */
        const val DEFAULT_TREE_GALLERY = 0.25

        /** Reads the dividers; a missing or unusable position has its default. */
        internal fun of(document: DividersDocument?, problems: MutableList<String>) = MainWindowDividers(
            treeGallery = document?.treeGallery
                ?.limited("mainWindow.dividers.treeGallery", problems, 0.0, 1.0) ?: DEFAULT_TREE_GALLERY,
        )
    }
}
