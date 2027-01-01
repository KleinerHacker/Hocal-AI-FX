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
import java.nio.ByteBuffer
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean

/**
 * One picture of a video. Its buffer is lent: the player has only a few of them and writes into one again as soon as it
 * has been given back with [release].
 *
 * @property pixels the picture, direct, [size] width times height times four bytes in the order blue, green, red, alpha
 * @property size the size of the picture
 * @property position where in the video the picture stands
 */
class VideoFrame internal constructor(
    val pixels: ByteBuffer,
    val size: VideoResolution,
    val position: Duration,
    private val giveBack: (ByteBuffer) -> Unit,
) {
    private val released = AtomicBoolean()

    /** Gives the buffer back; [pixels] must not be used any more. A second call does nothing. */
    fun release() {
        if (released.compareAndSet(false, true)) giveBack(pixels)
    }
}
