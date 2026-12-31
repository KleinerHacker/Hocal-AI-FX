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
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer
import tools.jackson.databind.annotation.JsonDeserialize
import java.util.Collections

/**
 * The data of a history entry a filter produced. It is a read-only value object: it never changes after its
 * creation, so it has no FX model.
 *
 * @param filterId id of the filter that produced the version, not empty.
 * @param settings settings the filter was applied with, as text by their names; the map is copied.
 * @throws IllegalArgumentException if [filterId] is empty or a setting has no value.
 */
@JsonPropertyOrder("filterId", "settings")
class FilterEntryData(filterId: String, settings: Map<String, String> = emptyMap()) : HistoryEntryData {

    /** Id of the filter that produced the version. */
    @get:JsonProperty("filterId")
    val filterId: String = filterId

    /** Settings the filter was applied with, by their names; unmodifiable and empty if there are none. */
    @get:JsonProperty("settings")
    @get:JsonInclude(JsonInclude.Include.NON_EMPTY)
    val settings: Map<String, String> = Collections.unmodifiableMap(LinkedHashMap(settings))

    init {
        require(filterId.isNotEmpty()) { "The id of a filter must not be empty" }
        // Java callers and the manifest can hand over null values despite the Kotlin type.
        require((this.settings as Map<String, Any?>).values.none { it == null }) { "A filter setting needs a value" }
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is FilterEntryData && filterId == other.filterId && settings == other.settings

    override fun hashCode(): Int = 31 * filterId.hashCode() + settings.hashCode()

    override fun toString(): String = "FilterEntryData(filterId=$filterId, settings=$settings)"

    private companion object {

        /**
         * Creates the data read from a manifest, where missing or `null` [settings] mean none. Only text is
         * accepted; Jackson on its own would turn a number or a boolean into text.
         */
        @JvmStatic
        @JsonCreator
        fun fromManifest(
            @JsonProperty("filterId", required = true)
            @JsonDeserialize(using = TextDeserializer::class)
            filterId: String,
            @JsonProperty("settings")
            @JsonDeserialize(contentUsing = TextDeserializer::class)
            settings: Map<String, String>?,
        ): FilterEntryData = FilterEntryData(filterId, settings ?: emptyMap())
    }
}

/** Reads a [String] from a text value only. */
internal class TextDeserializer : ValueDeserializer<String>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): String =
        if (p.currentToken() == JsonToken.VALUE_STRING) {
            p.string
        } else {
            ctxt.reportInputMismatch(String::class.java, "Expected text, got ${p.currentToken()}")
        }
}
