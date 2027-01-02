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

import javafx.application.Platform
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.async.AsyncScheduler
import org.pcsoft.app.hocal.async.AsyncTask
import org.pcsoft.app.hocal.async.TaskInfo

/** The kinds of the tasks of the application, by which a user interface names them, see [AsyncTasks]. */
object TaskKinds {
    const val LOAD: String = "load"
    const val SAVE: String = "save"
    const val IMPORT: String = "import"
    const val EXPORT: String = "export"
    const val MOVE: String = "move"
    const val PASTE: String = "paste"
    const val FILTER: String = "filter"
    const val CROP: String = "crop"
    const val TRIM: String = "trim"
    const val THUMBNAIL: String = "thumbnail"
    const val CLEANUP: String = "cleanup"
}

/**
 * The one place the asynchronous actions of the application run in, one at a time by their priority, see
 * [AsyncScheduler]. Its UI steps and results run on the FX thread.
 *
 * A task that works on one medium of the project carries the id of that medium as its tag; it is dropped when the medium
 * leaves the project. A new or loaded project drops every task below the high priority but the cleanup.
 */
object AsyncTasks {
    private val scheduler = AsyncScheduler { ProjectManager.fxDispatcher(it) }

    private val current: ObservableList<TaskInfo> = FXCollections.observableArrayList()

    /** The unfinished tasks in the order of their submission; it belongs to the FX thread. */
    val tasks: ObservableList<TaskInfo> = FXCollections.unmodifiableObservableList(current)

    init {
        scheduler.addListener(::publish)
    }

    /**
     * Takes [task] over; on the FX thread [tasks] holds it when the call returns.
     *
     * @return the id of the task.
     * @throws IllegalStateException if the task is of high priority and another one of that priority is not finished.
     */
    fun submit(task: AsyncTask<*>): Long = scheduler.submit(task)

    /** Cancels the task [id], see [AsyncScheduler.cancel]; `false` if it does not allow it. */
    fun cancel(id: Long): Boolean = scheduler.cancel(id)

    /** Drops every task [matching] holds for, see [AsyncScheduler.discard]. */
    fun discard(matching: (TaskInfo) -> Boolean) = scheduler.discard(matching)

    internal fun abortAll() = scheduler.abortAll()

    private fun publish() {
        if (Platform.isFxApplicationThread()) {
            refresh()
        } else {
            // Without a toolkit, in the tests of this library, nobody follows the list.
            runCatching { Platform.runLater(::refresh) }
        }
    }

    // Reads the tasks when it runs, so a late update never brings back an old state.
    private fun refresh() {
        val now = scheduler.tasks()
        if (now != current) current.setAll(now)
    }
}
