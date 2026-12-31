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

/**
 * What happens to the moved media whose name a medium of the target has already; one choice for all of them. Two media
 * side by side never have the same name, without regard to case.
 */
enum class MediaConflict {
    /** The medium of the target is removed with all its versions, the moved one takes its place. */
    REPLACE,

    /** The moved medium gets ` (2)`, ` (3)` and so on behind its name. */
    RENAME,
}

/**
 * What happens to a moved folder whose name a folder of the target has already, which [ProjectManager.namesakeOf] tells.
 */
sealed interface FolderConflict {
    /** The folder of the target is removed with everything in it, the moved one takes its place. */
    data object Replace : FolderConflict

    /**
     * The moved folder's content goes into the folder of the target and the moved folder is gone. Sub folders of the same
     * name are merged in the same way.
     *
     * @property media what happens to media of the same name, see [ProjectManager.mergeDuplicates]
     */
    data class Merge(val media: MediaConflict = MediaConflict.RENAME) : FolderConflict

    /**
     * The moved folder gets another name.
     *
     * @property name the new name, valid and not used by a folder of the target without regard to case
     */
    data class Rename(val name: String) : FolderConflict
}
