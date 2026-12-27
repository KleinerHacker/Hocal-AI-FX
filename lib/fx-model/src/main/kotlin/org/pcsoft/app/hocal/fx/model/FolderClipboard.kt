/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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

import org.pcsoft.app.hocal.model.project.ProjectFolder

/**
 * What the folder clipboard of the [ProjectManager] holds. It lives inside of the application only and always refers to
 * a folder of the open project.
 *
 * @property isCut whether pasting moves the folder; otherwise pasting copies it
 */
class FolderClipboard internal constructor(internal val folder: ProjectFolder, val isCut: Boolean)
