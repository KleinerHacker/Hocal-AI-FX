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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.testfx.framework.junit5.ApplicationExtension

@ExtendWith(ApplicationExtension::class)
class GpuFilterExecutorTest {
    /**
     * Use case: the kernel of every registered filter with its default settings, and of filters with settings of their
     * own, gives the same picture as its processor version. Without an OpenCL platform there is nothing to compare;
     * where one is installed for the test, as in the pipeline, the variable `HOCAL_OPENCL_REQUIRED` turns that into a
     * failure.
     */
    @ParameterizedTest
    @MethodSource("filters")
    fun kernelAndProcessorGiveTheSameResult(case: Case) {
        val gpu = executor
        if (System.getenv("HOCAL_OPENCL_REQUIRED") != null) assertNotNull(gpu, "OpenCL is installed, but not found")
        assumeTrue(gpu != null, "No OpenCL platform")
        val input = testPixels(17, 11)

        val expected = CpuFilterExecutor().run(case.filter, input, 17, 11, case.settings)
        val actual = gpu!!.run(case.filter, input, 17, 11, case.settings)

        assertArrayEquals(expected, actual, 0.0001f, case.filter.id)
    }

    /** A filter and the settings it is compared with. */
    class Case(val filter: ImageFilter, val settings: Map<String, String> = emptyMap()) {
        override fun toString(): String = "${filter.id} $settings"
    }

    companion object {
        private val executor by lazy { GpuFilterExecutor.create() }

        @JvmStatic
        fun filters(): List<Case> = ImageFilter.standard().map { Case(it) } + listOf(
            Case(ShiftFilter(), mapOf("amount" to "0.5")),
            Case(
                BlackWhiteFilter,
                mapOf("threshold" to "0.20", "inverted" to "true", "light" to "#FFCC00", "dark" to "#102030"),
            ),
        )
    }
}
