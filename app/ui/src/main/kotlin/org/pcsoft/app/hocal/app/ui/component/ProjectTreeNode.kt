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

import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerProperty
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderProperty
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty

/**
 * Value of a tree item: the property model of a project node together with its label.
 *
 * The node presents the model and owns no data. [label] follows the model: the name of a folder (empty for `null`),
 * the project name for the project root, or [rootText] if the project has no name.
 *
 * The model is itself an observable that reports every change in its subtree, so it is the dependency of the label
 * binding; an exchange of `info` changes the label as well. The binding registers WEAK listeners at the long-lived
 * model, so no listener of a discarded node stays behind there. The binding is kept as a field of the node: nobody
 * else references it, and a garbage collected binding would stop notifying.
 *
 * @property model the property model of the project or folder the node presents, matched by identity
 * @param rootText the text of the project root as long as the project has no name
 */
class ProjectTreeNode(val model: ProjectContainerProperty, private val rootText: String) {

    /** The text of the node; read-only, bound to [model]. */
    val label: StringBinding = Bindings.createStringBinding({ labelOf(model) }, model)

    private fun labelOf(model: ProjectContainerProperty): String = when (model) {
        is ProjectProperty -> model.info?.name?.takeIf { it.isNotBlank() } ?: rootText
        is ProjectFolderProperty -> model.name.orEmpty()
    }
}
