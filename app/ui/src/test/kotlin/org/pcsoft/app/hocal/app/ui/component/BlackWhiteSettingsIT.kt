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
import javafx.scene.control.CheckBox
import javafx.scene.control.ColorPicker
import javafx.scene.control.Label
import javafx.scene.control.Slider
import javafx.scene.paint.Color
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Integration test of the settings of the black and white filter, shown in a real stage and operated on their controls.
 */
@ExtendWith(ApplicationExtension::class)
class BlackWhiteSettingsIT {

    private lateinit var settings: BlackWhiteSettings

    /**
     * Shows the settings.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        settings = BlackWhiteSettings()
        stage.scene = Scene(settings, 300.0, 300.0)
        stage.show()
    }

    /** Use case: at first the threshold is one half, nothing is inverted and the colours are white and black. */
    @Test
    fun startsWithTheDefaults() {
        assertEquals(
            mapOf("threshold" to "0.50", "inverted" to "false", "light" to "#FFFFFF", "dark" to "#000000"),
            settings.valuesProperty.value,
        )
        assertEquals(0.5, (node("sldThreshold") as Slider).value)
        assertEquals("%.2f".format(0.5), (node("lblThreshold") as Label).text)
        assertEquals(Color.WHITE, picker("clrLight").value)
        assertEquals(Color.BLACK, picker("clrDark").value)
    }

    /** Use case: every control changes its setting. */
    @Test
    fun everyControlChangesItsSetting() {
        fx {
            (node("sldThreshold") as Slider).value = 0.253
            (node("chkInverted") as CheckBox).fire()
            picker("clrLight").value = Color.web("#FFCC00")
            picker("clrDark").value = Color.web("#102030")
        }

        assertEquals(
            mapOf("threshold" to "0.25", "inverted" to "true", "light" to "#FFCC00", "dark" to "#102030"),
            settings.valuesProperty.value,
        )
        assertEquals("%.2f".format(0.25), (node("lblThreshold") as Label).text)
    }

    private fun node(id: String) = checkNotNull(settings.lookup("#$id")) { "No element with the id $id" }

    private fun picker(id: String) = node(id) as ColorPicker
}
