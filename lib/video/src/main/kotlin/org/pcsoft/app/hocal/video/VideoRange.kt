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
 * A part of a video, from [start] up to [end].
 *
 * @property start where the part begins, not negative
 * @property end where the part ends, behind [start]
 * @throws IllegalArgumentException if [start] is negative or [end] does not lie behind it
 */
data class VideoRange(val start: Duration, val end: Duration) {
    init {
        require(!start.isNegative) { "The start of a range must not be negative: $start" }
        require(end > start) { "The end of a range must lie behind its start: $start to $end" }
    }
}
