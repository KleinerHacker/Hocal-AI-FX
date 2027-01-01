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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import org.pcsoft.app.hocal.model.project.history.FilterSettings
import org.pcsoft.app.hocal.model.project.history.GrayscaleFilterSettings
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

        assertArrayEquals(case.run(CpuFilterExecutor()), case.run(gpu!!), 0.0001f, case.toString())
    }

    /**
     * Use case: a new filter with settings cannot be forgotten here: each of them is compared with values other than
     * its defaults as well, because only then the settings reach the kernel in more than one way.
     */
    @Test
    fun everyFilterWithSettingsIsComparedWithOtherValues() {
        val compared = otherValues().map { it.filterId }.toSet()
        val withSettings = ImageFilter.standard().filterNot { it.defaultSettings.hasNoValues() }.map { it.id }

        assertEquals(emptyList<String>(), withSettings.filterNot { it in compared })
    }

    /** A filter and the settings it is compared with. */
    class Case internal constructor(
        internal val filterId: String,
        private val name: String,
        private val computation: (FilterExecutor) -> FloatArray,
    ) {
        internal fun run(executor: FilterExecutor): FloatArray = computation(executor)

        override fun toString(): String = name
    }

    companion object {
        private val executor by lazy { GpuFilterExecutor.create() }

        private fun <S : FilterSettings> case(filter: ImageFilter<S>, settings: S = filter.defaultSettings): Case =
            Case(filter.id, "${filter.id} $settings") { it.run(filter, testPixels(17, 11), 17, 11, settings) }

        @JvmStatic
        fun filters(): List<Case> = ImageFilter.standard().map { case(it) } + otherValues()

        private fun otherValues(): List<Case> = listOf(
            case(BlackWhiteFilter, BlackWhiteFilterSettings(0.2, true, "#FFCC00", "#102030")),
            case(GrayscaleFilter, GrayscaleFilterSettings(0.9, 0.3, 0.1)),
            case(GrayscaleFilter, GrayscaleFilterSettings(0.0, 0.0, 0.0)),
        )
    }
}
