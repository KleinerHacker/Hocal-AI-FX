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

/** What a [VideoPlayer] is doing. */
enum class VideoPlayerState {
    /** The video is looked into; nothing can be shown yet. */
    OPENING,

    /** The video stands still at its position. */
    PAUSED,

    /** The video plays. */
    PLAYING,

    /** The video has been played to its end. */
    ENDED,

    /** The video cannot be played; the player does nothing any more. */
    FAILED,
}
