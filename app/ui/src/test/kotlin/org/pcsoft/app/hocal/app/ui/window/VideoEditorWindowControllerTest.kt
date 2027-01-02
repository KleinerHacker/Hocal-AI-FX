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

import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoTools
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Tests of [VideoEditorWindowController]: the content of the versions and the state of the window, without the window.
 * The project is the file `fixtures/images.hai` of the test resources; the content of a version needs no video here.
 */
@ExtendWith(ApplicationExtension::class)
class VideoEditorWindowControllerTest {

    @TempDir
    private lateinit var directory: Path

    private val controller = VideoEditorWindowController()
    private val failures = LinkedBlockingQueue<VideoEditFailure>()
    private var previous: VideoTools? = null

    /**
     * Loads the project file of the test resources through the project manager.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        previous = ProjectManager.videoTools
        val file = Files.createTempFile("hocal-video-editor", ".hai")
        VideoEditorWindowControllerTest::class.java.getResourceAsStream("/fixtures/images.hai")!!.use {
            Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
        }
        ProjectManagerSupport.load(file)
        Files.delete(file)
    }

    /** Restores the tools and leaves an empty project behind. */
    @AfterEach
    fun cleanUp() {
        awaitThumbnails()
        onFx {
            ProjectManager.reset()
            ProjectManager.videoTools = previous
        }
    }

    private fun trim(medium: ProjectMediaModel) = onFx {
        val range = VideoRange(Duration.ofMillis(500), Duration.ofMillis(1500))
        controller.trim(medium, range, "Trim") { failures.add(it) }
    }

    private fun picture(): ProjectMediaModel =
        onFx { ProjectManager.projectProperty.mediaModels.first { it.name == "Picture" } }

    /** Use case: a trim is computed in the background and becomes the next version of the medium. */
    @Test
    fun aTrimBecomesTheNextVersion() {
        val programs = VideoSupport.programs()
        onFx { ProjectManager.videoTools = VideoTools(programs) }
        val file = VideoSupport.video(programs, directory, "Clip.mp4", seconds = 2)
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(file))
        val medium = onFx { ProjectManager.projectProperty.mediaModels.first { it.name == "Clip" } }

        trim(medium)
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) {
            onFx { AsyncTasks.tasks.none { it.priority == TaskPriority.MEDIUM } }
        }

        assertTrue(failures.isEmpty()) { "${failures.peek()}" }
        val version = onFx { medium.historyModels.last() }
        assertEquals(2, onFx { medium.historyModels.size })
        assertEquals("Trim", onFx { version.name })
        assertEquals("mp4", onFx { version.extension })
        assertEquals(TrimEntryData(500, 1500), onFx { version.data })
        assertTrue(onFx { ProjectManager.contentSize(version) } > 0)
    }

    /** Use case: what cannot be cut is reported and counted as failed; nothing is stored. */
    @Test
    fun aFailedTrimIsReportedAndCounted() {
        val programs = VideoSupport.programs()
        onFx { ProjectManager.videoTools = VideoTools(programs) }
        val medium = picture()
        val versions = onFx { medium.historyModels.size }
        val failed = VideoEditorWindowController.failedEdits

        trim(medium)
        val failure = checkNotNull(failures.poll(30, TimeUnit.SECONDS)) { "The failure was not reported" }

        assertTrue(failure is VideoEditFailure.Failed)
        assertEquals(failed + 1, VideoEditorWindowController.failedEdits)
        assertEquals(versions, onFx { medium.historyModels.size })
    }

    /** Use case: without FFmpeg a trim is reported at once. */
    @Test
    fun withoutFfmpegATrimFails() {
        onFx { ProjectManager.videoTools = null }

        trim(picture())

        assertEquals(VideoEditFailure.Failed(""), failures.poll())
    }

    /** Use case: a medium with as many versions as allowed takes no further one; this is reported at once. */
    @Test
    fun aFullMediumTakesNoFurtherVersion() {
        val full = onFx {
            ProjectManager.videoTools = VideoTools(directory)
            val project = ProjectManager.projectProperty
            project.media = project.media + medium(700, "Full", *Array(1000) { "mp4" })
            project.mediaModels.first { it.name == "Full" }
        }

        trim(full)

        assertEquals(VideoEditFailure.Full, failures.poll())
    }

    /**
     * Use case: the window asks again for the same version, for instance after the medium was moved. It gets the same
     * content object, so the player is not restarted; another version gives another object.
     */
    @Test
    fun theSourceChangesWithTheVersionOnly() = onFx {
        val (first, second) = ProjectManager.projectProperty.mediaModels.map { it.historyModels.last() }

        val content = controller.source(first)

        assertSame(content, controller.source(first))
        val other = controller.source(second)
        assertNotSame(content, other)
        assertSame(other, controller.source(second))
    }

    /** Use case: the state of the window is written to the given file and read again. */
    @Test
    fun keepsTheStateInItsFile() {
        controller.useFiles(directory.resolve("status.yaml"))
        assertEquals(VideoEditorWindowStatus.DEFAULT, controller.loadStatus())

        controller.saveStatus(VideoEditorWindowStatus(volume = 0.5))

        assertEquals(0.5, controller.loadStatus().volume)
    }
}
