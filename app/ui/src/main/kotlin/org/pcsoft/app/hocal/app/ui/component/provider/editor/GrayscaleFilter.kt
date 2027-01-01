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

import org.pcsoft.app.hocal.app.ui.component.GrayscaleSettings
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings

/**
 * Turns the picture into shades of grey: red, green and blue of every pixel get the weighted mean of the three, so that
 * a channel with a larger weight counts more. Only the ratio of the weights matters; with all weights 0 the picture is
 * black. The alpha channel stays.
 *
 * Its settings are [GrayscaleFilterSettings].
 */
data object GrayscaleFilter : ImageFilter<GrayscaleFilterSettings> {
    override val defaultSettings: GrayscaleFilterSettings = GrayscaleFilterSettings()

    override val textKey: String = "component.imageFilterPanel.filter.grayscale"
    override val icon: String = "grayscale"
    override val group: ImageOperationGroup = ColorFilterOperationGroup

    override fun createSettings(): FilterSettingsControls<GrayscaleFilterSettings> = GrayscaleSettings()

    override fun cpuKernel(
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: GrayscaleFilterSettings,
    ) {
        val (red, green, blue) = shares(settings)
        for (pixel in rows.first * width * 4 until (rows.last + 1) * width * 4 step 4) {
            val grey = red * input[pixel] + green * input[pixel + 1] + blue * input[pixel + 2]
            output[pixel] = grey
            output[pixel + 1] = grey
            output[pixel + 2] = grey
            output[pixel + 3] = input[pixel + 3]
        }
    }

    override fun gpuKernel(settings: GrayscaleFilterSettings): String {
        val (red, green, blue) = shares(settings).map { "${it}f" }
        return """
            __kernel void filter_image(__global const float* input, __global float* output,
                                       const int width, const int height) {
                const size_t pixel = (get_global_id(1) * width + get_global_id(0)) * 4;
                const float grey = $red * input[pixel] + $green * input[pixel + 1] + $blue * input[pixel + 2];
                output[pixel] = grey;
                output[pixel + 1] = grey;
                output[pixel + 2] = grey;
                output[pixel + 3] = input[pixel + 3];
            }
        """.trimIndent()
    }

    // The share of red, green and blue in the grey, what both kernels compute with: the weights divided by their sum.
    private fun shares(settings: GrayscaleFilterSettings): List<Float> {
        val weights = listOf(settings.red, settings.green, settings.blue)
        val sum = weights.sum()
        return weights.map { if (sum == 0.0) 0f else (it / sum).toFloat() }
    }
}
