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

import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer

/**
 * Reads a text of a project template: only a text that is not blank is one, so a number or a flag makes the template
 * unusable instead of turning into a text.
 */
internal class StrictTextDeserializer : ValueDeserializer<String>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): String {
        if (p.currentToken() != JsonToken.VALUE_STRING || p.string.isBlank()) {
            return ctxt.reportInputMismatch(String::class.java, "A text is expected")
        }
        return p.string
    }
}
