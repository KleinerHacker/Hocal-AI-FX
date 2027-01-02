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

import org.pcsoft.app.hocal.app.data.GeneralSettings
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.video.VideoTools
import java.awt.Color
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * The invented content the pictures show: images drawn here, a video made by FFmpeg, projects holding them and settings
 * that remember them. Without the environment variable `HOCAL_FFMPEG_DIRECTORY` there is no video.
 *
 * @param work the empty folder everything is written into
 */
internal class SampleData(work: Path) {
    /** The file the state of the main window is read from and written to. */
    val statusFile: Path = work.resolve("status.yaml")

    /** The file of the settings. */
    val settingsFile: Path = work.resolve("settings.yaml")

    /** The folder of the project templates of the user; it holds one template. */
    val templatesDirectory: Path = Files.createDirectories(work.resolve("templates"))

    private val projects: Path = Files.createDirectories(work.resolve("Projects"))
    private val images: Path = Files.createDirectories(work.resolve("import"))

    /**
     * Writes the sample files and leaves the project "holiday" with the imported media open in the [ProjectManager].
     *
     * @param fx the way to the FX thread
     */
    fun create(fx: Fx) {
        Files.writeString(
            templatesDirectory.resolve("short-film.yaml"),
            """
            name: Short film
            description: Storyboard, scenes and sound, from a file of your own.
            folders:
              - name: Storyboard
              - name: Scenes
              - name: Sound
            """.trimIndent(),
        )
        val programs = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }?.let { Path.of(it) }
        val files = PICTURES.map { (name, colors) -> picture(name, colors.first, colors.second) } +
            listOfNotNull(programs?.let(::video))

        fx.run {
            ProjectManager.videoTools = programs?.let(::VideoTools)
            ProjectManager.reset(
                listOf(
                    FolderStructure("Images", listOf(FolderStructure("Landscapes"), FolderStructure("Portraits"))),
                    FolderStructure("Videos"),
                ),
            )
            ProjectManager.import(ProjectManager.projectProperty.folderModels[0], files) { it.getOrThrow() }
        }
        fx.await("the import") { !ProjectManager.isBusy }
        fx.await("the thumbnails") { ProjectManager.entriesWithPendingThumbnail.isEmpty() }
        val imported = fx.run { ProjectManager.projectProperty.folderModels[0].mediaModels.size }
        check(imported == files.size) { "Only $imported of ${files.size} media were imported" }

        // The last project saved is the one that stays open.
        val saved = listOf(
            projects.resolve("Archive").resolve("city-trip.hai"),
            projects.resolve("Clients").resolve("product-shots.hai"),
            projects.resolve("holiday.hai"),
        )
        saved.forEach { file ->
            Files.createDirectories(file.parent)
            fx.run { ProjectManager.save(file) { it.getOrThrow() } }
            fx.await("saving $file") { !ProjectManager.isBusy }
            check(Files.exists(file)) { "$file was not saved" }
        }

        val recent = saved.reversed().map(Path::toString)
        SettingsStore(settingsFile).save(Settings(GeneralSettings(openRecent = recent, recentlySaved = recent)))
    }

    // A short video of a test picture, made by the FFmpeg of [programs].
    private fun video(programs: Path): Path {
        val file = images.resolve("$VIDEO_NAME.mp4")
        val command = listOf(
            programs.resolve("ffmpeg").toString(), "-v", "error", "-f", "lavfi", "-i", "testsrc=size=320x240:rate=25",
            "-t", "2", "-c:v", "mpeg4", file.toString(),
        )
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $file" }
        return file
    }

    private fun picture(name: String, top: Color, bottom: Color): Path {
        val image = BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            graphics.paint = GradientPaint(0f, 0f, top, 0f, 480f, bottom)
            graphics.fillRect(0, 0, 640, 480)
            graphics.color = Color(255, 255, 255, 200)
            graphics.fillOval(440, 70, 110, 110)
            graphics.color = Color(0, 0, 0, 90)
            graphics.fillPolygon(intArrayOf(0, 200, 400), intArrayOf(480, 220, 480), 3)
            graphics.fillPolygon(intArrayOf(220, 450, 640, 640), intArrayOf(480, 260, 420, 480), 4)
        } finally {
            graphics.dispose()
        }
        val file = images.resolve("$name.png")
        check(ImageIO.write(image, "png", file.toFile())) { "No writer for $file" }
        return file
    }

    companion object {
        /** The name of the medium of the sample video. */
        const val VIDEO_NAME = "Waterfall"

        private val PICTURES = listOf(
            "Mountain lake" to (Color(40, 90, 180) to Color(150, 210, 230)),
            "Sunset" to (Color(240, 120, 60) to Color(90, 30, 90)),
            "Forest" to (Color(120, 190, 130) to Color(20, 70, 40)),
            "Desert" to (Color(250, 210, 130) to Color(180, 90, 40)),
            "Night sky" to (Color(10, 15, 45) to Color(60, 70, 130)),
            "Harbour" to (Color(90, 170, 200) to Color(30, 60, 90)),
        )
    }
}
