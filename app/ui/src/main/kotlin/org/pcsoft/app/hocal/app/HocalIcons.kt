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

package org.pcsoft.app.hocal.app

import javafx.scene.image.Image

/**
 * The central access to all icons of the application.
 *
 * The icons are PNG files `<name>@<size>.png` stored flat in the resource directory `icons`. The file name is built
 * here and nowhere else, so every consumer goes through this object.
 */
object HocalIcons {

    private const val DIRECTORY = "/icons/"

    /** Name of the application icon. */
    private const val APP = "app"

    /** The edge lengths of the application icon that exist as a file. */
    val appSizes: List<Int> = listOf(16, 24, 32, 48, 64, 128, 256)

    /**
     * Loads the icon [name] in the given [size].
     *
     * @param name the name of the icon, without size and extension
     * @param size the edge length in pixels of the file to load
     * @return the image, loaded at its own size
     * @throws IllegalArgumentException if no such icon exists
     */
    fun image(name: String, size: Int): Image {
        val stream = HocalIcons::class.java.getResourceAsStream(fileName(name, size))
            ?: throw IllegalArgumentException("Icon '$name' does not exist in size $size")
        return stream.use { Image(it) }
    }

    /**
     * Loads the application icon in every size, so the window system can choose the one it needs.
     *
     * @return one image per entry of [appSizes]
     */
    fun application(): List<Image> = appSizes.map { image(APP, it) }

    private fun fileName(name: String, size: Int): String = "$DIRECTORY$name@$size.png"
}
