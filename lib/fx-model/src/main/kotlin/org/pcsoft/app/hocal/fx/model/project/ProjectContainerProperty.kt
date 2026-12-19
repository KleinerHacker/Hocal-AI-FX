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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.Observable
import javafx.beans.property.ListProperty
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * The property model of everything holding folders and media files, the mirror of
 * [org.pcsoft.app.hocal.model.project.ProjectContainer]: the [ProjectProperty] and every
 * [ProjectFolderProperty]. A change anywhere below reports on it.
 */
sealed interface ProjectContainerProperty : Observable {

    /** Folders directly in this container; a view onto the list of the wrapped object, never `null`. */
    val foldersProperty: ListProperty<ProjectFolder>

    /** Value of [foldersProperty]; assigning writes the entries into the list of the wrapped object. */
    var folders: List<ProjectFolder>

    /** Read-only models of [folders], in the same order. */
    val folderModels: ObservableList<ProjectFolderProperty>

    /** Media files directly in this container; a view onto the list of the wrapped object, never `null`. */
    val mediaProperty: ListProperty<ProjectMedia>

    /** Value of [mediaProperty]; assigning writes the entries into the list of the wrapped object. */
    var media: List<ProjectMedia>

    /** Read-only models of [media], in the same order. */
    val mediaModels: ObservableList<ProjectMediaProperty>
}
