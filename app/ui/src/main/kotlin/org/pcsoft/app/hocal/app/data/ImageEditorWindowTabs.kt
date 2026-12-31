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
 * The chosen tabs of the image editor window. Only the upper bar on the right has more than one tab, so only its choice
 * is remembered.
 *
 * @property rightTop the id of the chosen tab of the upper bar on the right
 */
data class ImageEditorWindowTabs(
    @get:JsonProperty("rightTop") val rightTop: String = FILTERS,
) {

    companion object {
        /** The id of the tab of the filters. */
        const val FILTERS = "filters"

        /** The id of the tab of the AI functions. */
        const val AI = "ai"

        /** Reads the tabs; a missing or unknown tab has its default. */
        internal fun of(document: ImageEditorTabsDocument?, problems: MutableList<String>): ImageEditorWindowTabs {
            val rightTop = document?.rightTop ?: return ImageEditorWindowTabs()
            if (rightTop == FILTERS || rightTop == AI) return ImageEditorWindowTabs(rightTop)
            problems += "Value $rightTop of key 'imageEditorWindow.tabs.rightTop' is no tab, the default is used"
            return ImageEditorWindowTabs()
        }
    }
}
