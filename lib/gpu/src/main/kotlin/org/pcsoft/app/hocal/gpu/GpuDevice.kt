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

package org.pcsoft.app.hocal.gpu

import org.pcsoft.app.hocal.gpu.internal.ClSession

/**
 * A device that runs OpenCL kernels on pictures. It holds native resources: close it, or keep it as long as the
 * application runs. It is not thread safe.
 */
class GpuDevice private constructor(private val session: ClSession) : AutoCloseable {
    /**
     * Compiles [source], an OpenCL C program, and takes its kernel function [function].
     *
     * The function takes `__global const float* input`, `__global float* output`, `const int width` and
     * `const int height`. It runs once per pixel, with `get_global_id(0)` as the column and `get_global_id(1)` as the
     * row. A pixel is four floats (red, green, blue, alpha), the pixels follow row by row.
     *
     * @throws GpuException If the source cannot be compiled or has no such function.
     * @throws IllegalStateException If the device is closed.
     */
    fun compile(source: String, function: String): GpuKernel {
        val program = session.program(source)
        return try {
            GpuKernel(session, program, program.kernel(function))
        } catch (exception: GpuException) {
            program.close()
            throw exception
        }
    }

    /** Releases the device; its kernels cannot run afterwards. */
    override fun close() = session.close()

    companion object {
        /**
         * Opens the first GPU, without one the first OpenCL device of another kind.
         *
         * @return The device; `null` without an OpenCL platform or device.
         * @throws GpuException If OpenCL cannot be loaded or used.
         */
        fun open(): GpuDevice? = try {
            ClSession.open()?.let(::GpuDevice)
        } catch (exception: LinkageError) {
            throw GpuException("OpenCL cannot be loaded", exception)
        } catch (exception: RuntimeException) {
            throw GpuException("OpenCL cannot be used", exception)
        }
    }
}
