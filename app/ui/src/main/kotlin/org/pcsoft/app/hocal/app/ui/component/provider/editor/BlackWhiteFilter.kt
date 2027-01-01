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

import org.pcsoft.app.hocal.app.ui.component.BlackWhiteSettings
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings

/**
 * Turns the picture into two colours: a pixel whose mean of red, green and blue, from 0 to 1, lies above the threshold
 * becomes the light colour, every other one, a mean equal to the threshold included, the dark colour. The alpha channel
 * stays.
 *
 * Its settings are [BlackWhiteFilterSettings].
 */
data object BlackWhiteFilter : ImageFilter<BlackWhiteFilterSettings> {
    override val defaultSettings: BlackWhiteFilterSettings = BlackWhiteFilterSettings()

    override val textKey: String = "component.imageFilterPanel.filter.blackWhite"
    override val icon: String = "black-white"
    override val group: ImageOperationGroup = ColorFilterOperationGroup

    override fun createSettings(): FilterSettingsControls<BlackWhiteFilterSettings> = BlackWhiteSettings()

    override fun cpuKernel(
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: BlackWhiteFilterSettings,
    ) {
        val parameters = Parameters.of(settings)
        for (pixel in rows.first * width * 4 until (rows.last + 1) * width * 4 step 4) {
            val sum = input[pixel] + input[pixel + 1] + input[pixel + 2]
            val colour = if (sum > parameters.limit) parameters.above else parameters.below
            colour.copyInto(output, pixel)
            output[pixel + 3] = input[pixel + 3]
        }
    }

    override fun gpuKernel(settings: BlackWhiteFilterSettings): String {
        val parameters = Parameters.of(settings)
        val (aboveRed, aboveGreen, aboveBlue) = parameters.above.map { "${it}f" }
        val (belowRed, belowGreen, belowBlue) = parameters.below.map { "${it}f" }
        return """
            __kernel void filter_image(__global const float* input, __global float* output,
                                       const int width, const int height) {
                const size_t pixel = (get_global_id(1) * width + get_global_id(0)) * 4;
                const float sum = input[pixel] + input[pixel + 1] + input[pixel + 2];
                const int above = sum > ${parameters.limit}f;
                output[pixel] = above ? $aboveRed : $belowRed;
                output[pixel + 1] = above ? $aboveGreen : $belowGreen;
                output[pixel + 2] = above ? $aboveBlue : $belowBlue;
                output[pixel + 3] = input[pixel + 3];
            }
        """.trimIndent()
    }

    // What both kernels compute with: the sum of the channels is compared with three times the threshold, so that no
    // division, which a device may round differently, takes part.
    private class Parameters(val limit: Float, val above: FloatArray, val below: FloatArray) {
        companion object {
            fun of(settings: BlackWhiteFilterSettings): Parameters {
                val limit = settings.threshold.toFloat() * 3f
                val light = channels(settings.light)
                val dark = channels(settings.dark)
                return if (settings.inverted) Parameters(limit, dark, light) else Parameters(limit, light, dark)
            }

            // The settings only hold colours of the form #RRGGBB.
            private fun channels(colour: String): FloatArray =
                FloatArray(3) { colour.substring(1 + it * 2, 3 + it * 2).toInt(16) / 255f }
        }
    }
}
