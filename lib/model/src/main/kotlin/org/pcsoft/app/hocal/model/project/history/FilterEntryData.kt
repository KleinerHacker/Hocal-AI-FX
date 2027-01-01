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

/**
 * The data of a history entry a filter produced. It is a read-only value object: it never changes after its
 * creation, so it has no FX model.
 *
 * @param settings The settings the filter was applied with; their class says which filter it was.
 */
@JsonPropertyOrder("filterId", "settings")
class FilterEntryData(
    /** The settings the filter was applied with; an empty object for a filter without settings. */
    @get:JsonProperty("settings")
    @get:JsonInclude(JsonInclude.Include.CUSTOM, valueFilter = NoValuesFilter::class)
    val settings: FilterSettings,
) : HistoryEntryData {

    /** Id of the filter that produced the version. */
    @get:JsonProperty("filterId")
    val filterId: String get() = settings.filterId

    override fun equals(other: Any?): Boolean =
        this === other || other is FilterEntryData && settings == other.settings

    override fun hashCode(): Int = settings.hashCode()

    override fun toString(): String = "FilterEntryData(settings=$settings)"

    private companion object {

        /**
         * Creates the data read from a manifest, where missing or `null` [settings] mean that no field is set. Only
         * values of the right type are accepted; Jackson on its own would turn a number into text and back.
         */
        @JvmStatic
        @JsonCreator
        fun fromManifest(
            @JsonProperty("filterId", required = true)
            @JsonDeserialize(using = TextDeserializer::class)
            filterId: String,
            @JsonProperty("settings")
            settings: FilterSettingsDocument?,
        ): FilterEntryData = FilterEntryData((settings ?: FilterSettingsDocument()).settingsOf(filterId))
    }
}

/** A value that equals it is not written: a filter without settings has no `settings` mapping in the manifest. */
internal class NoValuesFilter {

    override fun equals(other: Any?): Boolean = other is FilterSettings && other.hasNoValues()

    override fun hashCode(): Int = 0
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
