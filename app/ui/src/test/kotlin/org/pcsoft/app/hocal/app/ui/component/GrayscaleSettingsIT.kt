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

import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.Slider
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Integration test of the settings of the grayscale filter, shown in a real stage and operated on their controls.
 */
@ExtendWith(ApplicationExtension::class)
class GrayscaleSettingsIT {

    private lateinit var settings: GrayscaleSettings

    /**
     * Shows the settings.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        settings = GrayscaleSettings()
        stage.scene = Scene(settings, 300.0, 300.0)
        stage.show()
    }

    /** Use case: at first the three weights are the same. */
    @Test
    fun startsWithEqualWeights() {
        assertEquals(GrayscaleFilterSettings(), settings.valueProperty.value)
        listOf("Red", "Green", "Blue").forEach {
            assertEquals(0.5, slider("sld$it").value)
            assertEquals("%.2f".format(0.5), label("lbl$it").text)
        }
    }

    /** Use case: every slider changes the weight of its channel, with two decimals. */
    @Test
    fun everySliderChangesItsWeight() {
        fx {
            slider("sldRed").value = 0.903
            slider("sldGreen").value = 0.3
            slider("sldBlue").value = 0.1
        }

        assertEquals(GrayscaleFilterSettings(0.9, 0.3, 0.1), settings.valueProperty.value)
        assertEquals("%.2f".format(0.9), label("lblRed").text)
        assertEquals("%.2f".format(0.3), label("lblGreen").text)
        assertEquals("%.2f".format(0.1), label("lblBlue").text)
    }

    private fun node(id: String) = checkNotNull(settings.lookup("#$id")) { "No element with the id $id" }

    private fun slider(id: String) = node(id) as Slider

    private fun label(id: String) = node(id) as Label
}
