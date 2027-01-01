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

package org.pcsoft.app.hocal.externaltools

/** The platforms software can be installed for; these are the platforms of the releases. */
enum class ToolPlatform {
    /** Linux on a 64 bit x86 processor. */
    LINUX_X64,

    /** Windows on a 64 bit x86 processor. */
    WINDOWS_X64;

    companion object {
        /** The platform the application runs on, or `null` if nothing can be installed for it. */
        val current: ToolPlatform?
            get() = of(System.getProperty("os.name"), System.getProperty("os.arch"))

        internal fun of(osName: String, architecture: String): ToolPlatform? {
            if (architecture.lowercase() !in setOf("amd64", "x86_64")) return null
            val name = osName.lowercase()
            return when {
                name.startsWith("linux") -> LINUX_X64
                name.startsWith("windows") -> WINDOWS_X64
                else -> null
            }
        }
    }
}
