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

import javafx.fxml.FXMLLoader
import javafx.geometry.Point2D
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.TitledPane
import javafx.scene.control.ToggleButton
import javafx.scene.image.Image
import javafx.scene.input.KeyCode
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.GeneralOperationGroup
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperationGroup
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.ResourceBundle

/**
 * Integration test of the image tool panel, and with it of the operation panel it derives from, shown in a real stage
 * and operated on its real controls.
 */
@ExtendWith(ApplicationExtension::class)
class ImageToolPanelIT {

    private lateinit var stage: Stage
    private lateinit var panel: ImageToolPanel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    private val otherGroup = object : ImageOperationGroup {
        override val id = "other"
        override val titleKey = "window.imageEditor.tab.filters"
    }

    private val first = ToolDouble("first", GeneralOperationGroup)
    private val second = ToolDouble("second", GeneralOperationGroup)
    private val other = ToolDouble("third", otherGroup)

    /**
     * Shows the panel with the tools of the application.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        panel = ImageToolPanel()
        stage.scene = Scene(Group(panel), 400.0, 500.0)
        stage.show()
    }

    /** Use case: the group "General" is open, shows the crop toggle, and it is selected and reported at start. */
    @Test
    fun startsWithTheCropTool() {
        layout()

        val pane = panel.panes.single()
        assertEquals(bundle.getString("component.imageOperation.group.general"), pane.text)
        assertEquals(pane, panel.expandedPane)
        assertEquals("crop", panel.activeTool?.id)
        assertSelected("crop", "crop")
        assertEquals(bundle.getString("component.imageToolPanel.tool.crop"), button("crop").tooltip.text)
    }

    /**
     * Use case: the user chooses a second tool; the first one is deselected and the second one is reported.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun choosingASecondToolReplacesTheFirst(robot: FxRobot) {
        show(listOf(first, second))
        val reported = mutableListOf<ImageTool?>()
        fx { panel.activeToolProperty.addListener { _, _, tool -> reported.add(tool) } }

        robot.clickOn(button("second"))
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(listOf<ImageTool?>(second), reported)
        assertEquals(second, panel.activeTool)
        assertSelected("second", "first", "second")
    }

    /**
     * Use case: a click, firing and the space key on the active tool keep it active.
     *
     * @param robot the robot that clicks and types
     */
    @Test
    fun activatingTheActiveToolKeepsIt(robot: FxRobot) {
        show(listOf(first, second))

        robot.clickOn(button("first"))
        WaitForAsyncUtils.waitForFxEvents()
        assertSelected("first", "first", "second")

        fx { button("first").fire() }
        fx { button("first").requestFocus() }
        robot.type(KeyCode.SPACE)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(first, panel.activeTool)
        assertSelected("first", "first", "second")
    }

    /**
     * Use case: with two groups the panes carry the titles of the bundle, the first one is open, and opening another
     * one closes it, so at most one is open. One tool stays active over all groups.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun opensAtMostOneGroup(robot: FxRobot) {
        show(listOf(first, other))
        val (general, filters) = panel.panes
        assertEquals(bundle.getString("component.imageOperation.group.general"), general.text)
        assertEquals(bundle.getString("window.imageEditor.tab.filters"), filters.text)
        assertExpanded(general)

        robot.clickOn(filters.lookup(".title"))
        layout()
        assertExpanded(filters)

        robot.clickOn(button("third"))
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(other, panel.activeTool)
        assertSelected("third", "first", "third")
    }

    /** Use case: an FXML file of a caller declares the panel without arguments; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.ImageToolPanel?>
            <ImageToolPanel xmlns:fx="http://javafx.com/fxml" fx:id="pnlTools"/>
        """.trimIndent()
        lateinit var loaded: ImageToolPanel
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("pnlTools", loaded.id)
        assertNotNull(loaded.activeTool)
    }

    private fun show(tools: List<ImageTool>) {
        fx {
            panel = ImageToolPanel(tools)
            stage.scene.root = Group(panel)
        }
        layout()
    }

    private fun layout() {
        fx {
            panel.scene.root.applyCss()
            panel.scene.root.layout()
        }
    }

    private fun button(id: String): ToggleButton = panel.lookup("#operation-$id") as ToggleButton

    private fun assertSelected(selected: String, vararg all: String) {
        assertEquals(listOf(selected), all.filter { button(it).isSelected })
    }

    private fun assertExpanded(pane: TitledPane) {
        assertEquals(listOf(pane), panel.panes.filter { it.isExpanded })
    }

    /**
     * Use case: the caller reads and writes which group is open. Writing no group closes all of them, writing the id of
     * a group opens it again.
     */
    @Test
    fun openGroupIsReadAndWritten() {
        assertEquals("general", panel.expandedGroup)

        fx { panel.expandedGroup = null }
        assertNull(panel.expandedGroup)
        assertEquals(emptyList<TitledPane>(), panel.panes.filter { it.isExpanded })

        fx { panel.expandedGroup = "general" }
        assertEquals("general", panel.expandedGroup)
        assertEquals(1, panel.panes.count { it.isExpanded })
    }

    /** A tool without any effect. */
    private class ToolDouble(override val id: String, override val group: ImageOperationGroup) : ImageTool {
        override val textKey = "window.imageEditor.tab.ai"
        override val icon = "ai"

        override fun press(image: Image, point: Point2D) = Unit

        override fun drag(image: Image, point: Point2D) = Unit

        override fun release(image: Image, point: Point2D): ImageEditRequest? = null
    }
}
