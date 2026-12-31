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
import java.math.BigInteger

/**
 * The problems of one reading: [YamlFile] hands the list to the deserializers as an attribute of the reader, and they add
 * one text per value they cannot use.
 */
internal object YamlProblems {
    /** The name of the attribute of the reader that holds the list. */
    const val ATTRIBUTE = "org.pcsoft.app.hocal.app.data.problems"

    /** Adds [problem] to the list of the running reading. */
    @Suppress("UNCHECKED_CAST")
    fun add(ctxt: DeserializationContext, problem: String) {
        (ctxt.getAttribute(ATTRIBUTE) as MutableList<String>).add(problem)
    }

    /** The keys that lead to the value the parser stands on, for instance `general.maxOpenRecent`. */
    fun key(p: JsonParser): String =
        p.streamReadContext().pathAsPointer().toString().removePrefix("/").replace('/', '.')
}

/**
 * The deserializer of one field of a data class that is read tolerantly: a value that cannot be used gives `null`, so the
 * caller takes the default, and is reported; the rest of the document is read on. A key without a value is a missing key
 * and reported by nobody.
 *
 * @param expected what the value has to be, for the report
 */
internal abstract class LenientDeserializer<T : Any>(private val expected: String) : ValueDeserializer<T>() {

    final override fun deserialize(p: JsonParser, ctxt: DeserializationContext): T? {
        val result = value(p, ctxt)
        if (result == null) {
            val text = p.valueAsString.orEmpty()
            YamlProblems.add(ctxt, "Value $text of key '${YamlProblems.key(p)}' is not $expected, the default is used")
            p.skipChildren()
        }
        return result
    }

    /** The value the parser stands on; `null`, without consuming anything, if it cannot be used. */
    protected abstract fun value(p: JsonParser, ctxt: DeserializationContext): T?
}

/** A finite number. */
internal class NumberDeserializer : LenientDeserializer<Double>("a number") {
    override fun value(p: JsonParser, ctxt: DeserializationContext): Double? =
        if (p.currentToken().isNumeric) p.doubleValue.takeIf { it.isFinite() } else null
}

/** A whole number of any size, so that one beyond the largest `Int` can be limited. */
internal class IntegerDeserializer : LenientDeserializer<BigInteger>("a whole number") {
    override fun value(p: JsonParser, ctxt: DeserializationContext): BigInteger? =
        if (p.currentToken() == JsonToken.VALUE_NUMBER_INT) p.bigIntegerValue else null
}

/** `true` or `false`. */
internal class FlagDeserializer : LenientDeserializer<Boolean>("true or false") {
    override fun value(p: JsonParser, ctxt: DeserializationContext): Boolean? = when (p.currentToken()) {
        JsonToken.VALUE_TRUE -> true
        JsonToken.VALUE_FALSE -> false
        else -> null
    }
}

/** Reads a text. */
internal class TextDeserializer : LenientDeserializer<String>("a text") {
    override fun value(p: JsonParser, ctxt: DeserializationContext): String? =
        if (p.currentToken() == JsonToken.VALUE_STRING) p.string else null
}

/** A list of texts; an entry that is no text or is blank is left out and reported. */
internal class TextListDeserializer : LenientDeserializer<List<String>>("a list") {
    override fun value(p: JsonParser, ctxt: DeserializationContext): List<String>? {
        if (p.currentToken() != JsonToken.START_ARRAY) return null
        val key = YamlProblems.key(p)
        val texts = mutableListOf<String>()
        while (p.nextToken() != JsonToken.END_ARRAY) {
            val text = if (p.currentToken() == JsonToken.VALUE_STRING) p.string.takeIf { it.isNotBlank() } else null
            if (text == null) {
                val entry = p.valueAsString.orEmpty()
                YamlProblems.add(ctxt, "Entry $entry of key '$key' is not a text and is left out")
                p.skipChildren()
            } else {
                texts += text
            }
        }
        return texts
    }
}

/**
 * A section of a document, read into the data class [type]; a value that is no mapping is reported once and leaves all
 * values of the section missing.
 */
internal abstract class SectionDeserializer<T : Any>(private val type: Class<T>) : LenientDeserializer<T>("a mapping") {
    override fun value(p: JsonParser, ctxt: DeserializationContext): T? =
        if (p.currentToken() == JsonToken.START_OBJECT) ctxt.readValue(p, type) else null
}
