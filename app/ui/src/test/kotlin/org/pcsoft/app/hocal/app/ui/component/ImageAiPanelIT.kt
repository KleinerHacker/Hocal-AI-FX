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

import javafx.scene.Scene
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/** Integration test of the AI panel, shown in a real stage. */
@ExtendWith(ApplicationExtension::class)
class ImageAiPanelIT {

    @Start
    fun start(stage: Stage) {
        val panel = ImageAiPanel()
        panel.id = "pnlAi"
        stage.scene = Scene(panel, 300.0, 200.0)
        stage.show()
    }

    /**
     * Use case: the panel can be shown, is found by the id its caller gives it and holds nothing yet.
     */
    @Test
    fun panelIsShownWithoutContent(robot: FxRobot) {
        val panel = robot.lookup("#pnlAi").queryAs(VBox::class.java)

        assertTrue(panel.isVisible)
        assertTrue(panel.childrenUnmodifiable.isEmpty())
    }
}
