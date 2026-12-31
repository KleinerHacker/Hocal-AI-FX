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

/**
 * Turns a name of the project into one every file system takes, for the files and directories the application writes
 * under the names of media and folders.
 */
internal object FileNames {
    // Leaves room for a number in brackets and an extension within the 255 bytes a file system allows.
    private const val MAX_BYTES = 200
    private const val FORBIDDEN = "/\\:*?\"<>|"

    // The names Windows keeps for its devices, also with an extension.
    private val DEVICE = Regex("(CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9])(\\..*)?", RegexOption.IGNORE_CASE)

    /**
     * [name] as a file or directory name: characters no file system takes become `_`, dots and spaces at the end are
     * dropped, a name of a Windows device gets `_` in front and a long name is shortened. A name of which nothing is
     * left, like `.` or `..`, becomes `_`.
     */
    fun sanitize(name: String): String {
        val replaced = name.map { if (it.isISOControl() || it in FORBIDDEN) '_' else it }.joinToString("").trim()
        val result = shorten(replaced.trimEnd('.', ' ')).trimEnd('.', ' ')
        return when {
            result.isEmpty() -> "_"
            DEVICE.matches(result) -> "_$result"
            else -> result
        }
    }

    // At most MAX_BYTES bytes in UTF-8, without cutting a character apart.
    private fun shorten(name: String): String {
        var bytes = 0
        var end = 0
        while (end < name.length) {
            val codePoint = name.codePointAt(end)
            bytes += String(Character.toChars(codePoint)).toByteArray(Charsets.UTF_8).size
            if (bytes > MAX_BYTES) break
            end += Character.charCount(codePoint)
        }
        return name.substring(0, end)
    }
}
