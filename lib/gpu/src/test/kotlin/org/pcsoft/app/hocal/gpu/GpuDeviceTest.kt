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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.File
import java.lang.module.ModuleFinder
import java.nio.file.Path

class GpuDeviceTest {
    private val invert = """
        __kernel void invert(__global const float* input, __global float* output,
                             const int width, const int height) {
            const size_t pixel = (get_global_id(1) * width + get_global_id(0)) * 4;
            for (int channel = 0; channel < 4; channel++) {
                output[pixel + channel] = 1.0f - input[pixel + channel];
            }
        }
    """.trimIndent()

    private val picture = FloatArray(3 * 2 * 4) { it / 32f }

    // Without an OpenCL device there is nothing to test; where one is installed for the test, as in the pipeline, the
    // variable HOCAL_OPENCL_REQUIRED turns that into a failure.
    private fun openDevice(): GpuDevice {
        val required = System.getenv("HOCAL_OPENCL_REQUIRED") != null
        val device = try {
            GpuDevice.open()
        } catch (exception: GpuException) {
            if (required) throw exception
            null
        }
        if (required) assertNotNull(device, "OpenCL is installed, but not found")
        assumeTrue(device != null, "No OpenCL device")
        return device!!
    }

    /**
     * Use case: a compiled kernel runs once per pixel of a picture and can be run again.
     */
    @Test
    fun kernelRunsOncePerPixel() {
        openDevice().use { device ->
            device.compile(invert, "invert").use { kernel ->
                val expected = FloatArray(picture.size) { 1f - picture[it] }

                assertArrayEquals(expected, kernel.run(picture, 3, 2), 0.0001f)
                assertArrayEquals(picture, kernel.run(kernel.run(picture, 3, 2), 3, 2), 0.0001f)
            }
        }
    }

    /**
     * Use case: a source that cannot be compiled is reported with the message of the compiler.
     */
    @Test
    fun brokenSourceIsReported() {
        openDevice().use { device ->
            val exception = assertThrows<GpuException> { device.compile("__kernel void broken(", "broken") }

            assertTrue("cannot be built" in exception.message!!, exception.message)
        }
    }

    /**
     * Use case: asking for a function the source does not have is reported.
     */
    @Test
    fun missingFunctionIsReported() {
        openDevice().use { device ->
            assertThrows<GpuException> { device.compile(invert, "unknown") }
        }
    }

    /**
     * Use case: values that are no picture of the given size never reach the device.
     */
    @Test
    fun wrongSizeIsRefused() {
        openDevice().use { device ->
            device.compile(invert, "invert").use { kernel ->
                assertThrows<IllegalArgumentException> { kernel.run(picture, 4, 2) }
            }
        }
    }

    /**
     * Use case: after a kernel or its device is closed, running it fails instead of reaching released native objects;
     * closing again does nothing.
     */
    @Test
    fun closedKernelAndDeviceCannotRun() {
        val device = openDevice()
        val closed = device.compile(invert, "invert")
        val orphaned = device.compile(invert, "invert")

        closed.close()
        closed.close()
        assertThrows<IllegalStateException> { closed.run(picture, 3, 2) }

        device.close()
        device.close()
        assertThrows<IllegalStateException> { orphaned.run(picture, 3, 2) }
        assertThrows<IllegalStateException> { device.compile(invert, "invert") }
        orphaned.close()
    }

    /**
     * Use case: the build of the application names the module of the LWJGL natives, so that they are loaded on the
     * module path; that module has to exist under this name.
     */
    @Test
    fun nativesModuleHasTheNameTheBuildUses() {
        val jars = System.getProperty("java.class.path").split(File.pathSeparator)
            .filter { File(it).name.startsWith("lwjgl") && "natives" in File(it).name }
            .map(Path::of)

        val names = ModuleFinder.of(*jars.toTypedArray()).findAll().map { it.descriptor().name() }

        assertTrue("org.lwjgl.natives" in names, "Modules of $jars: $names")
    }
}
