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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.scene.Node
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperationGroup

/**
 * View model of the pane of an operation group: the values written from outside.
 */
class ImageOperationGroupPaneViewModel : ViewModel {

    /** The group that gives the title; `null` for none. */
    val group: ObjectProperty<ImageOperationGroup?> = SimpleObjectProperty(this, "group")

    /** The buttons of the operations. */
    val buttons: ObservableList<Node> = FXCollections.observableArrayList()
}
