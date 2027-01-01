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

import java.net.URI

/**
 * The archive of a piece of software for one platform.
 *
 * @property url where the archive is downloaded from
 * @property sha256 the SHA-256 of the archive as hexadecimal text; another content is not installed
 * @property archive the kind of the archive
 * @property executables the programs the software consists of, as paths with `/` within the folder of the software. A
 * single folder around the whole content of the archive is not part of them
 */
data class ToolDownload(
    val url: URI,
    val sha256: String,
    val archive: ArchiveKind,
    val executables: List<String>,
)
