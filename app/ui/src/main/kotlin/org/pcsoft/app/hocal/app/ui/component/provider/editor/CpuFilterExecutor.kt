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

import org.pcsoft.app.hocal.model.project.history.FilterSettings
import java.util.stream.IntStream

/**
 * Runs the processor version of a filter: the picture is cut into horizontal stripes, which are computed in parallel.
 *
 * @param stripes The number of stripes, one per available core; a picture with fewer rows gets one per row.
 */
internal class CpuFilterExecutor(
    private val stripes: Int = Runtime.getRuntime().availableProcessors(),
) : FilterExecutor {
    override fun <S : FilterSettings> run(
        filter: ImageFilter<S>,
        input: FloatArray,
        width: Int,
        height: Int,
        settings: S,
    ): FloatArray {
        val output = FloatArray(input.size)
        compute(filter, input, output, width, height, 0 until height, settings)
        return output
    }

    /**
     * The parts a picture of [height] rows is computed in one after the other, so that the computation can pause or be
     * cancelled between two of them.
     */
    fun parts(height: Int): List<IntRange> {
        val count = maxOf(1, minOf(PARTS, height))
        return List(count) { height * it / count until height * (it + 1) / count }
    }

    /** Computes the [rows] of [output], in parallel stripes. */
    fun <S : FilterSettings> compute(
        filter: ImageFilter<S>,
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: S,
    ) {
        val size = rows.count()
        val count = maxOf(1, minOf(stripes, size))
        IntStream.range(0, count).parallel().forEach { stripe ->
            val part = rows.first + size * stripe / count until rows.first + size * (stripe + 1) / count
            filter.cpuKernel(input, output, width, height, part, settings)
        }
    }

    private companion object {
        const val PARTS = 16
    }
}
