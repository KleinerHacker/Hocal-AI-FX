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

import javafx.scene.layout.Pane
import javafx.scene.paint.Color
import javafx.stage.Stage
import javafx.stage.StageStyle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.framework.panelium.chrome.ChromePane
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/** Integration test of the window frame a stage gets, on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class ChromeFrameIT {

    /** Provides the toolkit; every test builds its own stage. */
    @Start
    fun start(stage: Stage) {
    }

    /**
     * Use case: a window takes a chrome pane as its frame: the stage is transparent, and the pane is the root of its
     * transparent scene.
     */
    @Test
    fun stageTakesTheChromePaneAsItsFrame(robot: FxRobot) {
        robot.interact {
            val stage = Stage()
            val chrome = ChromePane()

            val scene = stage.useChromeFrame(chrome)

            assertEquals(StageStyle.TRANSPARENT, stage.style)
            assertSame(scene, stage.scene)
            assertSame(chrome, scene.root)
            assertEquals(Color.TRANSPARENT, scene.fill)
        }
    }

    /** Use case: a root that draws no frame is refused, because a transparent window without one could not be used. */
    @Test
    fun otherRootIsRefused(robot: FxRobot) {
        robot.interact {
            assertThrows(IllegalArgumentException::class.java) { Stage().useChromeFrame(Pane()) }
        }
    }
}
