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

package org.pcsoft.app.hocal.app.ui.component

import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.ProjectContainer
import org.pcsoft.app.hocal.model.project.ProjectMedia

/**
 * Finds the plain project or folder behind [target] by walking the model tree and the plain tree side by side.
 * A model hides its plain object, so this serves a write past the model only, which a test or a demo makes to
 * show that `refresh()` picks it up.
 */
internal fun ProjectProperty.pojoOf(target: ProjectContainerModel): ProjectContainer? {
    fun walk(model: ProjectContainerModel, pojo: ProjectContainer): ProjectContainer? {
        if (model === target) return pojo
        model.folderModels.forEachIndexed { index, child -> walk(child, pojo.folders[index])?.let { return it } }
        return null
    }
    return get()?.let { walk(this, it) }
}

/** Finds the plain medium behind [target]; see [pojoOf] for a container. */
internal fun ProjectProperty.pojoOf(target: ProjectMediaModel): ProjectMedia? {
    fun walk(model: ProjectContainerModel, pojo: ProjectContainer): ProjectMedia? {
        val index = model.mediaModels.indexOfFirst { it === target }
        if (index >= 0) return pojo.media[index]
        model.folderModels.forEachIndexed { i, child -> walk(child, pojo.folders[i])?.let { return it } }
        return null
    }
    return get()?.let { walk(this, it) }
}
