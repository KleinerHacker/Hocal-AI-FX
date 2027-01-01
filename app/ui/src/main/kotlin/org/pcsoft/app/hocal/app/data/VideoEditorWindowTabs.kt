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
 * The chosen tabs of the video window. Only the upper bar on the right has more than one tab, so only its choice is
 * remembered.
 *
 * @property rightTop the id of the chosen tab of the upper bar on the right
 */
data class VideoEditorWindowTabs(
    @get:JsonProperty("rightTop") val rightTop: String = FILTERS,
) {

    /** The ids of the tabs and their reading. */
    companion object {
        /** The id of the tab of the filters. */
        const val FILTERS = "filters"

        /** The id of the tab of the AI functions. */
        const val AI = "ai"

        /** Reads the tabs; a missing or unknown tab has its default. */
        internal fun of(document: VideoEditorTabsDocument?, problems: MutableList<String>): VideoEditorWindowTabs {
            val rightTop = document?.rightTop ?: return VideoEditorWindowTabs()
            if (rightTop == FILTERS || rightTop == AI) return VideoEditorWindowTabs(rightTop)
            problems += "Value $rightTop of key 'videoEditorWindow.tabs.rightTop' is no tab, the default is used"
            return VideoEditorWindowTabs()
        }
    }
}
