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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.history.FilterSettings
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.roundToInt

/** Test of the example pictures of the filters in the documentation. */
class FilterExamplesTest {
    // The tests run in the directory of the module.
    private val docs = Path.of("..", "..", "docs", "docs")
    private val pictures = docs.resolve("assets").resolve("images").resolve("filters")

    /**
     * Use case: every registered filter is shown in the documentation with a picture of what it does to the sample
     * picture with its default settings. After a change of a filter the pictures are made again with the Gradle task
     * `filterExamples`.
     */
    @Test
    fun everyFilterHasAnUpToDateExample() {
        val original = read("original.png")
        val page = Files.readString(docs.resolve("filters.md"))

        ImageFilter.standard().forEach { filter ->
            val name = "${filter.id}.png"
            assertTrue("assets/images/filters/$name" in page, "filters.md does not show $name")
            val input = FloatArray(original.size * 4) {
                val argb = original[it / 4]
                val shift = if (it % 4 == 3) 24 else 16 - it % 4 * 8
                (argb ushr shift and 0xFF) / 255f
            }
            val output = FloatArray(input.size)
            applyDefaults(filter, input, output)
            val expected = IntArray(original.size) { pixel ->
                fun channel(index: Int) = (output[pixel * 4 + index] * 255f).roundToInt().coerceIn(0, 255)
                (channel(3) shl 24) or (channel(0) shl 16) or (channel(1) shl 8) or channel(2)
            }
            assertArrayEquals(expected, read(name), "$name is out of date, run the task filterExamples")
        }
    }

    private fun <S : FilterSettings> applyDefaults(filter: ImageFilter<S>, input: FloatArray, output: FloatArray) =
        filter.cpuKernel(input, output, WIDTH, HEIGHT, 0 until HEIGHT, filter.defaultSettings)

    private fun read(name: String): IntArray {
        val image: BufferedImage = ImageIO.read(pictures.resolve(name).toFile())
        return image.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH)
    }

    private companion object {
        const val WIDTH = 480
        const val HEIGHT = 320
    }
}
