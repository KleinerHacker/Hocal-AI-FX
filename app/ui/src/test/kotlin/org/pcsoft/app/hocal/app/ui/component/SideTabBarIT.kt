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

import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.fxml.FXMLLoader
import javafx.geometry.Pos
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.ToggleButton
import javafx.scene.image.ImageView
import javafx.scene.input.KeyCode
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
 * Integration test of the side tab bar, shown in a real stage on the headless toolkit and operated on its real buttons.
 */
@ExtendWith(ApplicationExtension::class)
class SideTabBarIT {

    private lateinit var bar: SideTabBar

    private val tools = SideTab("tools", "tool", "window.imageEditor.tab.tools")
    private val filters = SideTab("filters", "filter", "window.imageEditor.tab.filters")
    private val ai = SideTab("ai", "ai", "window.imageEditor.tab.ai")
    private val history = SideTab("history", "history", "window.imageEditor.tab.history")

    /**
     * Shows a bar of 400 pixels height with four tabs. A group never resizes its child, so the bar keeps its preferred
     * size.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        bar = SideTabBar()
        bar.prefHeight = 400.0
        bar.tabs.setAll(tools, filters, ai, history)
        stage.scene = Scene(Group(bar), 300.0, 500.0)
        stage.show()
    }

    /** Use case: after building the bar exactly one tab, the first one, is selected. */
    @Test
    fun selectsExactlyOneTabAfterBuilding() {
        assertEquals(tools, bar.selectedTab)
        assertSelected("tools")
    }

    /**
     * Use case: a click, firing and the space key on the selected tab keep the selection.
     *
     * @param robot the robot that clicks and types
     */
    @Test
    fun keepsTheSelectionOnTheSelectedTab(robot: FxRobot) {
        robot.clickOn(button("tools"))
        WaitForAsyncUtils.waitForFxEvents()
        assertSelected("tools")

        fx { button("tools").fire() }
        assertSelected("tools")

        fx { button("tools").requestFocus() }
        robot.type(KeyCode.SPACE)
        WaitForAsyncUtils.waitForFxEvents()

        assertSelected("tools")
        assertEquals(tools, bar.selectedTab)
    }

    /**
     * Use case: the user switches the tab by a click and the new tab is reported outward.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun reportsATabChosenByClick(robot: FxRobot) {
        val reported = mutableListOf<SideTab?>()
        fx { bar.selectedTabProperty.addListener { _, _, tab -> reported.add(tab) } }

        robot.clickOn(button("ai"))
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(listOf<SideTab?>(ai), reported)
        assertSelected("ai")
    }

    /** Use case: a tab set from outside is shown as selected. */
    @Test
    fun showsATabSetFromOutside() {
        fx { bar.selectedTab = history }

        assertSelected("history")
    }

    /**
     * Use case: a property of the caller bound both ways follows the user and leads the bar.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun worksWithABidirectionalBinding(robot: FxRobot) {
        val outside = SimpleObjectProperty<SideTab?>(filters)
        fx { outside.bindBidirectional(bar.selectedTabProperty) }
        assertEquals(tools, outside.get())

        fx { outside.set(ai) }
        assertSelected("ai")

        robot.clickOn(button("history"))
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(history, outside.get())
    }

    /**
     * Use case: the arrow keys select the neighbouring tab, which is reported outward.
     *
     * @param robot the robot that types
     */
    @Test
    fun reportsASelectionByArrowKey(robot: FxRobot) {
        fx { button("tools").requestFocus() }
        robot.type(KeyCode.DOWN)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(filters, bar.selectedTab)
        assertSelected("filters")
    }

    /**
     * Use case: after the tabs were reordered the arrow keys follow the new order and the selection stays.
     *
     * @param robot the robot that types
     */
    @Test
    fun followsAReorderedList(robot: FxRobot) {
        fx { bar.tabs.setAll(history, tools, ai, filters) }
        assertSelected("tools")

        fx { button("tools").requestFocus() }
        robot.type(KeyCode.DOWN)
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(ai, bar.selectedTab)
    }

    /** Use case: removing the selected tab selects the first one; removing another one keeps the selection. */
    @Test
    fun selectsTheFirstTabWhenTheSelectedOneIsRemoved() {
        fx { bar.selectedTab = ai }
        fx { bar.tabs.remove(history) }
        assertSelected("ai")

        fx { bar.tabs.remove(ai) }

        assertEquals(tools, bar.selectedTab)
        assertSelected("tools")
        assertNull(bar.lookup("#tab-ai"))
    }

    /** Use case: an empty list leaves the bar empty without selection, and new tabs select the first one again. */
    @Test
    fun isEmptyWithoutTabs() {
        fx { bar.tabs.clear() }

        assertTrue(bar.childrenUnmodifiable.isEmpty())
        assertNull(bar.selectedTab)

        fx { bar.tabs.add(ai) }

        assertEquals(ai, bar.selectedTab)
        assertSelected("ai")
    }

    /** Use case: an exchanged and a bound list are followed, their later changes included. */
    @Test
    fun followsAnExchangedList() {
        fx { bar.tabsProperty.set(FXCollections.observableArrayList(ai, history)) }
        assertEquals(ai, bar.selectedTab)
        assertSelected("ai")
        assertEquals(2, bar.childrenUnmodifiable.size)

        val source = SimpleObjectProperty(FXCollections.observableArrayList(filters))
        fx { bar.tabsProperty.bind(source) }
        assertSelected("filters")

        fx { source.get().add(tools) }
        assertEquals(2, bar.childrenUnmodifiable.size)

        fx { source.set(FXCollections.observableArrayList(history)) }
        assertEquals(history, bar.selectedTab)
        assertSelected("history")
    }

    /** Use case: a tab that is not in the list, and no tab at all, leave the selection as it is. */
    @Test
    fun ignoresATabNotInTheList() {
        fx { bar.selectedTab = filters }

        fx { bar.selectedTab = SideTab("unknown", "tool", "window.imageEditor.tab.tools") }
        assertEquals(filters, bar.selectedTab)

        fx { bar.selectedTab = null }
        assertEquals(filters, bar.selectedTab)
        assertSelected("filters")
    }

    /** Use case: the side changes the alignment and the border of the bar only, never the selection or the tabs. */
    @Test
    fun arrangesTheTabsBySide() {
        fx { bar.selectedTab = filters }
        layout()
        assertEquals(SideTabBarSide.LEFT, bar.side)
        assertEquals(Pos.TOP_CENTER, bar.alignment)
        assertTrue(button("tools").layoutY < 20.0)
        assertEquals(1.0, bar.border.strokes[0].widths.right)
        assertEquals(0.0, bar.border.strokes[0].widths.left)

        fx { bar.side = SideTabBarSide.RIGHT }
        layout()
        assertEquals(Pos.TOP_CENTER, bar.alignment)
        assertEquals(1.0, bar.border.strokes[0].widths.left)

        fx { bar.side = SideTabBarSide.BOTTOM }
        layout()
        assertEquals(Pos.BOTTOM_CENTER, bar.alignment)
        assertTrue(button("history").boundsInParent.maxY > bar.height - 20.0)
        assertEquals(1.0, bar.border.strokes[0].widths.left)
        assertSelected("filters")
        assertEquals(4, bar.childrenUnmodifiable.size)
    }

    /** Use case: every tab shows its icon and the tooltip text of the message bundle. */
    @Test
    fun showsIconAndTooltipOfEveryTab() {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        layout()

        for (tab in listOf(tools, filters, ai, history)) {
            val button = button(tab.id)
            assertNotNull((button.lookup("#icoIcon") as ImageView).image)
            assertEquals(bundle.getString(tab.tooltipKey), button.tooltip.text)
        }
    }

    /** Use case: a tab that gets the focus keeps its size, so neither the bar nor the content beside it moves. */
    @Test
    fun keepsTheSizeWhenATabIsFocused() {
        fx { bar.requestFocus() }
        layout()
        assertTrue(!button("tools").isFocused)
        val barWidth = bar.width
        val buttonSize = button("tools").width to button("tools").height

        fx { button("tools").requestFocus() }
        layout()

        assertTrue(button("tools").isFocused)
        assertEquals(barWidth, bar.width)
        assertEquals(buttonSize, button("tools").width to button("tools").height)
    }

    /** Use case: an FXML file of a caller declares a bar with its side; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.SideTabBar?>
            <SideTabBar xmlns:fx="http://javafx.com/fxml" fx:id="barTools" side="RIGHT"/>
        """.trimIndent()
        lateinit var loaded: SideTabBar
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("barTools", loaded.id)
        assertEquals(SideTabBarSide.RIGHT, loaded.side)
        assertNull(loaded.selectedTab)
    }

    private fun layout() {
        fx {
            bar.scene.root.applyCss()
            bar.scene.root.layout()
        }
    }

    private fun button(id: String): ToggleButton = bar.lookup("#tab-$id") as ToggleButton

    private fun assertSelected(id: String) {
        val selected = bar.childrenUnmodifiable.filter { (it as ToggleButton).isSelected }.map { it.id }
        assertEquals(listOf("tab-$id"), selected)
    }
}
