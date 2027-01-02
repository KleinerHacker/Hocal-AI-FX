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
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.async.AsyncScheduler
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.video.ContentSource
import java.nio.channels.SeekableByteChannel
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Tests of the request for a changed video. */
class VideoEditRequestTest {

    private class Content(override val size: Long) : ContentSource {
        override fun open(): SeekableByteChannel = error("Nothing is read")
    }

    /**
     * Use case: the computation runs in a task, gets the content of the video, cuts its work into steps and gives the
     * edit with the new content.
     */
    @Test
    fun computesTheEditInATask() {
        val source = Content(3)
        val request = VideoEditRequest("sample", "Sample") { input ->
            val sections = (1..input.size.toInt()).map { section -> asyncStep { section } }
            VideoEdit("Sample ${sections.sum()}", OriginalEntryData, "mp4") { consume ->
                consume(ByteArray(2).inputStream())
            }
        }
        var outcome: Result<VideoEdit>? = null
        val done = CountDownLatch(1)

        AsyncScheduler { it() }.submit(
            asyncTask(request.kind, TaskPriority.MEDIUM) { request.asyncApply(this, source) }.asyncDone {
                outcome = it
                done.countDown()
            },
        )

        assertEquals(true, done.await(30, TimeUnit.SECONDS))
        val edit = checkNotNull(outcome).getOrThrow()
        assertEquals("Sample 6", edit.name)
        assertSame(OriginalEntryData, edit.data)
        assertEquals("mp4", edit.extension)
        var read = 0
        edit.write { read = it.readAllBytes().size }
        assertEquals(2, read)
    }
}
