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

package org.pcsoft.app.hocal.model.project.yaml

import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Reads an [Instant] from an ISO-8601 string only. Jackson's own default `Instant` handling also
 * accepts a plain number as an epoch value regardless of configuration, which would silently turn a
 * structural fault - a number where `project.yaml` requires a timestamp string - into a valid instant
 * instead of failing on it.
 */
internal class StrictInstantDeserializer : ValueDeserializer<Instant>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): Instant {
        if (p.currentToken() != JsonToken.VALUE_STRING) {
            return ctxt.reportInputMismatch(Instant::class.java, "Expected an ISO-8601 timestamp string, got ${p.currentToken()}")
        }
        return try {
            Instant.parse(p.string)
        } catch (e: DateTimeParseException) {
            ctxt.reportInputMismatch(Instant::class.java, "Malformed timestamp '${p.string}': ${e.message}")
        }
    }
}
