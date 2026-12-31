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
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TitledPane
import javafx.scene.control.ToggleButton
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
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.GeneralOperationGroup
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.app.ui.component.provider.editor.compute
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperationGroup
import org.pcsoft.app.hocal.app.ui.component.provider.editor.NegativeFilter
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.ResourceBundle

/**
 * Integration test of the image filter panel, shown in a real stage and operated on its real controls. The filters run
 * on the processor.
 */
@ExtendWith(ApplicationExtension::class)
class ImageFilterPanelIT {

    private lateinit var stage: Stage
    private lateinit var panel: ImageFilterPanel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows the panel with the filters of the application.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        panel = ImageFilterPanel(runtime = FilterRuntime(null))
        stage.scene = Scene(Group(panel), 400.0, 500.0)
        stage.show()
    }

    /**
     * Use case: the caller reads and writes which group of filters is open. Writing no group closes all of them,
     * writing the id of a group opens it again.
     */
    @Test
    fun openGroupIsReadAndWritten() {
        assertEquals("general", panel.expandedGroup)

        fx { panel.expandedGroup = null }
        assertNull(panel.expandedGroup)

        fx { panel.expandedGroup = "general" }
        assertEquals("general", panel.expandedGroup)
    }

    /** Use case: the group "General" is open and shows the negative filter; no filter is selected. */
    @Test
    fun showsTheNegativeFilterInTheGeneralGroup() {
        layout()

        val pane = panel.lookup("#group-general") as TitledPane
        assertEquals(bundle.getString("component.imageOperation.group.general"), pane.text)
        assertTrue(pane.isExpanded)
        assertEquals(bundle.getString("component.imageFilterPanel.filter.negative"), filter("negative").tooltip.text)
        assertFalse(filter("negative").isSelected)
        assertNull(panel.selectedFilter)
    }

    /** Use case: without a selected filter "Apply" is invisible and disabled, even with a picture. */
    @Test
    fun hidesApplyWithoutASelection() {
        fx { panel.image = picture() }
        layout()

        assertFalse(apply().isVisible)
        assertTrue(apply().isDisabled)
    }

    /**
     * Use case: selecting a filter shows "Apply"; it stays disabled until there is a picture.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun enablesApplyWithAFilterAndAPicture(robot: FxRobot) {
        layout()

        robot.clickOn(filter("negative"))
        layout()

        assertSame(NegativeFilter, panel.selectedFilter)
        assertEquals(bundle.getString("component.imageFilterPanel.apply"), apply().text)
        assertTrue(apply().isVisible)
        assertTrue(apply().isDisabled)

        fx { panel.image = picture() }

        assertFalse(apply().isDisabled)
    }

    /**
     * Use case: "Apply" reports the request for the filter; computed, it gives the name, the history data and the inverted
     * picture. The picture of the panel stays.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun reportsTheResultOfTheFilter(robot: FxRobot) {
        val picture = picture()
        val reported = mutableListOf<ImageEditRequest>()
        fx {
            panel.image = picture
            panel.onApply = EventHandler { reported.add(it.request) }
        }
        layout()
        robot.clickOn(filter("negative"))
        layout()

        robot.clickOn(apply())
        WaitForAsyncUtils.waitForFxEvents()

        val request = reported.single()
        assertEquals(TaskKinds.FILTER, request.kind)
        val edit = request.compute(picture)
        assertEquals(bundle.getString("component.imageFilterPanel.filter.negative"), edit.name)
        assertEquals(FilterEntryData("negative"), edit.data)
        for (x in 0 until WIDTH) for (y in 0 until HEIGHT) {
            val expected = picture.pixelReader.getArgb(x, y) xor 0x00FFFFFF
            assertEquals(expected, edit.image.pixelReader.getArgb(x, y), "Pixel $x/$y")
        }
        assertSame(picture, panel.image)
    }

    /**
     * Use case: a filter with settings shows their node below the list; choosing a filter without settings removes it.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun showsTheSettingsOfTheSelectedFilter(robot: FxRobot) {
        lateinit var settings: Label
        fx {
            settings = Label("Amount")
            settings.id = "lblSettings"
            panel = ImageFilterPanel(listOf(NegativeFilter, SettingsFilter(settings)), FilterRuntime(null))
            stage.scene.root = Group(panel)
        }
        layout()
        assertNull(panel.lookup("#lblSettings"))

        robot.clickOn(filter("settings"))
        layout()

        assertSame(settings, panel.lookup("#lblSettings"))
        val list = panel.lookup("#lstFilters")
        assertTrue(settings.localToScene(settings.boundsInLocal).minY >= list.localToScene(list.boundsInLocal).maxY)

        robot.clickOn(filter("negative"))
        layout()

        assertNull(panel.lookup("#lblSettings"))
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
        assertNotNull(loaded.lookup("#btnApply"))
    }

    private fun layout() {
        fx {
            panel.scene.root.applyCss()
            panel.scene.root.layout()
        }
    }

    private fun filter(id: String): ToggleButton = panel.lookup("#operation-$id") as ToggleButton

    private fun apply(): Button = panel.lookup("#btnApply") as Button

    private fun picture(): Image {
        val image = WritableImage(WIDTH, HEIGHT)
        for (x in 0 until WIDTH) for (y in 0 until HEIGHT) {
            image.pixelWriter.setArgb(x, y, (0xFF shl 24) or (x * 60 shl 16) or (y * 80 shl 8) or 30)
        }
        return image
    }

    /** A filter with a settings node that leaves the picture as it is. */
    private class SettingsFilter(override val settingsNode: Node) : ImageFilter {
        override val id = "settings"
        override val textKey = "component.imageFilterPanel.filter.negative"
        override val icon = "negative"
        override val group: ImageOperationGroup = GeneralOperationGroup
        override fun cpuKernel(
            input: FloatArray,
            output: FloatArray,
            width: Int,
            height: Int,
            rows: IntRange,
            settings: Map<String, String>,
        ) = Unit

        override fun gpuKernel(settings: Map<String, String>): String = ""
    }

    private companion object {
        const val WIDTH = 4
        const val HEIGHT = 3
    }
}
