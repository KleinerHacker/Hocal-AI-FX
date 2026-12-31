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

package org.pcsoft.app.hocal.app.ui.window

import org.pcsoft.app.hocal.fx.model.FolderConflict
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.MediaConflict
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.io.IOException

/**
 * What [MainWindowController] asks the user and tells the user while it carries out an action; [MainWindowView]
 * answers with its dialogs. Everything is called on the FX thread.
 */
internal interface MainWindowPrompts {

    /**
     * Asks what happens with [folder], whose name [namesake] carries already in [target].
     *
     * @return the decision, `null` if the user cancelled
     */
    fun folderConflict(folder: ProjectFolderModel, target: ProjectContainerModel, namesake: ProjectFolderModel): FolderConflict?

    /**
     * Asks what happens with media whose names are taken in [target] by [duplicates].
     *
     * @return the decision, `null` if the user cancelled
     */
    fun mediaConflict(duplicates: List<ProjectMediaModel>, target: ProjectContainerModel): MediaConflict?

    /** An import has ended; [failed] are the files that were not imported, empty if all were. */
    fun importEnded(failed: List<ImportFailure>)

    /** A move of folders or media has ended with [result]. */
    fun moveEnded(result: Result<*>)

    /** A paste has ended with a failure, or the paste of media with [result]. */
    fun pasteEnded(result: Result<*>)

    /** The files of a copy could not be written for the clipboard of the system. */
    fun copyOutFailed(error: IOException)
}
