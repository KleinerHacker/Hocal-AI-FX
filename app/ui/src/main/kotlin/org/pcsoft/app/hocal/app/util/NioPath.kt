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

import java.nio.file.Path

/**
 * The name of the file as the user knows it: the last part of the path, or the whole path for one that has none, like
 * the root of a drive.
 */
internal fun Path.displayName(): String = fileName?.toString() ?: toString()

/**
 * The name of a project file as the user knows it: [displayName] without its last extension. A name that is only an
 * extension, like `.hai`, stays whole.
 */
internal fun Path.baseName(): String = displayName().let { name -> name.lastIndexOf('.').let { if (it > 0) name.substring(0, it) else name } }