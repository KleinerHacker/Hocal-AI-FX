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
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.videoeditor.NegativeVideoFilter
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/** Integration test of the button of a video filter, shown in a real stage. */
@ExtendWith(ApplicationExtension::class)
class VideoFilterButtonIT {

    private lateinit var filter: VideoFilterButton

    /**
     * Shows the button.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        filter = VideoFilterButton()
        stage.scene = Scene(Group(filter), 200.0, 150.0)
        stage.show()
    }

    /**
     * Use case: the button shows the icon and the name of its filter, and what reads the screen aloud hears the name.
     */
    @Test
    fun showsItsOperation() {
        fx {
            filter.operation = NegativeVideoFilter
            filter.applyCss()
            filter.layout()
        }

        val name = ResourceBundle.getBundle("messages/bundle").getString(NegativeVideoFilter.textKey)
        val button = filter.lookup("#btnFilter") as Button
        assertEquals(name, (filter.lookup("#lblName") as Label).text)
        assertEquals(name, button.accessibleText)
        assertEquals(NegativeVideoFilter.icon, (button.graphic as HocalIcon).name)
    }
}
