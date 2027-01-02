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
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer
import tools.jackson.databind.annotation.JsonDeserialize

/**
 * The data of a history entry that was cut out of the time of another version of a video. It is a read-only value
 * object: it never changes after its creation, so it has no FX model.
 *
 * @property startMillis Where the kept part begins in the version that was cut, in milliseconds, at least 0.
 * @property endMillis Where the kept part ends in the version that was cut, in milliseconds, behind [startMillis].
 * @throws IllegalArgumentException if a value is below its minimum.
 */
@JsonPropertyOrder("startMillis", "endMillis")
data class TrimEntryData @JsonCreator constructor(
    @JsonProperty("startMillis", required = true) @JsonDeserialize(using = MillisDeserializer::class)
    val startMillis: Long,
    @JsonProperty("endMillis", required = true) @JsonDeserialize(using = MillisDeserializer::class)
    val endMillis: Long,
) : HistoryEntryData {

    init {
        require(startMillis >= 0) { "The start of a trim must not be negative: $startMillis" }
        require(endMillis > startMillis) { "The end of a trim must lie behind its start: $startMillis to $endMillis" }
    }
}

/** Reads milliseconds from a whole number only; Jackson on its own would take text and fractions too. */
internal class MillisDeserializer : ValueDeserializer<Long>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): Long =
        if (p.currentToken() == JsonToken.VALUE_NUMBER_INT) {
            p.longValue
        } else {
            ctxt.reportInputMismatch(Long::class.javaObjectType, "Expected a whole number, got ${p.currentToken()}")
        }
}
