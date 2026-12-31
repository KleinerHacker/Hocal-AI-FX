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
import javafx.beans.property.ObjectProperty
import javafx.collections.ObservableList
import javafx.event.EventHandler
import javafx.scene.control.Button
import org.pcsoft.app.hocal.async.TaskInfo
import java.util.ResourceBundle

/**
 * The button of the background actions (Component, View, ViewModel). It is only there while actions of low or very low
 * priority wait or run, names the number of those of low priority and opens the list of them: one row per action of low
 * priority, which can be cancelled, and one summarizing row per kind of very low priority.
 *
 * The caller binds the content of [tasks] and handles [onCancel]. Its content lives in `TaskQueueButtonView.fxml`.
 */
class TaskQueueButton : Button() {
    private val viewModel: TaskQueueButtonViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(TaskQueueButtonView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
    }

    /** The unfinished tasks; the caller binds the content. Those of high priority are not shown. */
    val tasks: ObservableList<TaskInfo> get() = viewModel.tasks

    /** What happens when the user cancels an action, in an FXML file written as `onCancel="#method"`. */
    val onCancelProperty: ObjectProperty<EventHandler<TaskCancelEvent>?> get() = viewModel.onCancel

    /** Value of [onCancelProperty]; the setter is the way an FXML file reaches the property. */
    var onCancel: EventHandler<TaskCancelEvent>?
        get() = onCancelProperty.get()
        set(value) = onCancelProperty.set(value)
}
