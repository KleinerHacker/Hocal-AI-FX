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

import javafx.event.EventHandler
import javafx.fxml.FXMLLoader
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TitledPane
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.BlackWhiteFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.GrayscaleFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.NegativeFilter
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.ResourceBundle

/**
 * Integration test of the image filter panel, shown in a real stage and operated on its real controls.
 */
@ExtendWith(ApplicationExtension::class)
class ImageFilterPanelIT {

    private lateinit var panel: ImageFilterPanel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows the panel with the filters of the application.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        panel = ImageFilterPanel()
        stage.scene = Scene(Group(panel), 400.0, 500.0)
        stage.show()
    }

    /**
     * Use case: the caller reads and writes which group of filters is open. Writing no group closes all of them,
     * writing the id of a group opens it again.
     */
    @Test
    fun openGroupIsReadAndWritten() {
        assertEquals("color", panel.expandedGroup)

        fx { panel.expandedGroup = null }
        assertNull(panel.expandedGroup)

        fx { panel.expandedGroup = "color" }
        assertEquals("color", panel.expandedGroup)
    }

    /** Use case: the group "Color Filters" is open and shows one button with a name per filter. */
    @Test
    fun showsTheFiltersInTheColourGroup() {
        layout()

        val pane = panel.lookup("#group-color") as TitledPane
        assertEquals(bundle.getString("component.imageOperation.group.color"), pane.text)
        assertTrue(pane.isExpanded)
        assertEquals(listOf(NegativeFilter, BlackWhiteFilter, GrayscaleFilter), ImageFilter.standard())
        ImageFilter.standard().forEach {
            assertEquals(bundle.getString(it.textKey), (entry(it).lookup("#lblName") as Label).text)
        }
    }

    /** Use case: without a picture no filter can be chosen. */
    @Test
    fun disablesTheFiltersWithoutAPicture() {
        layout()
        assertTrue(button(NegativeFilter).isDisabled)

        fx { panel.image = picture() }

        assertFalse(button(NegativeFilter).isDisabled)
        assertFalse(button(BlackWhiteFilter).isDisabled)
    }

    /**
     * Use case: a click on a filter reports it; the picture of the panel stays.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun reportsTheChosenFilter(robot: FxRobot) {
        val picture = picture()
        val chosen = mutableListOf<ImageFilter<*>>()
        fx {
            panel.image = picture
            panel.onOpenFilter = EventHandler { chosen.add(it.filter) }
        }
        layout()

        robot.clickOn(button(BlackWhiteFilter))
        robot.clickOn(button(NegativeFilter))
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(listOf(BlackWhiteFilter, NegativeFilter), chosen)
        assertSame(picture, panel.image)
    }

    /** Use case: an FXML file of a caller declares the panel without arguments; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.ImageFilterPanel?>
            <ImageFilterPanel xmlns:fx="http://javafx.com/fxml" fx:id="pnlFilters"/>
        """.trimIndent()
        lateinit var loaded: ImageFilterPanel
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("pnlFilters", loaded.id)
        assertNotNull(loaded.panes.single())
    }

    private fun layout() = fx {
        panel.scene.root.applyCss()
        panel.scene.root.layout()
    }

    private fun entry(filter: ImageFilter<*>) = panel.lookup("#operation-${filter.id}") as ImageFilterButton

    private fun button(filter: ImageFilter<*>) = entry(filter).lookup("#btnFilter") as Button

    private fun picture(): Image = WritableImage(4, 3)
}
