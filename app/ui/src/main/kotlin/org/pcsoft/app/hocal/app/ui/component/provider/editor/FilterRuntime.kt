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

import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.scene.image.Image
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.gpu.GpuException
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.slf4j.LoggerFactory
import kotlin.math.roundToInt

/**
 * Runs the filters: on the GPU if there is a usable device, otherwise on all cores of the processor. It is the only
 * way to apply an [ImageFilter], and every applied filter comes with its history data. The computation runs in the
 * background, as the steps of an [ImageEditRequest].
 *
 * @param gpu The execution on the GPU; `null` without a device.
 * @param cpu The execution on the processor.
 */
class FilterRuntime internal constructor(
    private val gpu: FilterExecutor?,
    private val cpu: CpuFilterExecutor = CpuFilterExecutor(),
) {
    /** The property of [gpuAvailable]; it never changes. */
    val gpuAvailableProperty: ReadOnlyBooleanProperty = ReadOnlyBooleanWrapper(gpu != null).readOnlyProperty

    /** Whether a GPU device runs the filters. */
    val gpuAvailable: Boolean get() = gpuAvailableProperty.get()

    /**
     * Asks for [filter] to be applied with the settings it has now.
     *
     * @param name The name of the history entry, in the language of the user interface.
     * @return The request, whose steps compute the new picture together with its history data; the picture they are
     * given stays as it is.
     */
    fun request(filter: ImageFilter, name: String): ImageEditRequest {
        val settings = filter.settings
        return ImageEditRequest(TaskKinds.FILTER, name) { input, result ->
            var width = 0
            var height = 0
            var source = FloatArray(0)
            var target: FloatArray? = null
            var computed = false
            asyncStep(cancellable = true) {
                val image = input()
                width = image.width.toInt()
                height = image.height.toInt()
                source = read(image, width, height)
            }
            asyncStep(cancellable = true) {
                target = runOnDevice(filter, source, width, height, settings)
                computed = target != null
            }
            // Only without a result of the device; in parts, so that other work gets its turn in between.
            asyncForEach(
                items = {
                    if (computed) {
                        emptyList()
                    } else {
                        target = FloatArray(source.size)
                        cpu.parts(height)
                    }
                },
                cancellable = true,
            ) { rows -> cpu.compute(filter, source, checkNotNull(target), width, height, rows, settings) }
            asyncStep(cancellable = true) {
                val picture = write(checkNotNull(target), width, height)
                result(ImageEdit(name, FilterEntryData(filter.id, settings), picture))
            }
        }
    }

    // The result of the device, or null if the processor has to compute it.
    private fun runOnDevice(
        filter: ImageFilter,
        input: FloatArray,
        width: Int,
        height: Int,
        settings: Map<String, String>,
    ): FloatArray? {
        val device = gpu ?: return null
        return try {
            device.run(filter, input, width, height, settings)
        } catch (exception: GpuException) {
            // A picture may be too large for the device.
            logger.warn("Filter {} failed on the GPU, it runs on the processor", filter.id, exception)
            null
        }
    }

    private fun read(image: Image, width: Int, height: Int): FloatArray {
        val pixels = IntArray(width * height)
        val reader = checkNotNull(image.pixelReader) { "The picture cannot be read" }
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width)
        val values = FloatArray(pixels.size * 4)
        pixels.forEachIndexed { index, argb ->
            values[index * 4] = (argb ushr 16 and 0xFF) / 255f
            values[index * 4 + 1] = (argb ushr 8 and 0xFF) / 255f
            values[index * 4 + 2] = (argb and 0xFF) / 255f
            values[index * 4 + 3] = (argb ushr 24) / 255f
        }
        return values
    }

    private fun write(values: FloatArray, width: Int, height: Int): Image {
        fun channel(index: Int) = (values[index] * 255f).roundToInt().coerceIn(0, 255)

        val pixels = IntArray(width * height) {
            val offset = it * 4
            (channel(offset + 3) shl 24) or (channel(offset) shl 16) or (channel(offset + 1) shl 8) or
                channel(offset + 2)
        }
        return WritableImage(width, height).also {
            it.pixelWriter.setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width)
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(FilterRuntime::class.java)

        /** The runtime of the application; it looks for the GPU device once, when it is first used. */
        val shared: FilterRuntime by lazy { FilterRuntime(GpuFilterExecutor.create()) }
    }
}
