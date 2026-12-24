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

package org.pcsoft.app.hocal.app.data

import tools.jackson.databind.JsonNode

/**
 * One mapping of a YAML document, read value by value: a value that is missing gives `null` silently, a value that is
 * unusable gives `null` too and one that lies outside of its limits is limited; the last two are collected in
 * [problems]. The caller replaces `null` by the default.
 *
 * @param node the mapping; `null` for a mapping that is missing, so that every value of it is missing
 * @param path the keys that lead to the mapping, empty for the root
 * @property problems one text per unusable or limited value of the whole document
 */
internal class YamlSection(
    private val node: JsonNode?,
    private val path: String = "",
    val problems: MutableList<String> = mutableListOf(),
) {

    /** The mapping under [name]. */
    fun section(name: String): YamlSection =
        YamlSection(value(name, "a mapping") { it.takeIf(JsonNode::isObject) }, key(name), problems)

    /** The finite number under [name], limited to [minimum] and [maximum]. */
    fun number(name: String, minimum: Double = -Double.MAX_VALUE, maximum: Double = Double.MAX_VALUE): Double? {
        val number = value(name, "a number") { node -> node.takeIf { it.isNumber }?.doubleValue()?.takeIf(Double::isFinite) }
            ?: return null
        return number.coerceIn(minimum, maximum).also { if (it != number) limited(name, number, it) }
    }

    /** The whole number under [name], at least [minimum]; a number beyond the largest `Int` is limited to it. */
    fun integer(name: String, minimum: Int): Int? {
        val number = value(name, "a whole number") { node -> node.takeIf { it.isIntegralNumber }?.bigIntegerValue() }
            ?: return null
        val result = number.coerceIn(minimum.toBigInteger(), Int.MAX_VALUE.toBigInteger()).toInt()
        if (result.toBigInteger() != number) limited(name, number, result)
        return result
    }

    /** The `true` or `false` under [name]. */
    fun flag(name: String): Boolean? =
        value(name, "true or false") { node -> node.takeIf { it.isBoolean }?.booleanValue() }

    /** The texts of the list under [name]; an entry that is no text or is blank is left out. */
    fun texts(name: String): List<String>? {
        val list = value(name, "a list") { it.takeIf(JsonNode::isArray) } ?: return null
        return list.values().mapNotNull { entry ->
            val text = if (entry.isString) entry.stringValue().takeIf { it.isNotBlank() } else null
            if (text == null) problems += "Entry $entry of key '${key(name)}' is not a text and is left out"
            text
        }
    }

    /** Reports that the value of [name] was not taken as it is. */
    fun report(name: String, problem: String) {
        problems += "Key '${key(name)}': $problem"
    }

    private fun key(name: String) = if (path.isEmpty()) name else "$path.$name"

    // Every limited value is reported in the same words.
    private fun limited(name: String, value: Any, result: Any) {
        problems += "Value $value of key '${key(name)}' is outside of its limits and is limited to $result"
    }

    private fun <T : Any> value(name: String, expected: String, convert: (JsonNode) -> T?): T? {
        val entry = node?.get(name) ?: return null
        val result = convert(entry)
        if (result == null) problems += "Value $entry of key '${key(name)}' is not $expected, the default is used"
        return result
    }
}
