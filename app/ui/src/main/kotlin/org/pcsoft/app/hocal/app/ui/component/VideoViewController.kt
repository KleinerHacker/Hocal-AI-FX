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

import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.player.VideoFrameSink
import org.pcsoft.app.hocal.video.player.VideoPlayer
import org.pcsoft.app.hocal.video.player.VideoPlayerListener
import java.time.Duration

/** Opens and closes the player of a video view; at most one player is open at a time. */
internal class VideoViewController {

    private var player: VideoPlayer? = null

    /**
     * Closes the open player and opens one for [content], paused at [position].
     *
     * @param volume how loud the sound is, from `0.0` to `1.0`
     * @param sink takes the pictures
     * @param listener hears what the player does
     * @return the new player; `null` without a usable FFmpeg
     */
    fun open(
        content: ContentSource,
        volume: Double,
        position: Duration,
        sink: VideoFrameSink,
        listener: VideoPlayerListener,
    ): VideoPlayer? {
        close()
        val tools = ProjectManager.videoTools ?: return null
        val opened = tools.player(content, BOX, sink, listener)
        opened.volume = volume
        opened.open()
        // Queued until the video has been looked into.
        if (!position.isZero) opened.seek(position)
        player = opened
        return opened
    }

    /** Closes the open player, if there is one; no call of it follows when this returns. */
    fun close() {
        player?.close()
        player = null
    }

    private companion object {
        // The largest pictures: a square, so that it holds 1080p landscape as well as portrait.
        val BOX = VideoResolution(1920, 1920)
    }
}
