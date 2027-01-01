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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.testfx.framework.junit5.ApplicationExtension

@ExtendWith(ApplicationExtension::class)
class NegativeFilterTest {
    private val cpu = CpuFilterExecutor()

    /**
     * Use case: red, green and blue of every pixel are inverted, the alpha channel stays.
     */
    @Test
    fun coloursAreInvertedAndAlphaStays() {
        val output = cpu.run(NegativeFilter, floatArrayOf(0f, 0.25f, 1f, 0.5f), 1, 1, NegativeFilterSettings)

        assertArrayEquals(floatArrayOf(1f, 0.75f, 0f, 0.5f), output)
    }

    /**
     * Use case: applying the filter twice gives the original picture again.
     */
    @Test
    fun applyingTwiceGivesTheOriginal() {
        val input = testPixels(9, 6)

        val once = cpu.run(NegativeFilter, input, 9, 6, NegativeFilterSettings)
        val twice = cpu.run(NegativeFilter, once, 9, 6, NegativeFilterSettings)

        assertArrayEquals(input, twice, 0.0001f)
    }

    /**
     * Use case: the negative is registered as a filter of the group "Color Filters"; it has no controls and its settings are
     * the empty object.
     */
    @Test
    fun filterIsRegisteredInTheColourGroup() {
        assertEquals(NegativeFilter, ImageFilter.standard().first())
        assertEquals(ColorFilterOperationGroup, NegativeFilter.group)
        assertNull(NegativeFilter.createSettings())
        assertEquals(NegativeFilterSettings, NegativeFilter.defaultSettings)
    }
}
