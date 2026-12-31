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
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler

/** View model of [TaskQueueRow]: what the row shows, all written from outside. */
class TaskQueueRowViewModel : ViewModel {
    val name: StringProperty = SimpleStringProperty(this, "name", "")
    val detail: StringProperty = SimpleStringProperty(this, "detail", "")
    val state: StringProperty = SimpleStringProperty(this, "state", "")
    val removable: BooleanProperty = SimpleBooleanProperty(this, "removable")
    val cancellable: BooleanProperty = SimpleBooleanProperty(this, "cancellable")
    val onCancel: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onCancel")
}
