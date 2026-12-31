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

import java.math.BigInteger

/** The number limited to [minimum] and [maximum]; a limited one is reported in [problems] under [key]. */
internal fun Double.limited(
    key: String,
    problems: MutableList<String>,
    minimum: Double = -Double.MAX_VALUE,
    maximum: Double = Double.MAX_VALUE,
): Double = coerceIn(minimum, maximum).also { if (it != this) problems += limitedProblem(key, this, it) }

/** The whole number limited to at least [minimum] and to the largest `Int`, reported like the other [limited]. */
internal fun BigInteger.limited(
    key: String,
    problems: MutableList<String>,
    minimum: Int,
    maximum: Int = Int.MAX_VALUE,
): Int {
    val result = coerceIn(minimum.toBigInteger(), maximum.toBigInteger()).toInt()
    if (result.toBigInteger() != this) problems += limitedProblem(key, this, result)
    return result
}

// Every limited value is reported in the same words.
private fun limitedProblem(key: String, value: Any, result: Any): String =
    "Value $value of key '$key' is outside of its limits and is limited to $result"
