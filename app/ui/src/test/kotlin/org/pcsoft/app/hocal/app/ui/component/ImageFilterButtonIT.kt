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
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.image.ImageView
import javafx.scene.text.Text
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.BlackWhiteFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.NegativeFilter
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.ResourceBundle

/**
 * Integration test of the button of an image filter, shown in a real stage.
 */
@ExtendWith(ApplicationExtension::class)
class ImageFilterButtonIT {

    private lateinit var filterButton: ImageFilterButton

    /**
     * Shows the button of the negative filter.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        filterButton = ImageFilterButton()
        filterButton.operation = NegativeFilter
        stage.scene = Scene(Group(filterButton), 200.0, 200.0)
        stage.show()
    }

    /**
     * Use case: a button of 64 x 64 shows the icon of the filter in 48 pixels, its name stands below; without a filter
     * there is neither.
     */
    @Test
    fun showsIconAboveTheName() {
        layout()
        val button = filterButton.lookup("#btnFilter") as Button
        val icon = filterButton.lookup("#icoIcon") as ImageView
        val label = filterButton.lookup("#lblName") as Label

        assertEquals(64.0 to 64.0, button.width to button.height)
        assertNotNull(icon.image)
        assertEquals(48.0, icon.fitWidth)
        assertEquals(ResourceBundle.getBundle("messages/bundle").getString(NegativeFilter.textKey), label.text)
        assertTrue(label.boundsInParent.minY >= button.boundsInParent.maxY)

        fx { filterButton.operation = null }

        assertNull(icon.image)
        assertEquals("", label.text)
    }

    /** Use case: a name too long for one line is shown completely in two, not cut off. */
    @Test
    fun showsALongNameCompletely() {
        fx { filterButton.operation = BlackWhiteFilter }
        layout()
        val label = filterButton.lookup("#lblName") as Label

        assertEquals(label.text, (label.lookup(".text") as Text).text)
    }

    /**
     * Use case: pressing the button reports it to the caller.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun reportsItsPress(robot: FxRobot) {
        var presses = 0
        fx { filterButton.onAction = EventHandler { presses++ } }
        layout()

        robot.clickOn(filterButton.lookup("#btnFilter"))
        WaitForAsyncUtils.waitForFxEvents()

        assertEquals(1, presses)
    }

    private fun layout() = fx {
        filterButton.scene.root.applyCss()
        filterButton.scene.root.layout()
    }
}
