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
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/** Integration test of the panel of the video filters, shown in a real stage. */
@ExtendWith(ApplicationExtension::class)
class VideoFilterPanelIT {

    private lateinit var panel: VideoFilterPanel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows the panel.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        panel = VideoFilterPanel()
        stage.scene = Scene(Group(panel), 400.0, 500.0)
        stage.show()
    }

    /**
     * Use case: the group "Color Filters" is open and holds the three filters in their order, each with its name; they
     * can be pressed, although they do nothing yet.
     */
    @Test
    fun showsTheFiltersInTheirGroup() {
        fx {
            panel.applyCss()
            panel.layout()
        }

        val pane = panel.panes.single() as VideoOperationGroupPane
        assertEquals(bundle.getString("component.videoOperation.group.color"), pane.text)
        assertEquals(pane, panel.expandedPane)
        val names = listOf("negative", "blackWhite", "grayscale").map { id ->
            val filter = panel.lookup("#operation-$id") as VideoFilterButton
            val button = filter.lookup("#btnFilter") as Button
            fx { button.fire() }
            assertEquals(false, button.isDisabled)
            (filter.lookup("#lblName") as Label).text
        }
        assertEquals(
            listOf("negative", "blackWhite", "grayscale")
                .map { bundle.getString("component.videoFilterPanel.filter.$it") },
            names,
        )
    }

    /** Use case: the open group is read and chosen by its id; any other value closes all. */
    @Test
    fun opensAndClosesItsGroup() {
        assertEquals("color", panel.expandedGroup)

        fx { panel.expandedGroup = "" }
        assertNull(panel.expandedGroup)

        fx { panel.expandedGroup = "color" }
        assertEquals("color", panel.expandedGroup)
    }
}
