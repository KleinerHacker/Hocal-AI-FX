/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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
import javafx.scene.image.ImageView
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.ResourceBundle

/**
 * Integration test of the button of an image operation, shown in a real stage.
 */
@ExtendWith(ApplicationExtension::class)
class ImageOperationButtonIT {

    private lateinit var button: ImageOperationButton

    /**
     * Shows a button of the crop tool.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        button = ImageOperationButton()
        button.operation = ImageTool.standard().first()
        stage.scene = Scene(Group(button), 200.0, 200.0)
        stage.show()
    }

    /** Use case: the button shows the icon and the name of the operation; without an operation there is neither. */
    @Test
    fun showsIconAndTooltip() {
        fx {
            button.applyCss()
            button.layout()
        }
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val icon = button.lookup("#icoIcon") as ImageView
        assertNotNull(icon.image)
        assertEquals(bundle.getString("component.imageToolPanel.tool.crop"), button.tooltip.text)

        fx { button.operation = null }

        assertNull(icon.image)
        assertNull(button.tooltip)
    }

    /**
     * Use case: without a toggle group the button toggles; within one the selected button stays selected.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun staysSelectedWithinAToggleGroup(robot: FxRobot) {
        robot.clickOn(button)
        robot.clickOn(button)
        WaitForAsyncUtils.waitForFxEvents()
        assertFalse(button.isSelected)

        fx { button.toggleGroup = ToggleGroup() }
        robot.clickOn(button)
        robot.clickOn(button)
        WaitForAsyncUtils.waitForFxEvents()

        assertTrue(button.isSelected)
    }
}
