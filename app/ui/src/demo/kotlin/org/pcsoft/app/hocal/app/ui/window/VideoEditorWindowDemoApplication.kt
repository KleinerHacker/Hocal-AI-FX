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

import javafx.application.Application
import javafx.application.Platform
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.startup.ExternalToolsState
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.startup.step.PrepareExternalToolsStep
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.video.VideoTools
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * Demo of the [VideoEditorWindow]: it opens the real window for a generated video of a few seconds with a sine sound,
 * imported into the sample project of [DemoProject]. It needs the FFmpeg the application itself would use; it never
 * downloads one.
 */
class VideoEditorWindowDemoApplication : Application() {
    /** Shows the video window once the sample video is imported; the primary stage stays unused. */
    override fun start(stage: Stage) {
        val context = StartupContext()
        PrepareExternalToolsStep(download = false).run(context)
        val programs = context.get<ExternalToolsState>().videoPrograms
        if (programs == null) {
            println(
                "The demo needs FFmpeg, and there is none in the installation directory (build/installation). " +
                    "Start the application once with :app:hocal-ui:run, which downloads it.",
            )
            Platform.exit()
            return
        }

        val project = DemoProject()
        AppSettings.load(project.settingsFile)
        val video = video(programs)
        project.open {
            ProjectManager.videoTools = VideoTools(programs)
            ProjectManager.import(ProjectManager.projectProperty, listOf(video)) { imported ->
                imported.getOrThrow()
                val window = VideoEditorWindow(project.statusFile)
                window.media = ProjectManager.projectProperty.mediaModels.first { it.name == VIDEO_NAME }
                window.show()
            }
        }
    }

    // A test picture with a sine sound, made by the FFmpeg of [programs].
    private fun video(programs: Path): Path {
        val file = Files.createTempDirectory("hocal-demo-video").resolve("$VIDEO_NAME.mp4")
        val command = listOf(
            programs.resolve("ffmpeg").toString(), "-v", "error",
            "-f", "lavfi", "-i", "testsrc=size=640x360:rate=25",
            "-f", "lavfi", "-i", "sine=frequency=440",
            "-t", "8", "-c:v", "mpeg4", "-c:a", "aac", file.toString(),
        )
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $file" }
        return file
    }

    private companion object {
        const val VIDEO_NAME = "Sample clip"
    }
}
