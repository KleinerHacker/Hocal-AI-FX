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

package org.pcsoft.app.hocal.app.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration

/** Tests of [toPlayingTime]. */
class PlayingTimeTest {

    /** Use case: a short video counts minutes and seconds, without parts of a second. */
    @Test
    fun `minutes and seconds`() {
        assertEquals("0:00", Duration.ZERO.toPlayingTime())
        assertEquals("0:05", Duration.ofMillis(5999).toPlayingTime())
        assertEquals("1:05", Duration.ofSeconds(65).toPlayingTime())
        assertEquals("59:59", Duration.ofSeconds(3599).toPlayingTime())
    }

    /** Use case: a video of an hour or more names its hours. */
    @Test
    fun hours() {
        assertEquals("1:00:00", Duration.ofHours(1).toPlayingTime())
        assertEquals("2:03:04", Duration.ofSeconds(7384).toPlayingTime())
    }

    /** Use case: a time before the start counts as the start. */
    @Test
    fun `negative time`() {
        assertEquals("0:00", Duration.ofSeconds(-3).toPlayingTime())
    }
}
