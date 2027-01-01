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

import javafx.scene.control.ButtonBase
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.framework.panelium.chrome.ChromePane
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils

/** Integration test of the remembered place of a stage, on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class NormalBoundsIT {

    /** Provides the toolkit; every test builds its own stage. */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
    }

    private fun bounds(stage: Stage, x: Double?, y: Double?, maximized: Boolean = false) =
        NormalBounds(stage, WindowBounds(x, y, 500.0, 400.0), maximized, MIN_WIDTH, MIN_HEIGHT)

    /** Use case: a window comes back at its remembered position and size, and these are its bounds. */
    @Test
    fun rememberedBoundsAreApplied(robot: FxRobot) {
        robot.interact {
            val stage = Stage()

            val bounds = bounds(stage, 20.0, 30.0)

            assertTrue(bounds.positionRestored)
            assertEquals(WindowBounds(20.0, 30.0, 500.0, 400.0), bounds.current())
            assertEquals(20.0, stage.x)
            assertEquals(500.0, stage.width)
        }
    }

    /** Use case: a position on a screen that is gone is not used, so the window stays reachable. */
    @Test
    fun unreachablePositionIsNotUsed(robot: FxRobot) {
        robot.interact {
            val stage = Stage()

            val bounds = bounds(stage, -20000.0, -20000.0)

            assertFalse(bounds.positionRestored)
            // A stage that is not shown yet has no centered position to read; it is centered when it is shown.
            assertNotEquals(-20000.0, stage.x)
        }
    }

    /** Use case: a moved and resized window reports its new bounds; while maximized it keeps those it comes back to. */
    @Test
    fun boundsFollowTheNormalStateOnly(robot: FxRobot) {
        robot.interact {
            val stage = Stage()
            val bounds = bounds(stage, 20.0, 30.0)

            stage.x = 40.0
            stage.y = 50.0
            stage.width = 600.0
            stage.height = 450.0
            stage.isMaximized = true
            stage.x = 0.0
            stage.width = 1000.0

            assertEquals(WindowBounds(40.0, 50.0, 600.0, 450.0), bounds.current())
        }
    }

    /**
     * Use case: a window that was closed maximized opens maximized, and "restore" of its caption bar brings it back to
     * the remembered size.
     */
    @Test
    fun restoringAWindowOpenedMaximizedGivesTheRememberedSize(robot: FxRobot) {
        lateinit var stage: Stage
        robot.interact {
            stage = Stage()
            stage.useChromeFrame(ChromePane())
            bounds(stage, 20.0, 30.0, maximized = true)
            stage.show()
        }
        WaitForAsyncUtils.waitForFxEvents()

        robot.interact { (stage.scene.root.lookup(".chrome-button.max-restore") as ButtonBase).fire() }
        WaitForAsyncUtils.waitForFxEvents()

        assertFalse(stage.isMaximized)
        assertEquals(500.0, stage.width, 0.5)
        assertEquals(400.0, stage.height, 0.5)
        robot.interact { stage.close() }
    }

    private companion object {
        const val MIN_WIDTH = 100.0
        const val MIN_HEIGHT = 100.0
    }
}
