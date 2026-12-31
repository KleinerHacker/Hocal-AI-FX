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

import org.lwjgl.opencl.CL10.CL_CONTEXT_PLATFORM
import org.lwjgl.opencl.CL10.CL_DEVICE_TYPE_ALL
import org.lwjgl.opencl.CL10.CL_DEVICE_TYPE_GPU
import org.lwjgl.opencl.CL10.CL_MEM_COPY_HOST_PTR
import org.lwjgl.opencl.CL10.CL_MEM_READ_ONLY
import org.lwjgl.opencl.CL10.CL_MEM_WRITE_ONLY
import org.lwjgl.opencl.CL10.CL_PROGRAM_BUILD_LOG
import org.lwjgl.opencl.CL10.CL_SUCCESS
import org.lwjgl.opencl.CL10.clBuildProgram
import org.lwjgl.opencl.CL10.clCreateBuffer
import org.lwjgl.opencl.CL10.clCreateCommandQueue
import org.lwjgl.opencl.CL10.clCreateContext
import org.lwjgl.opencl.CL10.clCreateProgramWithSource
import org.lwjgl.opencl.CL10.clEnqueueNDRangeKernel
import org.lwjgl.opencl.CL10.clEnqueueReadBuffer
import org.lwjgl.opencl.CL10.clGetDeviceIDs
import org.lwjgl.opencl.CL10.clGetPlatformIDs
import org.lwjgl.opencl.CL10.clGetProgramBuildInfo
import org.lwjgl.system.Configuration
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.MemoryUtil.NULL
import org.lwjgl.system.Platform
import org.pcsoft.app.hocal.gpu.GpuException
import java.nio.ByteBuffer
import java.nio.IntBuffer

/** Fails with a [GpuException] if the OpenCL call of [step] did not succeed. */
internal fun verify(code: Int, step: String) {
    if (code != CL_SUCCESS) throw GpuException("OpenCL $step failed: $code")
}

/** The context and the command queue on one OpenCL device, and the calls that need them. */
internal class ClSession private constructor(
    private val device: Long,
    private val context: ClContext,
    private val queue: ClQueue,
) : AutoCloseable {
    /** The compiled program of [source]. */
    fun program(source: String): ClProgram = MemoryStack.stackPush().use { stack ->
        val error = stack.mallocInt(1)
        val handle = clCreateProgramWithSource(context.id, source as CharSequence, error)
        verify(error.get(0), "program")
        val program = ClProgram(handle)
        val result = clBuildProgram(program.id, device, "" as CharSequence, null, NULL)
        if (result != CL_SUCCESS) {
            val log = program.use { buildLog(it) }
            throw GpuException("OpenCL program cannot be built ($result): $log")
        }
        program
    }

    /** A buffer the kernel reads, filled with [values]. */
    fun inputBuffer(values: FloatArray): ClBuffer {
        val error = IntArray(1)
        val buffer = clCreateBuffer(context.id, CL_MEM_READ_ONLY or CL_MEM_COPY_HOST_PTR, values, error)
        verify(error[0], "input buffer")
        return ClBuffer(buffer)
    }

    /** A buffer the kernel writes, for [size] floats. */
    fun outputBuffer(size: Int): ClBuffer = MemoryStack.stackPush().use { stack ->
        val error = stack.mallocInt(1)
        val buffer = clCreateBuffer(context.id, CL_MEM_WRITE_ONLY, size.toLong() * Float.SIZE_BYTES, error)
        verify(error.get(0), "output buffer")
        ClBuffer(buffer)
    }

    /** Runs [kernel] once for every position of the range. */
    fun execute(kernel: ClKernel, width: Int, height: Int) = MemoryStack.stackPush().use { stack ->
        val range = stack.mallocPointer(2).put(0, width.toLong()).put(1, height.toLong())
        verify(clEnqueueNDRangeKernel(queue.id, kernel.id, 2, null, range, null, null, null), "execution")
    }

    /** Copies [buffer] into [target], after the kernels before it are done. */
    fun read(buffer: ClBuffer, target: FloatArray) =
        verify(clEnqueueReadBuffer(queue.id, buffer.id, true, 0L, target, null, null), "reading the result")

    override fun close() {
        queue.close()
        context.close()
    }

    private fun buildLog(program: ClProgram): String = MemoryStack.stackPush().use { stack ->
        val size = stack.mallocPointer(1)
        verify(
            clGetProgramBuildInfo(program.id, device, CL_PROGRAM_BUILD_LOG, null as ByteBuffer?, size),
            "build log",
        )
        val log = MemoryUtil.memAlloc(size.get(0).toInt())
        try {
            verify(clGetProgramBuildInfo(program.id, device, CL_PROGRAM_BUILD_LOG, log, null), "build log")
            MemoryUtil.memUTF8(log).trimEnd('\u0000')
        } finally {
            MemoryUtil.memFree(log)
        }
    }

    companion object {
        /** A session on the first GPU, without one on the first device of another kind; `null` without a device. */
        fun open(): ClSession? {
            chooseLibrary()
            MemoryStack.stackPush().use { stack ->
                val count = stack.mallocInt(1)
                if (clGetPlatformIDs(null, count) != CL_SUCCESS || count.get(0) == 0) return null
                val platforms = stack.mallocPointer(count.get(0))
                verify(clGetPlatformIDs(platforms, null as IntBuffer?), "platforms")

                for (type in listOf(CL_DEVICE_TYPE_GPU, CL_DEVICE_TYPE_ALL)) {
                    for (index in 0 until platforms.capacity()) {
                        val platform = platforms.get(index)
                        val devices = stack.mallocInt(1)
                        if (clGetDeviceIDs(platform, type, null, devices) != CL_SUCCESS || devices.get(0) == 0) continue
                        val found = stack.mallocPointer(devices.get(0))
                        verify(clGetDeviceIDs(platform, type, found, null as IntBuffer?), "devices")
                        return open(stack, platform, found.get(0))
                    }
                }
            }
            return null
        }

        // LWJGL asks Linux for "libOpenCL.so", which only the development package brings; a graphics driver installs
        // the versioned file alone. Has to happen before the first OpenCL call.
        private fun chooseLibrary() {
            if (Platform.get() == Platform.LINUX && Configuration.OPENCL_LIBRARY_NAME.get() == null) {
                Configuration.OPENCL_LIBRARY_NAME.set("libOpenCL.so.1")
            }
        }

        private fun open(stack: MemoryStack, platform: Long, device: Long): ClSession {
            val properties = stack.mallocPointer(3)
                .put(0, CL_CONTEXT_PLATFORM.toLong())
                .put(1, platform)
                .put(2, NULL)
            val error = stack.mallocInt(1)
            val handle = clCreateContext(properties, device, null, NULL, error)
            verify(error.get(0), "context")
            val context = ClContext(handle)
            val queue = clCreateCommandQueue(context.id, device, NULL, error)
            if (error.get(0) != CL_SUCCESS) context.close()
            verify(error.get(0), "command queue")
            return ClSession(device, context, ClQueue(queue))
        }
    }
}
