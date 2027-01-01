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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.testfx.framework.junit5.ApplicationExtension
import java.util.concurrent.ConcurrentLinkedQueue

@ExtendWith(ApplicationExtension::class)
class CpuFilterExecutorTest {
    /** Records the rows it is asked to compute. */
    private class Recording(private val calls: MutableCollection<IntRange>) :
        ImageFilter<NegativeFilterSettings> by NegativeFilter {
        override fun cpuKernel(
            input: FloatArray,
            output: FloatArray,
            width: Int,
            height: Int,
            rows: IntRange,
            settings: NegativeFilterSettings,
        ) {
            calls.add(rows)
        }
    }

    /**
     * Use case: the picture is cut into several stripes that cover every row exactly once.
     */
    @Test
    fun pictureIsCutIntoStripes() {
        val calls = ConcurrentLinkedQueue<IntRange>()

        CpuFilterExecutor(4).run(Recording(calls), testPixels(3, 10), 3, 10, NegativeFilterSettings)

        assertEquals(4, calls.size)
        assertEquals((0 until 10).toList(), calls.flatMap { it.toList() }.sorted())
    }

    /**
     * Use case: a picture with fewer rows than cores gets one stripe per row.
     */
    @Test
    fun flatPictureGetsOneStripePerRow() {
        val calls = ConcurrentLinkedQueue<IntRange>()

        CpuFilterExecutor(8).run(Recording(calls), testPixels(5, 2), 5, 2, NegativeFilterSettings)

        assertTrue(calls.size == 2 && calls.all { it.first == it.last }, "Stripes: $calls")
    }

    /**
     * Use case: computing in stripes gives the same picture as computing it in one piece.
     */
    @Test
    fun stripesGiveTheSameResultAsOnePiece() {
        val input = testPixels(7, 13)

        val whole = CpuFilterExecutor(1).run(NegativeFilter, input, 7, 13, NegativeFilterSettings)
        val striped = CpuFilterExecutor(5).run(NegativeFilter, input, 7, 13, NegativeFilterSettings)

        assertArrayEquals(whole, striped)
    }
}
