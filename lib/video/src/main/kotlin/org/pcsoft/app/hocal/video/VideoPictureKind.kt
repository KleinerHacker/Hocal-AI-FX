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

package org.pcsoft.app.hocal.video

/** What kind of picture a file holds. */
enum class VideoPictureKind {
    /** A moving picture: the file is a video. */
    MOVING,

    /** One single picture. */
    STILL,

    /** Only the cover picture of a sound file. */
    COVER,

    /** No picture FFmpeg knows the size of, sound only for instance. */
    NONE,
}
