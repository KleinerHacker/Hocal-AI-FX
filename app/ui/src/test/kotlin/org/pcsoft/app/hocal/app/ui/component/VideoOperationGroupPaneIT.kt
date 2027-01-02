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
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.GeneralVideoOperationGroup
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/** Integration test of one pane of a panel of video operations, shown in a real stage. */
@ExtendWith(ApplicationExtension::class)
class VideoOperationGroupPaneIT {

    private lateinit var pane: VideoOperationGroupPane

    /**
     * Shows the pane.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        pane = VideoOperationGroupPane()
        stage.scene = Scene(Group(pane), 400.0, 300.0)
        stage.show()
    }

    /** Use case: the pane is named after its group and shows the buttons it is given. */
    @Test
    fun showsTitleAndButtons() {
        assertEquals("", pane.text)
        val button = Button()

        fx {
            pane.group = GeneralVideoOperationGroup
            pane.buttons.add(button)
            pane.applyCss()
            pane.layout()
        }

        assertEquals(ResourceBundle.getBundle("messages/bundle").getString(GeneralVideoOperationGroup.titleKey), pane.text)
        assertTrue(button.scene != null)
    }
}
