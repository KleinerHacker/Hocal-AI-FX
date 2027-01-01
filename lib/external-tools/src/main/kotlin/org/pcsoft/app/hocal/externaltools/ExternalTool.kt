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

/**
 * A piece of software that is not shipped with the application but downloaded. A further one needs only its definition,
 * see [ExternalTools].
 *
 * @property name the name of the software as the user knows it
 * @property folderName the name of its folder below `Tools` in the installation directory
 * @property version the version the application is pinned to; an installation of another one is replaced
 * @property downloads the archive of every platform the software exists for
 * @property checkArguments what every program is started with to check that it runs; it has to end with exit code 0
 * and write its version
 * @property versionPattern a regular expression whose first group is the version in what a program writes; every program
 * has to report exactly [version], another one is never used
 */
data class ExternalTool(
    val name: String,
    val folderName: String,
    val version: String,
    val downloads: Map<ToolPlatform, ToolDownload>,
    val checkArguments: List<String>,
    val versionPattern: String = """version (\S+)""",
)
