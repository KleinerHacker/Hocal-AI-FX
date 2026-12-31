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

import java.time.Clock
import java.time.Instant

/**
 * The one place the application reads the current time from, so that tests can fix it without a clock being
 * passed through the code.
 */
object AppClock {

    /**
     * Clock every reading of the current time is taken from, by default the UTC system clock.
     *
     * The setter exists for tests, demos and the screenshot tour only: they set a fixed or shifted clock and restore
     * the previous one afterwards. Production code never writes this property.
     */
    @Volatile
    var clock: Clock = Clock.systemUTC()

    /** The current point in time according to [clock]. */
    fun now(): Instant = Instant.now(clock)
}
