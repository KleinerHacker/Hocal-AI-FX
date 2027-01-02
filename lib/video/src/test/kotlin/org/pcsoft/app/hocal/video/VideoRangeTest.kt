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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Duration

/** Tests of [VideoRange]. */
class VideoRangeTest {

    /** Use case: a range keeps its start and its end. */
    @Test
    fun `keeps start and end`() {
        val range = VideoRange(Duration.ZERO, Duration.ofSeconds(2))

        assertEquals(Duration.ZERO, range.start)
        assertEquals(Duration.ofSeconds(2), range.end)
    }

    /** Use case: a range before the video, an empty one and a backwards one are refused. */
    @Test
    fun `refuses a range that holds nothing`() {
        val second = Duration.ofSeconds(1)

        assertThrows(IllegalArgumentException::class.java) { VideoRange(second.negated(), second) }
        assertThrows(IllegalArgumentException::class.java) { VideoRange(second, second) }
        assertThrows(IllegalArgumentException::class.java) { VideoRange(second, Duration.ZERO) }
    }
}
