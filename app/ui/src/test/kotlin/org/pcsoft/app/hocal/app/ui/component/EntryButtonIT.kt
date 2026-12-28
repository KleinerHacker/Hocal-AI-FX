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
import javafx.scene.control.Label
import javafx.scene.image.ImageView
import javafx.scene.input.KeyCode
import javafx.scene.layout.HBox
import javafx.scene.text.Text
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

/**
 * Integration test of the entry button: shown in a real stage on the headless toolkit, checked on the real labels,
 * the real icon and the tooltip. No expectation depends on the metrics of a certain font.
 */
@ExtendWith(ApplicationExtension::class)
class EntryButtonIT {

    private lateinit var button: EntryButton

    /**
     * Shows a list entry of 300 pixels width. A group never resizes its child, so the button keeps its preferred
     * size even though the test framework reuses one stage.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        button = EntryButton()
        button.icon = "project-file"
        button.title = "Holiday"
        button.description = "/home/user/Holiday.hai"
        button.prefWidth = 300.0
        stage.scene = Scene(Group(button), 600.0, 400.0)
        stage.show()
    }

    /** Use case: a new entry has the values of the list variant and shows icon, title and description. */
    @Test
    fun showsTheListVariantByDefault() {
        layout()

        assertEquals(48, button.iconSize)
        assertEquals(64.0, button.entryHeight)
        assertEquals(14.0, button.titleSize)
        assertEquals(false, button.wrapDescription)
        assertEquals(64.0, button.height, 1.0)
        assertEquals("Holiday", title().text)
        assertEquals(14.0, title().font.size, 0.1)
        assertEquals("/home/user/Holiday.hai", description().text)
        assertNotNull(icon().image)
        assertEquals(48.0, icon().fitWidth)
    }

    /** Use case: title and description written from outside, or removed, reach the labels and the tooltip. */
    @Test
    fun followsTitleAndDescription() {
        fx {
            button.title = "Other"
            button.description = "Other text"
        }

        assertEquals("Other", title().text)
        assertEquals("Other text", description().text)
        assertEquals("Other text", button.tooltip.text)

        fx { button.description = null }

        assertNull(button.tooltip)
    }

    /** Use case: a long description of a list entry is cut with an ellipsis and shown completely in the tooltip. */
    @Test
    fun cutsALongDescriptionAndShowsItInATooltip() {
        val path = "/home/user/a-very-long-folder-name".repeat(10)
        fx { button.description = path }
        layout()

        val shown = (description().lookup(".text") as Text).text
        assertTrue(shown.length < path.length)
        assertTrue(shown.endsWith("..."))
        assertEquals(path, button.tooltip.text)
        assertEquals(300.0, button.width, 1.0)
    }

    /**
     * Use case: a larger entry has a large icon, a larger title and a description that wraps into several lines,
     * without a tooltip.
     */
    @Test
    fun wrapsTheDescriptionOfALargeEntry() {
        fx {
            button.icon = "app"
            button.iconSize = 128
            button.entryHeight = 150.0
            button.titleSize = 20.0
            button.wrapDescription = true
            button.prefWidth = 400.0
            button.description = "word ".repeat(16).trim()
        }
        layout()

        assertNull(button.tooltip)
        assertEquals(150.0, button.height, 1.0)
        assertEquals(20.0, title().font.size, 0.1)
        assertNotNull(icon().image)
        assertEquals(128.0, icon().fitWidth)
        assertTrue(description().height > description().font.size * 2)

        fx { button.wrapDescription = false }

        assertNotNull(button.tooltip)
    }

    /**
     * Use case: an entry says in its tooltip what it does, above the description; a wrapped description is shown
     * anyway and is left out, and without hint and tooltip worthy description there is no tooltip.
     */
    @Test
    fun explainsWhatItDoesInTheTooltip() {
        fx {
            button.description = "Some text"
            button.hint = "Opens this project."
        }

        assertEquals("Opens this project.\nSome text", button.tooltip.text)

        fx { button.wrapDescription = true }

        assertEquals("Opens this project.", button.tooltip.text)

        fx { button.hint = null }

        assertNull(button.tooltip)
    }

    /** Use case: the title is marked bold, the description is not. */
    @Test
    fun showsTheTitleBold() {
        layout()

        assertTrue(title().style.contains("-fx-font-weight: bold"))
        assertTrue(!description().style.contains("bold"))
    }

    /** Use case: the content follows the width of the button, when it grows and when it shrinks. */
    @Test
    fun contentFollowsTheWidthOfTheButton() {
        for (width in listOf(500.0, 200.0)) {
            fx { button.prefWidth = width }
            layout()

            val content = button.lookup("#pnlContent") as HBox
            assertEquals(width, button.width, 1.0)
            assertEquals(width - button.padding.left - button.padding.right, content.width, 1.0)
        }
    }

    /** Use case: another icon, another size and no icon at all are shown, whatever is written first. */
    @Test
    fun followsIconAndSize() {
        fx { button.icon = "folder" }
        assertNotNull(icon().image)

        // There is no 128 pixel file of the folder, so nothing is shown until the matching name arrives.
        fx { button.iconSize = 128 }
        assertNull(icon().image)

        fx { button.icon = "app" }
        assertNotNull(icon().image)
        assertEquals(128.0, icon().image.width)

        fx { button.icon = null }
        assertNull(icon().image)
    }

    /** Use case: an FXML file of a caller declares a large entry with attributes; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.EntryButton?>
            <EntryButton xmlns:fx="http://javafx.com/fxml" fx:id="btnTemplate" icon="app" iconSize="128"
                         title="Empty Project" description="Nothing in it" entryHeight="150.0" titleSize="20.0"
                         wrapDescription="true"/>
        """.trimIndent()
        lateinit var loaded: EntryButton
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("btnTemplate", loaded.id)
        assertEquals("app", loaded.icon)
        assertEquals(128, loaded.iconSize)
        assertEquals("Empty Project", loaded.title)
        assertEquals("Nothing in it", loaded.description)
        assertEquals(150.0, loaded.entryHeight)
        assertEquals(20.0, loaded.titleSize)
        assertTrue(loaded.wrapDescription)
    }

    /**
     * Use case: the entry is chosen with the mouse or with the space key while it has the focus.
     *
     * @param robot the robot that clicks and types
     */
    @Test
    fun firesItsActionByMouseAndKeyboard(robot: FxRobot) {
        var count = 0
        fx { button.setOnAction { count++ } }

        robot.clickOn(button)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(1, count)

        fx { button.requestFocus() }
        robot.type(KeyCode.SPACE)
        WaitForAsyncUtils.waitForFxEvents()
        assertEquals(2, count)
    }

    private fun layout() {
        fx {
            button.scene.root.applyCss()
            button.scene.root.layout()
        }
    }

    private fun title(): Label = button.lookup("#lblTitle") as Label

    private fun description(): Label = button.lookup("#lblDescription") as Label

    private fun icon(): ImageView = button.lookup("#icoIcon") as ImageView
}
