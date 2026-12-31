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
import org.pcsoft.app.hocal.async.AsyncScope
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.gpu.GpuException
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.FilterSettings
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
     * Asks for [filter] to be applied with [settings].
     *
     * @param name The name of the history entry, in the language of the user interface.
     * @param settings The settings of the filter; being immutable, a later change of the controls does not reach the
     * request.
     * @return The request, which computes the new picture together with its history data in steps; the picture it is
     * given stays as it is.
     */
    fun <S : FilterSettings> request(
        filter: ImageFilter<S>,
        name: String,
        settings: S = filter.defaultSettings,
    ): ImageEditRequest {
        return ImageEditRequest(TaskKinds.FILTER, name) { image ->
            val width = image.width.toInt()
            val height = image.height.toInt()
            val source = asyncStep { read(image, width, height) }
            val target = asyncStep { runOnDevice(filter, source, width, height, settings) }
                ?: asyncComputeOnProcessor(filter, source, width, height, settings)
            asyncStep {
                ImageEdit(name, FilterEntryData(settings), write(target, width, height))
            }
        }
    }

    /**
     * The picture [filter] makes of [image], computed at once on the processor. It is meant for the small picture of a
     * preview: it changes nothing and creates no history entry. Both versions of a filter give the same result, so the
     * preview shows what [request] does on the whole picture.
     */
    fun <S : FilterSettings> preview(filter: ImageFilter<S>, image: Image, settings: S): Image {
        val width = image.width.toInt()
        val height = image.height.toInt()
        val target = cpu.run(filter, read(image, width, height), width, height, settings)
        return write(target, width, height)
    }

    // Only without a result of the device; in parts, so that other work gets its turn in between.
    private fun <S : FilterSettings> AsyncScope.asyncComputeOnProcessor(
        filter: ImageFilter<S>,
        source: FloatArray,
        width: Int,
        height: Int,
        settings: S,
    ): FloatArray {
        val target = FloatArray(source.size)
        asyncForEach(cpu.parts(height)) { rows -> cpu.compute(filter, source, target, width, height, rows, settings) }
        return target
    }

    // The result of the device, or null if the processor has to compute it.
    private fun <S : FilterSettings> runOnDevice(
        filter: ImageFilter<S>,
        input: FloatArray,
        width: Int,
        height: Int,
        settings: S,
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
