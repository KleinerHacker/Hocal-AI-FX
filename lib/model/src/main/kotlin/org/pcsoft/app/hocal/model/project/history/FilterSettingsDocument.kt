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
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer
import tools.jackson.databind.annotation.JsonDeserialize

/**
 * The `settings` mapping of a filter entry as it is read from a manifest: every field any filter has, none of them
 * required. [settingsOf] turns it into the settings class of the filter; a missing field has its default.
 */
internal class FilterSettingsDocument @JsonCreator constructor(
    @param:JsonProperty("threshold") @param:JsonDeserialize(using = NumberValueDeserializer::class)
    val threshold: Double? = null,
    @param:JsonProperty("inverted") @param:JsonDeserialize(using = FlagDeserializer::class)
    val inverted: Boolean? = null,
    @param:JsonProperty("light") @param:JsonDeserialize(using = TextDeserializer::class)
    val light: String? = null,
    @param:JsonProperty("dark") @param:JsonDeserialize(using = TextDeserializer::class)
    val dark: String? = null,
    @param:JsonProperty("red") @param:JsonDeserialize(using = NumberValueDeserializer::class)
    val red: Double? = null,
    @param:JsonProperty("green") @param:JsonDeserialize(using = NumberValueDeserializer::class)
    val green: Double? = null,
    @param:JsonProperty("blue") @param:JsonDeserialize(using = NumberValueDeserializer::class)
    val blue: Double? = null,
) {
    /**
     * The settings of the filter [filterId].
     *
     * @throws IllegalArgumentException if there is no such filter, a field belongs to another filter or a value is not
     * allowed.
     */
    fun settingsOf(filterId: String): FilterSettings = when (filterId) {
        NegativeFilterSettings.ID -> {
            requireNoneOf(filterId, blackWhiteValues() + grayscaleValues())
            NegativeFilterSettings
        }
        BlackWhiteFilterSettings.ID -> {
            requireNoneOf(filterId, grayscaleValues())
            BlackWhiteFilterSettings(
                threshold ?: BlackWhiteFilterSettings.DEFAULT_THRESHOLD,
                inverted ?: false,
                light ?: BlackWhiteFilterSettings.DEFAULT_LIGHT,
                dark ?: BlackWhiteFilterSettings.DEFAULT_DARK,
            )
        }
        GrayscaleFilterSettings.ID -> {
            requireNoneOf(filterId, blackWhiteValues())
            GrayscaleFilterSettings(
                red ?: GrayscaleFilterSettings.DEFAULT_WEIGHT,
                green ?: GrayscaleFilterSettings.DEFAULT_WEIGHT,
                blue ?: GrayscaleFilterSettings.DEFAULT_WEIGHT,
            )
        }
        else -> throw IllegalArgumentException("Unknown filter: $filterId")
    }

    private fun blackWhiteValues(): List<Any?> = listOf(threshold, inverted, light, dark)

    private fun grayscaleValues(): List<Any?> = listOf(red, green, blue)

    // A setting of another filter is a fault of the manifest.
    private fun requireNoneOf(filterId: String, values: List<Any?>) =
        require(values.all { it == null }) { "Settings of another filter for $filterId" }
}

/** Reads a [Double] from a number only. */
internal class NumberValueDeserializer : ValueDeserializer<Double>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): Double =
        if (p.currentToken() == JsonToken.VALUE_NUMBER_INT || p.currentToken() == JsonToken.VALUE_NUMBER_FLOAT) {
            p.doubleValue
        } else {
            ctxt.reportInputMismatch(Double::class.java, "Expected a number, got ${p.currentToken()}")
        }
}

/** Reads a [Boolean] from `true` or `false` only. */
internal class FlagDeserializer : ValueDeserializer<Boolean>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): Boolean =
        when (p.currentToken()) {
            JsonToken.VALUE_TRUE -> true
            JsonToken.VALUE_FALSE -> false
            else -> ctxt.reportInputMismatch(Boolean::class.java, "Expected true or false, got ${p.currentToken()}")
        }
}
