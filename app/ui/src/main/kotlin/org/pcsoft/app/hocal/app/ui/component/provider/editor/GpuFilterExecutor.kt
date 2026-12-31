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

import org.pcsoft.app.hocal.gpu.GpuDevice
import org.pcsoft.app.hocal.gpu.GpuException
import org.pcsoft.app.hocal.gpu.GpuKernel
import org.pcsoft.app.hocal.model.project.history.FilterSettings
import org.slf4j.LoggerFactory

/**
 * Runs [ImageFilter.gpuKernel] on the GPU. Device and kernels live as long as the application; a kernel is compiled once
 * per source.
 */
internal class GpuFilterExecutor private constructor(private val device: GpuDevice) : FilterExecutor {
    private val kernels = HashMap<String, GpuKernel>()

    override fun <S : FilterSettings> run(
        filter: ImageFilter<S>,
        input: FloatArray,
        width: Int,
        height: Int,
        settings: S,
    ): FloatArray {
        val source = filter.gpuKernel(settings)
        val kernel = kernels.getOrPut(source) { device.compile(source, FUNCTION) }
        return kernel.run(input, width, height)
    }

    companion object {
        /** The name of the kernel function in the source of every filter. */
        private const val FUNCTION = "filter_image"

        private val logger = LoggerFactory.getLogger(GpuFilterExecutor::class.java)

        /** The executor on the device of [GpuDevice.open]; `null` without a usable one. */
        fun create(): GpuFilterExecutor? = try {
            GpuDevice.open()?.let(::GpuFilterExecutor)
        } catch (exception: GpuException) {
            logger.info("The GPU cannot be used, the filters run on the processor", exception)
            null
        }
    }
}
