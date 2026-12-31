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

/**
 * Turns the picture into two colours: a pixel whose mean of red, green and blue, from 0 to 1, lies above the threshold
 * becomes the light colour, every other one, a mean equal to the threshold included, the dark colour. The alpha channel
 * stays.
 *
 * Settings, each with its default: [THRESHOLD] from 0 to 1 ([DEFAULT_THRESHOLD]), [INVERTED] `true` swaps the two
 * colours (`false`), [LIGHT] and [DARK] as `#RRGGBB` ([DEFAULT_LIGHT], [DEFAULT_DARK]).
 */
data object BlackWhiteFilter : ImageFilter {
    /** The key of the threshold. */
    const val THRESHOLD: String = "threshold"

    /** The key of the swap of the two colours. */
    const val INVERTED: String = "inverted"

    /** The key of the light colour. */
    const val LIGHT: String = "light"

    /** The key of the dark colour. */
    const val DARK: String = "dark"

    /** The threshold without a setting. */
    const val DEFAULT_THRESHOLD: Float = 0.5f

    /** The light colour without a setting: white. */
    const val DEFAULT_LIGHT: String = "#FFFFFF"

    /** The dark colour without a setting: black. */
    const val DEFAULT_DARK: String = "#000000"

    override val id: String = "blackWhite"
    override val textKey: String = "component.imageFilterPanel.filter.blackWhite"
    override val icon: String = "black-white"
    override val group: ImageOperationGroup = GeneralOperationGroup

    override fun createSettings(): FilterSettings = BlackWhiteSettings()

    override fun cpuKernel(
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: Map<String, String>,
    ) {
        val parameters = Parameters.of(settings)
        for (pixel in rows.first * width * 4 until (rows.last + 1) * width * 4 step 4) {
            val sum = input[pixel] + input[pixel + 1] + input[pixel + 2]
            val colour = if (sum > parameters.limit) parameters.above else parameters.below
            colour.copyInto(output, pixel)
            output[pixel + 3] = input[pixel + 3]
        }
    }

    override fun gpuKernel(settings: Map<String, String>): String {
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
            fun of(settings: Map<String, String>): Parameters {
                val limit = (settings[THRESHOLD]?.toFloat() ?: DEFAULT_THRESHOLD) * 3f
                val light = channels(settings[LIGHT] ?: DEFAULT_LIGHT)
                val dark = channels(settings[DARK] ?: DEFAULT_DARK)
                return if (settings[INVERTED].toBoolean()) {
                    Parameters(limit, dark, light)
                } else {
                    Parameters(limit, light, dark)
                }
            }

            private fun channels(colour: String): FloatArray {
                require(colour.length == 7 && colour.startsWith('#')) { "Not a colour of the form #RRGGBB: $colour" }
                return FloatArray(3) { colour.substring(1 + it * 2, 3 + it * 2).toInt(16) / 255f }
            }
        }
    }
}
