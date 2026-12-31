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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension

/** Test of the computation of the black and white filter. */
@ExtendWith(ApplicationExtension::class)
class BlackWhiteFilterTest {
    private val cpu = CpuFilterExecutor()

    private fun filtered(input: FloatArray, settings: Map<String, String> = emptyMap()) =
        cpu.run(BlackWhiteFilter, input, input.size / 4, 1, settings)

    private fun grey(value: Float, alpha: Float = 1f) = floatArrayOf(value, value, value, alpha)

    /**
     * Use case: a pixel whose mean is above one half becomes white, one below it black; the alpha channel stays.
     */
    @Test
    fun meanDecidesBetweenWhiteAndBlack() {
        val input = floatArrayOf(1f, 0.6f, 0.2f, 0.5f, 0.9f, 0.1f, 0.2f, 0.25f)

        val output = filtered(input)

        assertArrayEquals(floatArrayOf(1f, 1f, 1f, 0.5f, 0f, 0f, 0f, 0.25f), output)
    }

    /**
     * Use case: a mean equal to the threshold belongs to the dark colour.
     */
    @Test
    fun meanOnTheThresholdIsDark() {
        assertArrayEquals(grey(0f), filtered(grey(0.5f)))
    }

    /**
     * Use case: the user moves the threshold, so the same pixel changes its side.
     */
    @Test
    fun thresholdIsAdjustable() {
        assertArrayEquals(grey(1f), filtered(grey(0.3f), mapOf("threshold" to "0.20")))
        assertArrayEquals(grey(0f), filtered(grey(0.7f), mapOf("threshold" to "0.80")))
    }

    /**
     * Use case: two colours of the user's choice stand in for white and black, and inverting swaps them.
     */
    @Test
    fun coloursAreChosenAndSwapped() {
        val colours = mapOf("light" to "#FF0000", "dark" to "#0000FF")
        val input = grey(0.9f) + grey(0.1f)

        val normal = filtered(input, colours)
        val inverted = filtered(input, colours + ("inverted" to "true"))

        val red = floatArrayOf(1f, 0f, 0f, 1f)
        val blue = floatArrayOf(0f, 0f, 1f, 1f)
        assertArrayEquals(red + blue, normal)
        assertArrayEquals(blue + red, inverted)
    }

    /**
     * Use case: the filter is registered in the group "General" behind the negative and brings controls of its own.
     */
    @Test
    fun filterIsRegisteredInTheGeneralGroup() {
        assertEquals(listOf(NegativeFilter, BlackWhiteFilter), ImageFilter.standard())
        assertEquals(GeneralOperationGroup, BlackWhiteFilter.group)
        assertEquals("blackWhite", BlackWhiteFilter.id)
    }
}
