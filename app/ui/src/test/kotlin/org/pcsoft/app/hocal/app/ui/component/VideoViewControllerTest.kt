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

package org.pcsoft.app.hocal.app.ui.component

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.VideoViewTestData.content
import org.pcsoft.app.hocal.app.ui.component.VideoViewTestData.nothingRuns
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import org.pcsoft.app.hocal.video.VideoTools
import org.pcsoft.app.hocal.video.player.VideoFrame
import org.pcsoft.app.hocal.video.player.VideoFrameSink
import org.pcsoft.app.hocal.video.player.VideoPlayerListener
import org.pcsoft.app.hocal.video.player.VideoPlayerState
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/** Developer test of the controller of the video view, with the real FFmpeg and without a window. */
@ExtendWith(ApplicationExtension::class)
class VideoViewControllerTest {

    @TempDir
    private lateinit var directory: Path

    private val controller = VideoViewController()
    private var previous: VideoTools? = null

    private val states = CopyOnWriteArrayList<VideoPlayerState>()
    private val positions = CopyOnWriteArrayList<Duration>()
    private val sink = VideoFrameSink(VideoFrame::release)
    private val listener = object : VideoPlayerListener {
        override fun opened(duration: Duration?, hasSound: Boolean, frameRate: Double?) = Unit

        override fun resolutionKnown(resolution: VideoResolution) = Unit

        override fun stateChanged(state: VideoPlayerState) {
            states.add(state)
        }

        override fun positionChanged(position: Duration) {
            positions.add(position)
        }

        override fun failed(failure: VideoToolException) = Unit
    }

    /** Remembers the tools of the application. */
    @BeforeEach
    fun remember() {
        previous = onFx { ProjectManager.videoTools }
    }

    /** Closes the player and restores the tools of the application. */
    @AfterEach
    fun restore() {
        controller.close()
        onFx { ProjectManager.videoTools = previous }
    }

    private fun await(condition: () -> Boolean) {
        WaitForAsyncUtils.waitFor(20, TimeUnit.SECONDS) { condition() }
    }

    private fun video() = VideoSupport.programs().let { programs ->
        onFx { ProjectManager.videoTools = VideoTools(programs) }
        content(VideoSupport.video(programs, directory, "clip.mp4"))
    }

    /** Use case: without a usable FFmpeg no player is opened. */
    @Test
    fun opensNothingWithoutTools() {
        onFx { ProjectManager.videoTools = null }

        assertNull(controller.open(content(directory), 1.0, Duration.ZERO, sink, listener))
    }

    /** Use case: a video is opened paused, and closing it releases thread and processes. */
    @Test
    fun opensAndCloses() {
        assertNotNull(controller.open(video(), 0.5, Duration.ZERO, sink, listener))
        await { VideoPlayerState.PAUSED in states }

        controller.close()

        await { nothingRuns() }
    }

    /** Use case: a video is opened at the position it was left at. */
    @Test
    fun opensAtThePosition() {
        controller.open(video(), 1.0, Duration.ofMillis(500), sink, listener)

        await { positions.isNotEmpty() && positions.last() == Duration.ofMillis(500) }
    }
}
