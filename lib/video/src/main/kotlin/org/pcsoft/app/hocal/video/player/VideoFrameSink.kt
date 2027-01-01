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

/** Takes the pictures a [VideoPlayer] shows. */
fun interface VideoFrameSink {

    /**
     * [frame] is to be shown now. The call comes from the thread of the player and must return at once; whoever takes
     * the frame gives it back with [VideoFrame.release] when it is not needed any more. A sink holds at most
     * [VideoPlayer.HELD_FRAMES] frames at a time, otherwise the player cannot go on.
     */
    fun show(frame: VideoFrame)
}
