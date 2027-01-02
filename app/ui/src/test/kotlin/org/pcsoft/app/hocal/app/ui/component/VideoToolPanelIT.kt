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
import javafx.event.EventHandler
import javafx.scene.control.Button
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/** Integration test of the video tool panel, shown in a real stage and operated on its real controls. */
@ExtendWith(ApplicationExtension::class)
class VideoToolPanelIT {

    private lateinit var panel: VideoToolPanel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows the panel.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        panel = VideoToolPanel()
        stage.scene = Scene(Group(panel), 400.0, 500.0)
        stage.show()
    }

    /**
     * Use case: the group "General" is open and holds the trim tool as a button without text, named by its tooltip.
     */
    @Test
    fun showsTheTrimToolInTheGroupGeneral() {
        val button = trimButton()

        val pane = panel.panes.single()
        assertEquals(bundle.getString("component.videoOperation.group.general"), pane.text)
        assertEquals(pane, panel.expandedPane)
        assertEquals(bundle.getString("component.videoToolPanel.tool.trim"), button.tooltip.text)
        assertFalse(button.isDisabled)
    }

    /** Use case: pressing the tool asks for a trim. */
    @Test
    fun pressingTheToolAsksForATrim() {
        var asked = 0
        fx { panel.onTrim = EventHandler { asked++ } }

        fx { trimButton().fire() }

        assertEquals(1, asked)
    }

    /** Use case: while nothing can be trimmed, the button is disabled and asks for nothing. */
    @Test
    fun aDisabledToolAsksForNothing() {
        var asked = 0
        fx { panel.onTrim = EventHandler { asked++ } }

        fx { panel.trimDisabledProperty.set(true) }
        val button = trimButton()
        fx { button.fire() }

        assertTrue(button.isDisabled)
        assertEquals(0, asked)
    }

    private fun trimButton(): Button {
        fx {
            panel.applyCss()
            panel.layout()
        }
        return panel.lookup("#operation-trim") as Button
    }
}
