/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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

import javafx.scene.Node

/**
 * A filter of the image: an [ImageOperation] that computes a new image from all of its pixels. Every filter brings the
 * same computation twice, as a [kernel] for the GPU and as [compute] for the processor; which one runs is decided by the
 * [FilterRuntime] alone, and the runtime is the only way to apply a filter.
 *
 * Both versions get the same input: the pixels as floats from 0 to 1, four per pixel (red, green, blue, alpha), row by
 * row, the width, the height and the settings.
 */
interface ImageFilter : ImageOperation {
    /** The version for the GPU. */
    val kernel: FilterKernel

    /**
     * The version for the processor: computes the pixels of the rows [rows] of [output] from [input]. It is called from
     * several threads at once, each with rows of its own; it may read all of [input].
     */
    fun compute(
        input: FloatArray,
        output: FloatArray,
        width: Int,
        height: Int,
        rows: IntRange,
        settings: Map<String, String>,
    )

    /** The control of the settings, shown below the selected filter; `null` for a filter without settings. */
    val settingsNode: Node? get() = null

    /** The settings as chosen at the moment, as the history entry keeps them. */
    val settings: Map<String, String> get() = emptyMap()

    companion object {
        /** The filters of the application in the order they are shown; a new filter is registered here. */
        fun standard(): List<ImageFilter> = listOf(NegativeFilter)
    }
}
