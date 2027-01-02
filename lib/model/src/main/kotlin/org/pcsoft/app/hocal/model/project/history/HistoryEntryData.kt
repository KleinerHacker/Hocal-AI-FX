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

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo

/**
 * The concrete data of one history entry, beyond what every entry has. `type` discriminates the kind purely
 * on the wire; it is not a property of this interface or of any implementation, Jackson reads and
 * writes it on its own from the [JsonSubTypes.Type] mapping below. There is no runtime registration of
 * further kinds, so a `type` nobody registered here is a structural fault and fails to read.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes(
    JsonSubTypes.Type(value = OriginalEntryData::class, name = "original"),
    JsonSubTypes.Type(value = FilterEntryData::class, name = "filter"),
    JsonSubTypes.Type(value = CropEntryData::class, name = "crop"),
    JsonSubTypes.Type(value = TrimEntryData::class, name = "trim"),
)
interface HistoryEntryData
