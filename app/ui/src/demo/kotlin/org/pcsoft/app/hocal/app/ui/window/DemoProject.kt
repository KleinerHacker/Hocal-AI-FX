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

package org.pcsoft.app.hocal.app.ui.window

import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import java.awt.Color
import java.awt.GradientPaint
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

/**
 * The sample project of the demos: drawn pictures, imported through the [ProjectManager] like those of a user. All files
 * lie in a new temporary folder, so a demo never touches the files of the user.
 */
internal class DemoProject {
    private val folder: Path = Files.createTempDirectory("hocal-demo")

    /** The file the state of the windows is read from and written to. */
    val statusFile: Path = folder.resolve("status.yaml")

    /** The file of the settings. */
    val settingsFile: Path = folder.resolve("settings.yaml")

    /** The folder of the project templates of the user. */
    val templatesDirectory: Path = folder.resolve("templates")

    /** The folder of the files that are dragged or copied out of the main window. */
    val dragDirectory: Path = Files.createDirectories(folder.resolve("drag"))

    /**
     * Opens the project "demo" with empty folders and the pictures in its root, and calls [onOpened] once it is saved,
     * so it starts without unsaved changes. Has to be called on the FX thread, as [onOpened] is.
     */
    fun open(onOpened: () -> Unit) {
        ProjectManager.reset(listOf(FolderStructure("Images"), FolderStructure("Videos")))
        ProjectManager.import(ProjectManager.projectProperty, PICTURES.map(::draw)) { imported ->
            imported.getOrThrow()
            ProjectManager.save(folder.resolve("demo.hai")) { saved ->
                saved.getOrThrow()
                onOpened()
            }
        }
    }

    private fun draw(picture: Picture): Path {
        val image = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply {
            paint = GradientPaint(0f, 0f, picture.top, 0f, HEIGHT.toFloat(), picture.bottom)
            fillRect(0, 0, WIDTH, HEIGHT)
            color = Color.YELLOW
            fillOval(260, 160, 120, 120)
            dispose()
        }
        val file = folder.resolve("${picture.name}.png")
        check(ImageIO.write(image, "png", file.toFile())) { "No writer for $file" }
        return file
    }

    private class Picture(val name: String, val top: Color, val bottom: Color)

    private companion object {
        const val WIDTH = 640
        const val HEIGHT = 480

        val PICTURES = listOf(
            Picture("Sunset", Color.ORANGE, Color.BLUE),
            Picture("Forest", Color(120, 190, 130), Color(20, 70, 40)),
            Picture("Night sky", Color(10, 15, 45), Color(60, 70, 130)),
        )
    }
}
