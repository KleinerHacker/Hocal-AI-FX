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

import org.pcsoft.app.hocal.model.project.ProjectNameRules

/**
 * One folder of the structure a new project starts with, see [ProjectManager.reset].
 *
 * @property name the name of the folder
 * @property folders the folders inside of it, in their order
 */
data class FolderStructure(val name: String, val folders: List<FolderStructure> = emptyList()) {
    /** Checks of a whole structure. */
    companion object {
        /**
         * Checks [folders] and everything inside of them: every name has to be valid, see [ProjectNameRules], and unique
         * among its siblings without regard to case.
         *
         * @param folders the folders that lie side by side in one container
         * @return what is wrong with the first folder that breaks a rule; `null` if the structure can be used
         */
        fun problem(folders: List<FolderStructure>): String? {
            val invalid = folders.firstOrNull { !ProjectNameRules.isValidName(it.name) }
            if (invalid != null) return "Invalid folder name: '${invalid.name}'"
            if (folders.distinctBy { ProjectNameRules.comparisonKey(it.name) }.size != folders.size) {
                return "Folder names are used twice: ${folders.map { it.name }}"
            }
            return folders.firstNotNullOfOrNull { problem(it.folders) }
        }
    }
}
