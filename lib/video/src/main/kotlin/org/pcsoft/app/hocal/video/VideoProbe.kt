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

import java.time.Duration

/**
 * What FFmpeg finds in a file.
 *
 * @property pictureKind what kind of picture the file holds
 * @property resolution the size of that picture; `null` without a picture
 * @property duration how long the file plays; `null` if the file does not tell
 * @property frameRate the average number of pictures per second; `null` if the file does not tell
 * @property hasSound whether the file has a sound track
 */
data class VideoProbe(
    val pictureKind: VideoPictureKind,
    val resolution: VideoResolution?,
    val duration: Duration?,
    val frameRate: Double?,
    val hasSound: Boolean,
)
