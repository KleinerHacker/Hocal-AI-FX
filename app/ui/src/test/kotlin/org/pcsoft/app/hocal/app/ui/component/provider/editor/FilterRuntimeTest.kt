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

import javafx.scene.image.WritableImage
import javafx.scene.paint.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.gpu.GpuException
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.FilterSettings
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.testfx.framework.junit5.ApplicationExtension

@ExtendWith(ApplicationExtension::class)
class FilterRuntimeTest {
    private val picture = WritableImage(4, 3).also {
        for (x in 0 until 4) for (y in 0 until 3) it.pixelWriter.setArgb(x, y, 0xFF102030.toInt() + x + y * 16)
    }

    private fun argb(edit: ImageEdit) = edit.image.pixelReader.getArgb(0, 0)

    /** A device that answers with what [result] makes of the input. */
    private class FakeDevice(private val result: (FloatArray) -> FloatArray) : FilterExecutor {
        override fun <S : FilterSettings> run(
            filter: ImageFilter<S>,
            input: FloatArray,
            width: Int,
            height: Int,
            settings: S,
        ): FloatArray = result(input)
    }

    /**
     * Use case: without an OpenCL device the filter runs on the processor and the runtime says so.
     */
    @Test
    fun withoutDeviceTheProcessorRunsTheFilter() {
        val runtime = FilterRuntime(null)

        val edit = runtime.request(NegativeFilter, "Negative").compute(picture)

        assertFalse(runtime.gpuAvailable)
        assertEquals(0xFFEFDFCF.toInt(), argb(edit))
        assertEquals(4 to 3, edit.image.width.toInt() to edit.image.height.toInt())
        // The given picture stays as it is.
        assertEquals(0xFF102030.toInt(), picture.pixelReader.getArgb(0, 0))
    }

    /**
     * Use case: a device has precedence over the processor.
     */
    @Test
    fun deviceHasPrecedence() {
        val runtime = FilterRuntime(FakeDevice { FloatArray(it.size) { 1f } })

        val edit = runtime.request(NegativeFilter, "Negative").compute(picture)

        assertTrue(runtime.gpuAvailable)
        assertEquals(Color.WHITE, edit.image.pixelReader.getColor(0, 0))
    }

    /**
     * Use case: if the device fails, the filter still runs, on the processor.
     */
    @Test
    fun failingDeviceFallsBackToTheProcessor() {
        val runtime = FilterRuntime(FakeDevice { throw GpuException("Out of device memory") })

        val edit = runtime.request(NegativeFilter, "Negative").compute(picture)

        assertEquals(0xFFEFDFCF.toInt(), argb(edit))
    }

    /**
     * Use case: applying reports the new picture with its name and the data of the history entry, which holds the
     * settings the filter was applied with.
     */
    @Test
    fun applyingReportsNameAndEntryData() {
        val settings = BlackWhiteFilterSettings(threshold = 0.25)

        val edit = FilterRuntime(null).request(BlackWhiteFilter, "Black and White", settings).compute(picture)

        assertEquals("Black and White", edit.name)
        assertEquals(FilterEntryData(settings), edit.data)
        assertTrue(edit.content.isNotEmpty())
    }

    /**
     * Use case: without settings of its own a request takes the default settings of the filter.
     */
    @Test
    fun requestWithoutSettingsTakesTheDefaults() {
        val edit = FilterRuntime(null).request(NegativeFilter, "Negative").compute(picture)

        assertEquals(FilterEntryData(NegativeFilterSettings), edit.data)
    }

    /**
     * Use case: a preview is computed on the processor, also with a device, and leaves the given picture as it is.
     */
    @Test
    fun previewRunsOnTheProcessor() {
        val runtime = FilterRuntime(FakeDevice { throw AssertionError("The device is not used") })

        val preview = runtime.preview(NegativeFilter, picture, NegativeFilterSettings)

        assertEquals(0xFFEFDFCF.toInt(), preview.pixelReader.getArgb(0, 0))
        assertEquals(0xFF102030.toInt(), picture.pixelReader.getArgb(0, 0))
    }

    /**
     * Use case: applying the negative twice to a picture gives the original again.
     */
    @Test
    fun applyingTwiceGivesTheOriginalPicture() {
        val runtime = FilterRuntime(null)

        val once = runtime.request(NegativeFilter, "Negative").compute(picture).image
        val twice = runtime.request(NegativeFilter, "Negative").compute(once).image

        for (x in 0 until 4) for (y in 0 until 3) {
            assertEquals(picture.pixelReader.getArgb(x, y), twice.pixelReader.getArgb(x, y), "Pixel $x/$y")
        }
    }
}
