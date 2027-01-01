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

import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings

/** Turns the picture into its negative: every colour channel is inverted, the alpha channel stays. It has no settings. */
data object NegativeFilter : ImageFilter<NegativeFilterSettings> {
    override val defaultSettings: NegativeFilterSettings = NegativeFilterSettings
    override val textKey: String = "component.imageFilterPanel.filter.negative"
    override val icon: String = "negative"
    override val group: ImageOperationGroup = ColorFilterOperationGroup

    override fun cpuKernel(
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: NegativeFilterSettings,
    ) {
        for (pixel in rows.first * width * 4 until (rows.last + 1) * width * 4 step 4) {
            output[pixel] = 1f - input[pixel]
            output[pixel + 1] = 1f - input[pixel + 1]
            output[pixel + 2] = 1f - input[pixel + 2]
            output[pixel + 3] = input[pixel + 3]
        }
    }

    override fun gpuKernel(settings: NegativeFilterSettings): String =
        """
        __kernel void filter_image(__global const float* input, __global float* output,
                                   const int width, const int height) {
            const size_t pixel = (get_global_id(1) * width + get_global_id(0)) * 4;
            output[pixel] = 1.0f - input[pixel];
            output[pixel + 1] = 1.0f - input[pixel + 1];
            output[pixel + 2] = 1.0f - input[pixel + 2];
            output[pixel + 3] = input[pixel + 3];
        }
        """.trimIndent()
}
