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
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The category "General" of the settings.
 *
 * @property openRecent fully qualified names of the opened and the saved project files, newest first
 * @property recentlySaved fully qualified names of the saved project files, newest first
 * @property maxOpenRecent largest number of remembered files per list; 0 remembers none
 */
@JsonPropertyOrder("openRecent", "recentlySaved", "maxOpenRecent")
data class GeneralSettings(
    @get:JsonProperty("openRecent") val openRecent: List<String> = emptyList(),
    @get:JsonProperty("recentlySaved") val recentlySaved: List<String> = emptyList(),
    @get:JsonProperty("maxOpenRecent") val maxOpenRecent: Int = DEFAULT_MAX_OPEN_RECENT,
) {

    companion object {
        /** Default of the largest number of remembered files per list. */
        const val DEFAULT_MAX_OPEN_RECENT = 10

        /** Smallest value of [maxOpenRecent]; there is no upper limit. */
        const val MIN_MAX_OPEN_RECENT = 0

        /** Reads the category; a list that is longer than the maximum is shortened. */
        internal fun of(document: GeneralDocument?, problems: MutableList<String>): GeneralSettings {
            val maximum = document?.maxOpenRecent?.limited("general.maxOpenRecent", problems, MIN_MAX_OPEN_RECENT)
                ?: DEFAULT_MAX_OPEN_RECENT

            fun shortened(name: String, entries: List<String>?): List<String> {
                val list = entries.orEmpty()
                if (list.size > maximum) {
                    problems += "Key 'general.$name': more than $maximum entries, the list is shortened"
                }
                return list.take(maximum)
            }

            return GeneralSettings(
                shortened("openRecent", document?.openRecent),
                shortened("recentlySaved", document?.recentlySaved),
                maximum,
            )
        }
    }
}
