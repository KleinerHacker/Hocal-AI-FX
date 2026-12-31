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

import javafx.scene.Group
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.stage.Stage
import javafx.stage.Window
import org.controlsfx.control.PopOver
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.TaskState
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit

/** Integration test of the button of the background actions, shown in a real stage and operated on its controls. */
@ExtendWith(ApplicationExtension::class)
class TaskQueueButtonIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first stage is built. */
        @JvmStatic
        @BeforeAll
        fun useEnglish() {
            previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
        }

        /** Restores the default locale of the machine. */
        @JvmStatic
        @AfterAll
        fun restoreLocale() {
            Locale.setDefault(previousLocale)
        }
    }

    private lateinit var button: TaskQueueButton
    private val cancelled = mutableListOf<Long>()

    /** Shows the button; what is cancelled is noted. */
    @Start
    fun start(stage: Stage) {
        button = TaskQueueButton()
        button.onCancel = javafx.event.EventHandler { cancelled.add(it.taskId) }
        stage.scene = Scene(Group(button), 400.0, 200.0)
        stage.show()
    }

    private fun task(
        id: Long,
        priority: TaskPriority = TaskPriority.LOW,
        kind: String = "filter",
        name: String = "Negative",
        state: TaskState = TaskState.WAITING,
        cancellable: Boolean = true,
        visible: Boolean = true,
    ) = TaskInfo(id, kind, priority, "Sunset", name, false, null, state, cancellable, visible)

    private fun thumbnail(id: Long) = task(id, TaskPriority.VERY_LOW, "thumbnail", "")

    /**
     * Use case: without background actions there is no button; an action of high priority does not show one either,
     * because the status bar names it.
     */
    @Test
    fun isHiddenWithoutBackgroundActions() {
        assertFalse(button.isVisible)
        assertFalse(button.isManaged)

        fx { button.tasks.add(task(1, TaskPriority.HIGH, "save", "")) }

        assertFalse(button.isVisible)
    }

    /**
     * Use case: the button counts the actions of low priority; with very low ones only, it shows its icon alone.
     */
    @Test
    fun countsTheActionsOfLowPriority() {
        fx { button.tasks.setAll(thumbnail(1), thumbnail(2)) }
        assertTrue(button.isVisible)
        assertEquals("", button.text)

        fx { button.tasks.addAll(task(3), task(4)) }

        assertEquals("2", button.text)
    }

    /**
     * Use case: the list has one row per action of low priority with its name, medium, state and cancel button, and one
     * row per kind of very low priority with their number and without that button.
     */
    @Test
    fun listsActionsAndSummaries() {
        fx {
            button.tasks.setAll(
                task(1, state = TaskState.RUNNING),
                task(2, state = TaskState.PAUSED, cancellable = false),
                task(3),
                thumbnail(4),
                thumbnail(5),
            )
            button.fire()
        }

        assertEquals(listOf("Negative", "Sunset", "Running"), texts("row-task-1"))
        assertEquals(listOf("Negative", "Sunset", "Paused"), texts("row-task-2"))
        assertEquals(listOf("Negative", "Sunset", "Waiting"), texts("row-task-3"))
        assertEquals(listOf("Thumbnails", "Count: 2", ""), texts("row-kind-thumbnail"))
        assertFalse(cancel("row-task-1").isDisabled)
        assertTrue(cancel("row-task-2").isDisabled)
        assertFalse(cancel("row-kind-thumbnail").isVisible)
    }

    /**
     * Use case: the user cancels one action; the caller hears its id. The row stays the same node while the action
     * changes.
     */
    @Test
    fun cancelReportsTheTaskAndRowsAreKept() {
        fx {
            button.tasks.setAll(task(1), task(2))
            button.fire()
        }
        val row = row("row-task-2")

        fx { button.tasks.setAll(task(2, state = TaskState.RUNNING)) }
        assertSame(row, row("row-task-2"))
        assertEquals("Running", texts("row-task-2").last())
        fx { cancel("row-task-2").fire() }

        assertEquals(listOf(2L), cancelled)
    }

    /**
     * Use case: hidden actions neither show the button nor count or appear in the list; the list closes when only they
     * are left.
     */
    @Test
    fun leavesOutHiddenActions() {
        val hidden = task(1, TaskPriority.VERY_LOW, "thumbnail", "", visible = false)
        fx { button.tasks.setAll(hidden, task(2, visible = false)) }
        assertFalse(button.isVisible)

        fx {
            button.tasks.add(task(3))
            button.fire()
        }
        assertEquals("1", button.text)
        assertEquals("Negative", texts("row-task-3").first())
        assertNull(popup().contentNode.lookup("#row-task-2"))
        assertNull(popup().contentNode.lookup("#row-kind-thumbnail"))
        val popup = popup()

        fx { button.tasks.removeIf { it.id == 3L } }

        assertFalse(popup.isShowing)
    }

    /** Use case: a second click closes the list, and it closes by itself when nothing is left. */
    @Test
    fun listClosesOnASecondClickAndWithTheLastAction() {
        fx {
            button.tasks.setAll(task(1))
            button.fire()
        }
        val popup = popup()
        fx { button.fire() }
        assertFalse(popup.isShowing)

        fx { button.fire() }
        assertTrue(popup.isShowing)
        fx { button.tasks.clear() }

        assertFalse(popup.isShowing)
    }

    private fun popup(): PopOver = Window.getWindows().filterIsInstance<PopOver>().first { it.id == "popQueue" }

    private fun row(id: String): Parent = popup().contentNode.lookup("#$id") as Parent

    private fun texts(row: String): List<String> =
        listOf("lblName", "lblDetail", "lblState").map { (row(row).lookup("#$it") as Label).text }

    private fun cancel(row: String): Button = row(row).lookup("#btnCancel") as Button

    private fun fx(action: () -> Unit) {
        WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)
        WaitForAsyncUtils.waitForFxEvents()
    }
}
