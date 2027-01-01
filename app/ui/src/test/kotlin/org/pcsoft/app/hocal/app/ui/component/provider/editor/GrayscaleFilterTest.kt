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
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings
import org.testfx.framework.junit5.ApplicationExtension

@ExtendWith(ApplicationExtension::class)
class GrayscaleFilterTest {
    private val cpu = CpuFilterExecutor()

    /**
     * Use case: with equal weights a pixel gets the mean of red, green and blue in all three channels, the alpha
     * channel stays.
     */
    @Test
    fun equalWeightsGiveTheMean() {
        val output = filtered(floatArrayOf(0.3f, 0.6f, 0.9f, 0.5f), GrayscaleFilterSettings())

        assertArrayEquals(floatArrayOf(0.6f, 0.6f, 0.6f, 0.5f), output, 0.0001f)
    }

    /** Use case: a channel with a larger weight counts more for the grey. */
    @Test
    fun largerWeightCountsMore() {
        val red = floatArrayOf(1f, 0f, 0f, 1f)

        val output = filtered(red, GrayscaleFilterSettings(0.5, 0.25, 0.25))

        assertArrayEquals(floatArrayOf(0.5f, 0.5f, 0.5f, 1f), output, 0.0001f)
    }

    /** Use case: only the ratio of the weights matters, not how large they are. */
    @Test
    fun onlyTheRatioOfTheWeightsMatters() {
        val input = testPixels(9, 6)

        val small = cpu.run(GrayscaleFilter, input, 9, 6, GrayscaleFilterSettings(0.2, 0.4, 0.2))
        val large = cpu.run(GrayscaleFilter, input, 9, 6, GrayscaleFilterSettings(0.5, 1.0, 0.5))

        assertArrayEquals(small, large, 0.0001f)
    }

    /** Use case: with all weights 0 nothing counts, so the picture is black; the alpha channel stays. */
    @Test
    fun noWeightGivesBlack() {
        val output = filtered(floatArrayOf(1f, 0.5f, 0.25f, 0.75f), GrayscaleFilterSettings(0.0, 0.0, 0.0))

        assertArrayEquals(floatArrayOf(0f, 0f, 0f, 0.75f), output)
    }

    /** Use case: the filter is registered in the group "Color Filters" behind the black and white filter. */
    @Test
    fun filterIsRegisteredInTheColourGroup() {
        assertEquals(listOf(NegativeFilter, BlackWhiteFilter, GrayscaleFilter), ImageFilter.standard())
        assertEquals(ColorFilterOperationGroup, GrayscaleFilter.group)
        assertEquals("grayscale", GrayscaleFilter.id)
        assertEquals(GrayscaleFilterSettings(), GrayscaleFilter.defaultSettings)
    }

    private fun filtered(input: FloatArray, settings: GrayscaleFilterSettings): FloatArray =
        cpu.run(GrayscaleFilter, input, input.size / 4, 1, settings)
}
