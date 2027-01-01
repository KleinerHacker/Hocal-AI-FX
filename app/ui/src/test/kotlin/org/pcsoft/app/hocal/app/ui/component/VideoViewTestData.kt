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

import org.pcsoft.app.hocal.video.ContentSource
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path

/** What the tests of the video view share. */
internal object VideoViewTestData {

    /** The content of the video in [file]. */
    fun content(file: Path): ContentSource = object : ContentSource {
        override val size: Long = Files.size(file)

        override fun open(): SeekableByteChannel = Files.newByteChannel(file)
    }

    /** Whether no player thread and no process of FFmpeg is left. */
    fun nothingRuns(): Boolean =
        Thread.getAllStackTraces().keys.none { it.name == "hocal-video-player" && it.isAlive } &&
            ProcessHandle.current().descendants().noneMatch { process ->
                process.isAlive && process.info().command().map { "ffmpeg" in it || "ffprobe" in it }.orElse(false)
            }
}
