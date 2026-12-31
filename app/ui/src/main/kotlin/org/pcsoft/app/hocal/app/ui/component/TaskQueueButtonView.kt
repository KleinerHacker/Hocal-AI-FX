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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.event.EventHandler
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.layout.VBox
import org.controlsfx.control.PopOver
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`). A row of the list is kept as long as its action is listed and only
 * updated, so a click on it is not lost while another row changes.
 */
class TaskQueueButtonView : FxmlView<TaskQueueButtonViewModel>, Initializable {
    @FXML
    private lateinit var btnQueue: Button

    @FXML
    private lateinit var popQueue: PopOver

    @FXML
    private lateinit var boxRows: VBox

    @InjectViewModel
    private lateinit var viewModel: TaskQueueButtonViewModel

    private val rows = HashMap<String, TaskQueueRow>()

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        btnQueue.textProperty().bind(viewModel.countText)
        btnQueue.visibleProperty().bind(viewModel.queued)
        btnQueue.managedProperty().bind(viewModel.queued)
        viewModel.entries.addListener { _, _, entries -> show(entries) }
        show(viewModel.entries.get())
    }

    /** The user clicked the button: the list opens, or closes again. */
    @FXML
    private fun toggle() {
        if (popQueue.isShowing) popQueue.hide() else popQueue.show(btnQueue)
    }

    private fun show(entries: List<TaskQueueButtonViewModel.Entry>) {
        val shown = entries.map { entry ->
            val row = rows.getOrPut(entry.key) { rowOf(entry) }
            row.nameProperty.set(entry.name)
            row.detailProperty.set(entry.detail)
            row.stateProperty.set(entry.state)
            row.cancellableProperty.set(entry.cancellable)
            row
        }
        rows.keys.retainAll(entries.map { it.key }.toSet())
        if (boxRows.children != shown) boxRows.children.setAll(shown)
        // An empty list has nothing to show.
        if (entries.isEmpty()) popQueue.hide()
    }

    // A row is one per entry of the data, so it is built here.
    private fun rowOf(entry: TaskQueueButtonViewModel.Entry) = TaskQueueRow().also { row ->
        row.id = "row-${entry.key}"
        row.removableProperty.set(entry.taskId != null)
        row.onCancel = EventHandler { entry.taskId?.let { viewModel.onCancel.get()?.handle(TaskCancelEvent(it)) } }
    }
}
