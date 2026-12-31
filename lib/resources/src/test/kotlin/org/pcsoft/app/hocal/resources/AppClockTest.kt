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

package org.pcsoft.app.hocal.resources

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/**
 * Tests of [AppClock].
 */
class AppClockTest {

    private val previousClock = AppClock.clock

    @AfterEach
    fun restoreClock() {
        AppClock.clock = previousClock
    }

    /**
     * Use case: as long as nobody replaces it, the application takes its time from the UTC system clock.
     */
    @Test
    fun `the UTC system clock is the default`() {
        assertEquals(Clock.systemUTC(), AppClock.clock)
    }

    /**
     * Use case: with a fixed clock, the current time is that one instant.
     */
    @Test
    fun `the current time comes from the clock`() {
        val instant = Instant.parse("2026-01-01T10:00:00Z")
        AppClock.clock = Clock.fixed(instant, ZoneOffset.UTC)

        assertEquals(instant, AppClock.now())
    }
}
