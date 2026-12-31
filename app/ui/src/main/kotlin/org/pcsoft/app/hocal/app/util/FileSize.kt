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

package org.pcsoft.app.hocal.app.util

import java.util.Locale

private const val STEP = 1024.0

private val UNITS = listOf("KB", "MB", "GB", "TB")

/**
 * The size in bytes as a rough figure for the user: below 1 KB the exact number of bytes, above it one decimal in the
 * largest fitting unit, marked as approximate by `≈`. A unit is 1024 of the one before.
 *
 * @param locale the locale of the decimal separator
 */
internal fun Long.toFileSize(locale: Locale = Locale.getDefault()): String {
    if (this < STEP) return "$this B"
    var value = this / STEP
    var unit = 0
    // Rounded to one decimal before the comparison, so "1024.0 KB" never appears.
    while (unit < UNITS.lastIndex && Math.round(value * 10) / 10.0 >= STEP) {
        value /= STEP
        unit++
    }
    return String.format(locale, "≈ %.1f %s", value, UNITS[unit])
}
