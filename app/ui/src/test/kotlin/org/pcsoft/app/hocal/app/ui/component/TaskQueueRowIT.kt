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

import javafx.event.EventHandler
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit

/** Integration test of one row of the list of the background actions. */
@ExtendWith(ApplicationExtension::class)
class TaskQueueRowIT {

    private lateinit var row: TaskQueueRow

    /** Shows an empty row. */
    @Start
    fun start(stage: Stage) {
        row = TaskQueueRow()
        stage.scene = Scene(Group(row), 500.0, 80.0)
        stage.show()
    }

    /** Use case: the row shows the name, the detail and the state written from outside. */
    @Test
    fun showsItsTexts() {
        fx {
            row.nameProperty.set("Negative")
            row.detailProperty.set("Sunset")
            row.stateProperty.set("Running")
        }

        assertEquals(
            listOf("Negative", "Sunset", "Running"),
            listOf("lblName", "lblDetail", "lblState").map { (row.lookup("#$it") as Label).text },
        )
    }

    /**
     * Use case: the cancel button shows only for a row that can be removed, is enabled only while the action can be
     * cancelled, and reports the press.
     */
    @Test
    fun cancelButtonFollowsTheProperties() {
        var presses = 0
        val button = row.lookup("#btnCancel") as Button
        assertFalse(button.isVisible)

        fx {
            row.removableProperty.set(true)
            row.onCancel = EventHandler { presses++ }
        }
        assertTrue(button.isVisible)
        assertTrue(button.isDisabled)

        fx { row.cancellableProperty.set(true) }
        fx { button.fire() }

        assertEquals(1, presses)
    }

    private fun fx(action: () -> Unit) {
        WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)
        WaitForAsyncUtils.waitForFxEvents()
    }
}
