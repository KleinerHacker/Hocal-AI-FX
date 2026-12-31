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
import java.time.Instant

/**
 * Tests of [ageBetween].
 */
class AgeTest {

    private val now = Instant.parse("2026-03-01T12:00:00Z")

    private fun after(passed: Duration): Age = ageBetween(now.minus(passed), now)

    /** Use case: less than a minute ago, or a time ahead of the clock, counts as just now. */
    @Test
    fun `less than a minute is now`() {
        assertEquals(Age(AgeUnit.NOW, 0), after(Duration.ZERO))
        assertEquals(Age(AgeUnit.NOW, 0), after(Duration.ofSeconds(59)))
        assertEquals(Age(AgeUnit.NOW, 0), after(Duration.ofHours(-2)))
    }

    /** Use case: an age is counted in whole units of the largest unit that fits, from its first instant on. */
    @Test
    fun `the largest unit that fits counts`() {
        assertEquals(Age(AgeUnit.MINUTES, 1), after(Duration.ofMinutes(1)))
        assertEquals(Age(AgeUnit.MINUTES, 59), after(Duration.ofMinutes(59)))
        assertEquals(Age(AgeUnit.HOURS, 1), after(Duration.ofMinutes(60)))
        assertEquals(Age(AgeUnit.HOURS, 23), after(Duration.ofHours(23)))
        assertEquals(Age(AgeUnit.DAYS, 1), after(Duration.ofHours(24)))
        assertEquals(Age(AgeUnit.DAYS, 6), after(Duration.ofDays(6)))
        assertEquals(Age(AgeUnit.WEEKS, 1), after(Duration.ofDays(7)))
        assertEquals(Age(AgeUnit.WEEKS, 4), after(Duration.ofDays(29)))
        assertEquals(Age(AgeUnit.MONTHS, 1), after(Duration.ofDays(30)))
        assertEquals(Age(AgeUnit.MONTHS, 12), after(Duration.ofDays(364)))
        assertEquals(Age(AgeUnit.YEARS, 1), after(Duration.ofDays(365)))
        assertEquals(Age(AgeUnit.YEARS, 3), after(Duration.ofDays(1100)))
    }
}
