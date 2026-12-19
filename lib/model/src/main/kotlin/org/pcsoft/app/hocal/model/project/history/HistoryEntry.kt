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

package org.pcsoft.app.hocal.model.project.history

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import org.pcsoft.app.hocal.model.internal.AppClock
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
 */
@JsonPropertyOrder("id", "extension", "created", "data")
data class HistoryEntry @JsonCreator constructor(
    @JsonProperty("id", required = true) var id: UUID = UUID.randomUUID(),
    @JsonProperty("extension", required = true) var extension: String = "",
    @JsonProperty("created", required = true) var created: Instant = AppClock.now(),
    @JsonProperty("data", required = true) var data: HistoryEntryData = OriginalEntryData,
)
