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

import org.pcsoft.app.hocal.gpu.internal.ClKernel
import org.pcsoft.app.hocal.gpu.internal.ClProgram
import org.pcsoft.app.hocal.gpu.internal.ClSession

/** A compiled kernel of a [GpuDevice], see [GpuDevice.compile]. It can run any number of times until it is closed. */
class GpuKernel internal constructor(
    private val session: ClSession,
    private val program: ClProgram,
    private val kernel: ClKernel,
) : AutoCloseable {
    /**
     * Runs the kernel over a picture.
     *
     * @param input Four floats per pixel, row by row.
     * @return The output of the kernel, laid out like [input].
     * @throws IllegalArgumentException If [input] does not fit the size.
     * @throws IllegalStateException If the kernel or its device is closed.
     * @throws GpuException If the device fails, for instance for a picture that is too large for it.
     */
    fun run(input: FloatArray, width: Int, height: Int): FloatArray {
        require(input.size == width * height * CHANNELS) {
            "${input.size} values are no picture of $width x $height pixels"
        }
        val output = FloatArray(input.size)
        session.inputBuffer(input).use { source ->
            session.outputBuffer(output.size).use { target ->
                kernel.argument(0, source)
                kernel.argument(1, target)
                kernel.argument(2, width)
                kernel.argument(3, height)
                session.execute(kernel, width, height)
                session.read(target, output)
            }
        }
        return output
    }

    /** Releases the kernel and its program. */
    override fun close() {
        kernel.close()
        program.close()
    }

    private companion object {
        const val CHANNELS = 4
    }
}
