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

package org.pcsoft.app.hocal.gpu.internal

import org.lwjgl.opencl.CL10.clCreateKernel
import org.lwjgl.opencl.CL10.clReleaseCommandQueue
import org.lwjgl.opencl.CL10.clReleaseContext
import org.lwjgl.opencl.CL10.clReleaseKernel
import org.lwjgl.opencl.CL10.clReleaseMemObject
import org.lwjgl.opencl.CL10.clReleaseProgram
import org.lwjgl.opencl.CL10.clSetKernelArg1i
import org.lwjgl.opencl.CL10.clSetKernelArg1p

/** A native OpenCL object; it is released once, by the first [close]. */
internal abstract class ClObject(private val handle: Long, private val release: (Long) -> Int) : AutoCloseable {
    private var closed = false

    /** The native handle. It fails once the object is released, because OpenCL does not check that itself. */
    val id: Long
        get() {
            check(!closed) { "${javaClass.simpleName} is closed" }
            return handle
        }

    override fun close() {
        if (closed) return
        closed = true
        release(handle)
    }
}

internal class ClContext(handle: Long) : ClObject(handle, ::clReleaseContext)

internal class ClQueue(handle: Long) : ClObject(handle, ::clReleaseCommandQueue)

internal class ClBuffer(handle: Long) : ClObject(handle, ::clReleaseMemObject)

internal class ClProgram(handle: Long) : ClObject(handle, ::clReleaseProgram) {
    /** The kernel of the function [function] of this program. */
    fun kernel(function: String): ClKernel {
        val error = IntArray(1)
        val kernel = clCreateKernel(id, function as CharSequence, error)
        verify(error[0], "kernel $function")
        return ClKernel(kernel)
    }
}

internal class ClKernel(handle: Long) : ClObject(handle, ::clReleaseKernel) {
    fun argument(index: Int, buffer: ClBuffer) = verify(clSetKernelArg1p(id, index, buffer.id), "argument $index")

    fun argument(index: Int, value: Int) = verify(clSetKernelArg1i(id, index, value), "argument $index")
}
