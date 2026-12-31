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

package org.pcsoft.app.hocal.app.ui.component

import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty

/**
 * Value of a tree item: the model of a project node together with its label.
 *
 * The node presents the model and owns no data. [label] follows the model: the name of a folder (empty for `null`),
 * the name of the project for the project root, or [rootText] if the project has no name; an asterisk follows the text of
 * the project root while the project has unsaved changes. The project has no name of its own, so the name comes from
 * outside: it is the name of the project file.
 *
 * The model is itself an observable that reports every change in its subtree, so it is a dependency of the label
 * binding, together with the project name. The binding registers WEAK listeners at the long-lived model, so no
 * listener of a discarded node stays behind there. The binding is kept as a field of the node: nobody else
 * references it, and a garbage collected binding would stop notifying.
 *
 * @model the model of the project or folder the node presents, matched by identity
 * @param projectName the name of the project, `null` or blank as long as the project has none
 * @param rootText the text of the project root as long as the project has no name
 * @param modified whether the project has unsaved changes, which the project root shows by an asterisk
 */
class ProjectTreeNode(
    val model: ProjectContainerModel,
    private val projectName: ObservableValue<String?>,
    private val rootText: String,
    private val modified: ObservableValue<Boolean>,
) {

    /** The text of the node; read-only, bound to [model], to the project name and to the modified state. */
    val label: StringBinding = Bindings.createStringBinding({ labelOf(model) }, model, projectName, modified)

    private fun labelOf(model: ProjectContainerModel): String = when (model) {
        is ProjectProperty -> (projectName.value?.takeIf { it.isNotBlank() } ?: rootText) + if (modified.value == true) "*" else ""
        is ProjectFolderModel -> model.name.orEmpty()
    }
}
