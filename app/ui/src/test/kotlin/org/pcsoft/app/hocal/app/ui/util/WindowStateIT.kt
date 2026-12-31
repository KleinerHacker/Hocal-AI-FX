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

package org.pcsoft.app.hocal.app.ui.util

import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/** Integration test of [keepNormalState] on a real stage, on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class WindowStateIT {

    private lateinit var window: Stage

    /** Keeps the stage of the test framework in the normal state and shows it. */
    @Start
    fun start(stage: Stage) {
        window = stage
        window.keepNormalState()
        window.show()
    }

    /** Use case: a window is maximized past its caption buttons; the state is taken back at once. */
    @Test
    fun aMaximizedStateIsTakenBack(robot: FxRobot) {
        robot.interact { window.isMaximized = true }

        assertFalse(window.isMaximized)
    }

    /** Use case: a window is minimized past its caption buttons; the state is taken back at once. */
    @Test
    fun aMinimizedStateIsTakenBack(robot: FxRobot) {
        robot.interact { window.isIconified = true }

        assertFalse(window.isIconified)
    }
}
