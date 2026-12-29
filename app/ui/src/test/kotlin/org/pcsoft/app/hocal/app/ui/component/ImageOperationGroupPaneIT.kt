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

import javafx.scene.Group
import javafx.scene.Scene
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.GeneralOperationGroup
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/**
 * Integration test of the pane of an operation group, shown in a real stage.
 */
@ExtendWith(ApplicationExtension::class)
class ImageOperationGroupPaneIT {

    private lateinit var pane: ImageOperationGroupPane

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    /**
     * Shows an empty pane.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        pane = ImageOperationGroupPane()
        stage.scene = Scene(Group(pane), 300.0, 300.0)
        stage.show()
    }

    /** Use case: the title is the text of the group and goes away with the group. */
    @Test
    fun showsTheTitleOfTheGroup() {
        assertEquals("", pane.text)

        fx { pane.group = GeneralOperationGroup }
        assertEquals(bundle.getString("component.imageOperation.group.general"), pane.text)

        fx { pane.group = null }
        assertEquals("", pane.text)
    }

    /** Use case: the buttons handed to the pane are shown in their order. */
    @Test
    fun showsItsButtons() {
        lateinit var first: ImageOperationButton
        lateinit var second: ImageOperationButton
        fx {
            first = ImageOperationButton().also { it.id = "first" }
            second = ImageOperationButton().also { it.id = "second" }
            pane.buttons.setAll(first, second)
            pane.scene.root.applyCss()
            pane.scene.root.layout()
        }

        assertEquals(first, pane.lookup("#first"))
        assertEquals(second, pane.lookup("#second"))
        assertEquals(listOf(first, second), first.parent.childrenUnmodifiable)
        assertNull(pane.lookup("#third"))
    }
}
