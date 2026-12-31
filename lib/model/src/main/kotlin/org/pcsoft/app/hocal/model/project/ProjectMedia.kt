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

package org.pcsoft.app.hocal.model.project

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.util.UUID

/**
 * One media file of the project tree, with its full history of versions.
 *
 * @property id UUID of the media file; mapped in the ZIP to a directory named by this UUID.
 * @property name Display name of the media file, without extension; the extension is stored per history entry.
 * @property history Versions of the media file, ordered by time; the last entry is the current version.
 */
@JsonPropertyOrder("id", "name", "history")
data class ProjectMedia @JsonCreator constructor(
    @JsonProperty("id", required = true) var id: UUID = UUID.randomUUID(),
    @JsonProperty("name", required = true) var name: String = "",
    @JsonProperty("history", required = true) var history: MutableList<HistoryEntry> = mutableListOf(),
)
