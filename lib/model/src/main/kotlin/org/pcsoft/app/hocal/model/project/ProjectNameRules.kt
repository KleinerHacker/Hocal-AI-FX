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

package org.pcsoft.app.hocal.model.project

import java.util.Locale

/**
 * The rules for the names and extensions of a project, the same ones `manifest.schema.json` describes.
 */
object ProjectNameRules {

    private const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"
    private const val LINE_TERMINATORS = "\n\r\u0085\u2028\u2029"
    private val EXTENSION =
        Regex("[a-z0-9]{${ProjectFileFormat.EXTENSION_MIN_LENGTH},${ProjectFileFormat.EXTENSION_MAX_LENGTH}}")

    /**
     * Whether [name] may be the display name of a project, a folder or a media file: 1 to
     * [ProjectFileFormat.NAME_MAX_LENGTH] characters, no white space at the start or the end, no line break and
     * none of `/ \ : * ? " < > |`.
     */
    fun isValidName(name: String): Boolean =
        name.isNotEmpty() &&
            name.codePointCount(0, name.length) <= ProjectFileFormat.NAME_MAX_LENGTH &&
            name == name.trim() &&
            name.none { it in FORBIDDEN_CHARACTERS || it in LINE_TERMINATORS }

    /**
     * Whether [extension] may be the file extension of a history entry: lower case letters and digits, without
     * the leading dot.
     */
    fun isValidExtension(extension: String): Boolean = EXTENSION.matches(extension)

    /**
     * The form of [name] two siblings are compared by: names that differ in their case only are the same.
     */
    fun comparisonKey(name: String): String = name.uppercase(Locale.ROOT).lowercase(Locale.ROOT)
}
