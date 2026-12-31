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

import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * What the one clipboard of the [ProjectManager] holds: a folder or media. It lives inside of the application only and
 * always refers to content of the open project.
 *
 * @property isCut whether pasting moves the content; otherwise pasting copies it
 */
sealed class ProjectClipboard(val isCut: Boolean) {

    /** The clipboard holds a folder. */
    class Folder internal constructor(internal val folder: ProjectFolder, isCut: Boolean) : ProjectClipboard(isCut)

    /** The clipboard holds media, at least one. */
    class Media internal constructor(internal val media: List<ProjectMedia>, isCut: Boolean) : ProjectClipboard(isCut)
}
