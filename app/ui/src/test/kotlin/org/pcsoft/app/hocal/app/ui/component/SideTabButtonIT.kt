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

import javafx.fxml.FXMLLoader
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.ToggleGroup
import javafx.scene.image.ImageView
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.ResourceBundle

/**
 * Integration test of the side tab button, shown in a real stage on the headless toolkit.
 */
@ExtendWith(ApplicationExtension::class)
class SideTabButtonIT {

    private lateinit var button: SideTabButton

    /**
     * Shows one button with an icon and a tooltip key.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        button = SideTabButton()
        button.icon = "tool"
        button.tooltipKey = "window.imageEditor.tab.tools"
        stage.scene = Scene(Group(button), 200.0, 200.0)
        stage.show()
    }

    /** Use case: the button shows its icon only, without any text. */
    @Test
    fun showsTheIconWithoutText() {
        fx { button.applyCss() }

        assertNotNull((button.lookup("#icoIcon") as ImageView).image)
        assertTrue(button.text.isNullOrEmpty())

        fx { button.icon = null }

        assertNull((button.graphic as ImageView).image)
    }

    /** Use case: the tooltip shows the text of the message bundle for the key, and no tooltip without a key. */
    @Test
    fun showsTheTooltipFromTheBundle() {
        val bundle = ResourceBundle.getBundle("messages/bundle")

        assertEquals(bundle.getString("window.imageEditor.tab.tools"), button.tooltip.text)

        fx { button.tooltipKey = "window.imageEditor.tab.history" }

        assertEquals(bundle.getString("window.imageEditor.tab.history"), button.tooltip.text)

        fx { button.tooltipKey = null }

        assertNull(button.tooltip)
    }

    /**
     * Use case: the selected button of a toggle group stays selected when it is clicked or fired again.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun staysSelectedInAToggleGroup(robot: FxRobot) {
        fx { button.toggleGroup = ToggleGroup() }

        robot.clickOn(button)
        WaitForAsyncUtils.waitForFxEvents()
        assertTrue(button.isSelected)

        robot.clickOn(button)
        WaitForAsyncUtils.waitForFxEvents()
        fx { button.fire() }

        assertTrue(button.isSelected)
    }

    /** Use case: without a toggle group the button toggles like every toggle button. */
    @Test
    fun togglesWithoutAGroup() {
        fx { button.fire() }
        assertTrue(button.isSelected)

        fx { button.fire() }
        assertTrue(!button.isSelected)
    }

    /** Use case: an FXML file of a caller declares a button with attributes; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.SideTabButton?>
            <SideTabButton xmlns:fx="http://javafx.com/fxml" fx:id="btnFilters" icon="filter"
                           tooltipKey="window.imageEditor.tab.filters"/>
        """.trimIndent()
        lateinit var loaded: SideTabButton
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("btnFilters", loaded.id)
        assertEquals("filter", loaded.icon)
        assertEquals("window.imageEditor.tab.filters", loaded.tooltipKey)
    }
}
