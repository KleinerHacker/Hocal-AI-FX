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

/**
 * A filter of the image: an [ImageOperation] that computes a new image from all of its pixels. Every filter brings the
 * same computation twice, as [cpuKernel] for the processor and as [gpuKernel] for the GPU; which one runs is decided by
 * the [FilterRuntime] alone, and the runtime is the only way to apply a filter.
 *
 * Both get the same input: the pixels as floats from 0 to 1, four per pixel (red, green, blue, alpha), row by row, the
 * width, the height and the settings.
 *
 * @param S The settings class of the filter; every filter has one of its own, also a filter without settings.
 */
interface ImageFilter<S : FilterSettings> : ImageOperation {
    /** The settings with every value at its default. */
    val defaultSettings: S

    override val id: String get() = defaultSettings.filterId

    /**
     * The computation on the processor: computes the pixels of the rows [rows] of [output] from [input]. It is called
     * from several threads at once, each with rows of its own; it may read all of [input].
     */
    fun cpuKernel(input: FloatArray, output: FloatArray, width: Int, height: Int, rows: IntRange, settings: S)

    /**
     * The computation on the GPU: the source of an OpenCL C program with the settings written into it.
     *
     * Its kernel function is named `filter_image` and takes `__global const float* input`, `__global float* output`,
     * `const int width` and `const int height`. It runs once per pixel, with `get_global_id(0)` as the column and
     * `get_global_id(1)` as the row.
     */
    fun gpuKernel(settings: S): String

    /**
     * Creates the controls of the settings; every filter window gets a set of its own, so that two windows never share
     * them. `null` for a filter without settings.
     */
    fun createSettings(): FilterSettingsControls<S>? = null

    /** [settings] if they are those of this filter, otherwise the [defaultSettings]. */
    fun settingsOrDefault(settings: FilterSettings?): S =
        if (defaultSettings.javaClass.isInstance(settings)) defaultSettings.javaClass.cast(settings) else defaultSettings

    companion object {
        /** The filters of the application in the order they are shown; a new filter is registered here. */
        fun standard(): List<ImageFilter<*>> = listOf(NegativeFilter, BlackWhiteFilter, GrayscaleFilter)
    }
}
