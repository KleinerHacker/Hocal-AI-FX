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
import org.lwjgl.opencl.CL10.clCreateKernel
import org.lwjgl.opencl.CL10.clCreateProgramWithSource
import org.lwjgl.opencl.CL10.clEnqueueNDRangeKernel
import org.lwjgl.opencl.CL10.clEnqueueReadBuffer
import org.lwjgl.opencl.CL10.clGetDeviceIDs
import org.lwjgl.opencl.CL10.clGetPlatformIDs
import org.lwjgl.opencl.CL10.clGetProgramBuildInfo
import org.lwjgl.opencl.CL10.clReleaseKernel
import org.lwjgl.opencl.CL10.clReleaseMemObject
import org.lwjgl.opencl.CL10.clReleaseProgram
import org.lwjgl.opencl.CL10.clSetKernelArg1f
import org.lwjgl.opencl.CL10.clSetKernelArg1i
import org.lwjgl.opencl.CL10.clSetKernelArg1p
import org.lwjgl.system.Configuration
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.MemoryUtil.NULL
import org.lwjgl.system.Platform
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.nio.IntBuffer

/**
 * Runs the [FilterKernel] of a filter on an OpenCL device. Context and queue live as long as the application; a program
 * is compiled once per kernel.
 */
internal class OpenClFilterExecutor private constructor(
    private val device: Long,
    private val context: Long,
    private val queue: Long,
) : FilterExecutor {
    private val programs = HashMap<FilterKernel, Long>()

    override fun run(
        filter: ImageFilter,
        input: FloatArray,
        width: Int,
        height: Int,
        settings: Map<String, String>,
    ): FloatArray {
        val output = FloatArray(input.size)
        val program = programs[filter.kernel] ?: build(filter.kernel).also { programs[filter.kernel] = it }
        var source = NULL
        var target = NULL
        var kernel = NULL
        try {
            MemoryStack.stackPush().use { stack ->
                val error = IntArray(1)
                val flags = CL_MEM_READ_ONLY or CL_MEM_COPY_HOST_PTR
                source = clCreateBuffer(context, flags, input, error)
                verify(error[0], "input buffer")

                val targetError = stack.mallocInt(1)
                target = clCreateBuffer(context, CL_MEM_WRITE_ONLY, output.size * 4L, targetError)
                verify(targetError.get(0), "output buffer")

                kernel = clCreateKernel(program, filter.kernel.name as CharSequence, error)
                verify(error[0], "kernel ${filter.kernel.name}")
                verify(clSetKernelArg1p(kernel, 0, source), "argument input")
                verify(clSetKernelArg1p(kernel, 1, target), "argument output")
                verify(clSetKernelArg1i(kernel, 2, width), "argument width")
                verify(clSetKernelArg1i(kernel, 3, height), "argument height")
                filter.kernel.parameters(settings).forEachIndexed { index, value ->
                    verify(clSetKernelArg1f(kernel, 4 + index, value), "parameter $index")
                }

                val size = stack.mallocPointer(2).put(0, width.toLong()).put(1, height.toLong())
                verify(clEnqueueNDRangeKernel(queue, kernel, 2, null, size, null, null, null), "execution")
                verify(clEnqueueReadBuffer(queue, target, true, 0L, output, null, null), "reading the result")
            }
        } finally {
            if (kernel != NULL) clReleaseKernel(kernel)
            if (source != NULL) clReleaseMemObject(source)
            if (target != NULL) clReleaseMemObject(target)
        }
        return output
    }

    private fun build(kernel: FilterKernel): Long = MemoryStack.stackPush().use { stack ->
        val error = stack.mallocInt(1)
        val program = clCreateProgramWithSource(context, kernel.source as CharSequence, error)
        verify(error.get(0), "program ${kernel.name}")
        val result = clBuildProgram(program, device, "" as CharSequence, null, NULL)
        if (result != CL_SUCCESS) {
            val log = buildLog(program)
            clReleaseProgram(program)
            error("OpenCL program ${kernel.name} cannot be built ($result): $log")
        }
        program
    }

    private fun buildLog(program: Long): String = MemoryStack.stackPush().use { stack ->
        val size = stack.mallocPointer(1)
        verify(clGetProgramBuildInfo(program, device, CL_PROGRAM_BUILD_LOG, null as ByteBuffer?, size), "build log")
        val log = MemoryUtil.memAlloc(size.get(0).toInt())
        try {
            verify(clGetProgramBuildInfo(program, device, CL_PROGRAM_BUILD_LOG, log, null), "build log")
            MemoryUtil.memUTF8(log).trimEnd('\u0000')
        } finally {
            MemoryUtil.memFree(log)
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(OpenClFilterExecutor::class.java)

        /**
         * The executor of the first GPU, without one of the first OpenCL device of another kind; `null` without an
         * OpenCL library, platform or device.
         */
        fun create(): OpenClFilterExecutor? = try {
            chooseLibrary()
            connect()
        } catch (exception: LinkageError) {
            logger.info("OpenCL cannot be loaded, the filters run on the processor", exception)
            null
        } catch (exception: RuntimeException) {
            logger.info("OpenCL cannot be used, the filters run on the processor", exception)
            null
        }

        // LWJGL asks Linux for "libOpenCL.so", which only the development package brings; a graphics driver installs
        // the versioned file alone. Has to happen before the first OpenCL call.
        private fun chooseLibrary() {
            if (Platform.get() == Platform.LINUX && Configuration.OPENCL_LIBRARY_NAME.get() == null) {
                Configuration.OPENCL_LIBRARY_NAME.set("libOpenCL.so.1")
            }
        }

        private fun connect(): OpenClFilterExecutor? {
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

        private fun open(stack: MemoryStack, platform: Long, device: Long): OpenClFilterExecutor {
            val properties = stack.mallocPointer(3)
                .put(0, CL_CONTEXT_PLATFORM.toLong())
                .put(1, platform)
                .put(2, NULL)
            val error = stack.mallocInt(1)
            val context = clCreateContext(properties, device, null, NULL, error)
            verify(error.get(0), "context")
            val queue = clCreateCommandQueue(context, device, NULL, error)
            verify(error.get(0), "command queue")
            return OpenClFilterExecutor(device, context, queue)
        }

        private fun verify(code: Int, step: String) = check(code == CL_SUCCESS) { "OpenCL $step failed: $code" }
    }
}
