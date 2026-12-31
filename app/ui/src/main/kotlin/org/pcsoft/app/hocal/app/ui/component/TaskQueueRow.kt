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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.StringProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler
import javafx.scene.layout.HBox
import java.util.ResourceBundle

/**
 * One row of the list of the background actions (Component, View, ViewModel): the name of the action, what it works on,
 * its state and the button that cancels it. Everything it shows is written from outside. Its content lives in
 * `TaskQueueRowView.fxml`.
 */
class TaskQueueRow : HBox() {
    private val viewModel: TaskQueueRowViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(TaskQueueRowView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
    }

    /** The name of the action. */
    val nameProperty: StringProperty get() = viewModel.name

    /** What the action works on, or how many actions the row stands for. */
    val detailProperty: StringProperty get() = viewModel.detail

    /** The state of the action in the language of the user; empty for none. */
    val stateProperty: StringProperty get() = viewModel.state

    /** Whether the row has the button that cancels at all. */
    val removableProperty: BooleanProperty get() = viewModel.removable

    /** Whether the action can be cancelled now; otherwise the button is disabled. */
    val cancellableProperty: BooleanProperty get() = viewModel.cancellable

    /** What happens when the user presses the button that cancels. */
    val onCancelProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onCancel

    /** Value of [onCancelProperty]; the setter is the way an FXML file reaches the property. */
    var onCancel: EventHandler<ActionEvent>?
        get() = onCancelProperty.get()
        set(value) = onCancelProperty.set(value)
}
