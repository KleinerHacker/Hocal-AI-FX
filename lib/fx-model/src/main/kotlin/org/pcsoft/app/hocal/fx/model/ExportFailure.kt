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

package org.pcsoft.app.hocal.fx.model

import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Path

/**
 * One medium of [ProjectManager.export] and the file its current content is written to.
 *
 * @property medium the medium of the open project; the content of its last version is exported
 * @property target the file to write; an existing file is replaced, the caller has asked about that
 */
data class ExportItem(val medium: ProjectMediaModel, val target: Path)

/**
 * A medium [ProjectManager.export] could not write; it never stops the export of the others.
 *
 * @property name the name of the medium as stored
 * @property cause what went wrong: a [java.util.NoSuchElementException] if the medium has no content, otherwise the
 * error of the file system
 */
data class ExportFailure(val name: String, val cause: Exception)
