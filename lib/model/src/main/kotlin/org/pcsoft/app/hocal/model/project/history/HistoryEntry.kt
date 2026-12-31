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

package org.pcsoft.app.hocal.model.project.history

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import org.pcsoft.app.hocal.resources.AppClock
import java.time.Instant
import java.util.UUID

/**
 * One version of a media file.
 *
 * @property id UUID of this history entry; mapped in the ZIP to the file `<id>.<extension>` inside
 * the directory of its media file.
 * @property extension File extension of this version, without the leading dot.
 * @property created Point in time this version was created.
 * @property data Everything beyond the fields every entry has; its type says what produced the version.
 * @property name Name of this version, free text and possibly empty; an empty name is not written to the manifest.
 */
@JsonPropertyOrder("id", "extension", "created", "name", "data")
data class HistoryEntry(
    @JsonProperty("id", required = true) var id: UUID = UUID.randomUUID(),
    @JsonProperty("extension", required = true) var extension: String = "",
    @JsonProperty("created", required = true) var created: Instant = AppClock.now(),
    @JsonProperty("data", required = true) var data: HistoryEntryData = OriginalEntryData,
    @JsonProperty("name") @JsonInclude(JsonInclude.Include.NON_EMPTY) var name: String = "",
) {

    private companion object {

        /**
         * Creates an entry read from a manifest. A missing or `null` [name] arrives as `null`, which the
         * constructor does not accept, so it becomes the empty name here.
         */
        @JvmStatic
        @JsonCreator
        fun fromManifest(
            @JsonProperty("id", required = true) id: UUID,
            @JsonProperty("extension", required = true) extension: String,
            @JsonProperty("created", required = true) created: Instant,
            @JsonProperty("data", required = true) data: HistoryEntryData,
            @JsonProperty("name") name: String?,
        ): HistoryEntry = HistoryEntry(id, extension, created, data, name.orEmpty())
    }
}
