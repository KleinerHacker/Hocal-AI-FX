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

import java.nio.file.Files
import java.nio.file.Path

/**
 * The folders that are offered to save into: the folders of the [saved] files first, then those of the [opened] ones,
 * each in the order of its list. A folder is listed once, and only while [exists] confirms it.
 */
internal fun recentFolders(
    saved: List<Path>,
    opened: List<Path>,
    exists: (Path) -> Boolean = { Files.isDirectory(it) },
): List<Path> = (saved + opened).mapNotNull(Path::getParent).distinct().filter(exists)
