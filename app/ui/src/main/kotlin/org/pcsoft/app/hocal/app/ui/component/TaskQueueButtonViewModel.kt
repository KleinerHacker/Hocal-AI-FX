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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.event.EventHandler
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import java.text.MessageFormat
import java.util.ResourceBundle

/** View model of [TaskQueueButton]: the tasks and the rows of the list that follow from them; hidden ones are left out. */
class TaskQueueButtonViewModel : ViewModel {

    /**
     * One row of the list.
     *
     * @property key identifies the row while its content changes
     * @property taskId the task the row cancels, `null` for a row that stands for several
     */
    data class Entry(
        val key: String,
        val taskId: Long?,
        val name: String,
        val detail: String,
        val state: String,
        val cancellable: Boolean,
    )

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** The unfinished tasks, written from outside. */
    val tasks: ObservableList<TaskInfo> = FXCollections.observableArrayList()

    /** What happens when the user cancels an action. */
    val onCancel: ObjectProperty<EventHandler<TaskCancelEvent>?> = SimpleObjectProperty(this, "onCancel")

    /** `true` while there is something to list, which shows the button. */
    val queued: BooleanBinding =
        Bindings.createBooleanBinding({ tasks.any { it.visible && it.priority != TaskPriority.HIGH } }, tasks)

    /** The number of the actions of low priority; empty without one, so only the icon is left. */
    val countText: StringBinding = Bindings.createStringBinding(
        { shown(TaskPriority.LOW).size.takeIf { it > 0 }?.toString().orEmpty() },
        tasks,
    )

    /** The rows of the list: the actions of low priority in their order, then one row per kind of very low priority. */
    val entries: ObjectBinding<List<Entry>> by lazy {
        Bindings.createObjectBinding({ lowEntries() + veryLowEntries() }, tasks)
    }

    private fun shown(priority: TaskPriority): List<TaskInfo> = tasks.filter { it.visible && it.priority == priority }

    private fun lowEntries(): List<Entry> = shown(TaskPriority.LOW).map {
        Entry(
            "task-${it.id}",
            it.id,
            it.name.ifEmpty { kindName(it.kind) },
            it.subject,
            resources.getString("component.taskQueueButton.state.${it.state.name.lowercase()}"),
            it.cancellable,
        )
    }

    private fun veryLowEntries(): List<Entry> =
        shown(TaskPriority.VERY_LOW).groupBy { it.kind }.map { (kind, ofKind) ->
            val count = MessageFormat.format(resources.getString("component.taskQueueButton.count"), ofKind.size)
            Entry("kind-$kind", null, kindName(kind), count, "", false)
        }

    private fun kindName(kind: String): String = resources.getString("component.taskQueueButton.kind.$kind")
}
