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
import javafx.scene.Scene
import javafx.scene.control.ToggleGroup
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.TrimVideoTool
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/** Integration test of the button of a video tool, shown in a real stage. */
@ExtendWith(ApplicationExtension::class)
class VideoOperationButtonIT {

    private lateinit var button: VideoOperationButton

    /**
     * Shows the button.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        button = VideoOperationButton()
        stage.scene = Scene(Group(button), 200.0, 100.0)
        stage.show()
    }

    /** Use case: the button shows the icon of its tool and names it by its tooltip; without one it has neither. */
    @Test
    fun showsItsOperation() {
        assertNull(button.tooltip)

        fx { button.operation = TrimVideoTool }

        assertEquals(ResourceBundle.getBundle("messages/bundle").getString(TrimVideoTool.textKey), button.tooltip.text)
        assertEquals(TrimVideoTool.icon, (button.graphic as HocalIcon).name)
    }

    /** Use case: a chosen button of a toggle group stays chosen; one on its own can be taken back. */
    @Test
    fun staysChosenInAGroup() {
        fx { button.fire() }
        fx { button.fire() }
        assertFalse(button.isSelected)

        fx {
            button.toggleGroup = ToggleGroup()
            button.fire()
            button.fire()
        }

        assertTrue(button.isSelected)
    }
}
