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

/** A filter with a setting that reaches both versions: it adds the amount to every colour channel. */
internal class ShiftFilter(override val settings: Map<String, String> = mapOf("amount" to "0.25")) : ImageFilter {
    override val id: String = "shift"
    override val textKey: String = "component.imageFilterPanel.filter.negative"
    override val icon: String = "negative"
    override val group: ImageOperationGroup = GeneralOperationGroup

    override fun cpuKernel(
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: Map<String, String>,
    ) {
        val amount = settings.getValue("amount").toFloat()
        for (pixel in rows.first * width * 4 until (rows.last + 1) * width * 4) {
            output[pixel] = if (pixel % 4 == 3) input[pixel] else input[pixel] + amount
        }
    }

    override fun gpuKernel(settings: Map<String, String>): String =
        """
        __kernel void filter_image(__global const float* input, __global float* output,
                                   const int width, const int height) {
            const float amount = ${settings.getValue("amount").toFloat()}f;
            const size_t pixel = (get_global_id(1) * width + get_global_id(0)) * 4;
            output[pixel] = input[pixel] + amount;
            output[pixel + 1] = input[pixel + 1] + amount;
            output[pixel + 2] = input[pixel + 2] + amount;
            output[pixel + 3] = input[pixel + 3];
        }
        """.trimIndent()
}

/** Pixel values of a picture of [width] x [height], different in every channel of every pixel. */
internal fun testPixels(width: Int, height: Int): FloatArray =
    FloatArray(width * height * 4) { (it % 251) / 255f }
