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

package org.pcsoft.app.hocal.app.screenshots

import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.model.project.history.FilterSettings
import java.awt.image.BufferedImage
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.math.roundToInt

/**
 * Makes the example pictures of the image filters for the documentation, see the Gradle task `filterExamples`: every
 * registered filter is applied with its default settings to `original.png` and written as `<id>.png` beside it.
 *
 * It computes with the processor version of the filters and needs no screen.
 *
 * @param args the folder that holds `original.png` and gets the examples
 */
fun main(args: Array<String>) {
    require(args.size == 1) { "Expected the folder of the example pictures" }
    val folder = Path.of(args[0])
    val original = checkNotNull(ImageIO.read(folder.resolve("original.png").toFile())) { "No original.png in $folder" }
    ImageFilter.standard().forEach { filter ->
        val file = folder.resolve("${filter.id}.png").toFile()
        check(ImageIO.write(filtered(original, filter), "png", file)) { "No writer for $file" }
        println("Example $file")
    }
}

private fun <S : FilterSettings> filtered(image: BufferedImage, filter: ImageFilter<S>): BufferedImage {
    val width = image.width
    val height = image.height
    val pixels = image.getRGB(0, 0, width, height, null, 0, width)
    val input = FloatArray(pixels.size * 4)
    pixels.forEachIndexed { index, argb ->
        input[index * 4] = (argb ushr 16 and 0xFF) / 255f
        input[index * 4 + 1] = (argb ushr 8 and 0xFF) / 255f
        input[index * 4 + 2] = (argb and 0xFF) / 255f
        input[index * 4 + 3] = (argb ushr 24) / 255f
    }
    val output = FloatArray(input.size)
    filter.cpuKernel(input, output, width, height, 0 until height, filter.defaultSettings)
    fun channel(index: Int) = (output[index] * 255f).roundToInt().coerceIn(0, 255)
    val result = IntArray(pixels.size) {
        val offset = it * 4
        (channel(offset + 3) shl 24) or (channel(offset) shl 16) or (channel(offset + 1) shl 8) or channel(offset + 2)
    }
    return BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also {
        it.setRGB(0, 0, width, height, result, 0, width)
    }
}
