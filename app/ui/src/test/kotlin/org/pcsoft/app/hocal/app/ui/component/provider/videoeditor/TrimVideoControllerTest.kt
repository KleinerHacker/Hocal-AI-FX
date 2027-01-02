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

package org.pcsoft.app.hocal.app.ui.component.provider.videoeditor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.VideoViewTestData.content
import org.pcsoft.app.hocal.async.AsyncScheduler
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoTools
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Tests of [TrimVideoController] with the real FFmpeg. */
class TrimVideoControllerTest {

    @TempDir
    lateinit var directory: Path

    /** Use case: the edit keeps the times of the range and cuts the video while its content is read. */
    @Test
    fun keepsTheRangeOfTheVideo() {
        val programs = VideoSupport.programs()
        val source = content(VideoSupport.video(programs, directory, "clip.mp4", seconds = 2))
        val range = VideoRange(Duration.ofMillis(500), Duration.ofMillis(1500))
        val request = TrimVideoController(VideoTools(programs)).request(range, "Trim")
        var outcome: Result<VideoEdit>? = null
        val done = CountDownLatch(1)

        AsyncScheduler { it() }.submit(
            asyncTask(request.kind, TaskPriority.MEDIUM) { request.asyncApply(this, source) }.asyncDone {
                outcome = it
                done.countDown()
            },
        )

        assertTrue(done.await(30, TimeUnit.SECONDS))
        val edit = checkNotNull(outcome).getOrThrow()
        assertEquals(TaskKinds.TRIM, request.kind)
        assertEquals("Trim", edit.name)
        assertEquals(TrimEntryData(500, 1500), edit.data)
        assertEquals("mp4", edit.extension)
        val written = ByteArrayOutputStream()
        edit.write { it.transferTo(written) }
        assertTrue(written.size() > 0)
    }
}
