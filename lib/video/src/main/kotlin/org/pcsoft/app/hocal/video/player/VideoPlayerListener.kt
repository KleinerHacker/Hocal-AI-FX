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

package org.pcsoft.app.hocal.video.player

import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import java.time.Duration

/**
 * Hears what a [VideoPlayer] does. Every call comes from the thread of the player, which waits until it returns; none
 * comes after [VideoPlayer.close] has returned.
 */
interface VideoPlayerListener {

    /**
     * The video has been looked into.
     *
     * @param duration how long it plays; `null` if the video does not tell
     * @param hasSound whether it has a sound track
     * @param frameRate the average number of pictures per second; `null` if the video does not tell
     */
    fun opened(duration: Duration?, hasSound: Boolean, frameRate: Double?)

    /**
     * The size of the video as it is shown, turned as the video says. Told once, with the first picture; the pictures
     * themselves may be smaller.
     */
    fun resolutionKnown(resolution: VideoResolution)

    /** The player does something else now. */
    fun stateChanged(state: VideoPlayerState)

    /** The video is at [position] now. */
    fun positionChanged(position: Duration)

    /** The video cannot be played, see [VideoPlayerState.FAILED]. */
    fun failed(failure: VideoToolException)
}
