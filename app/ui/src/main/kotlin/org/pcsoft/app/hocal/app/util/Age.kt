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

import java.time.Duration
import java.time.Instant

/**
 * The unit an [Age] is counted in, from the smallest to the largest.
 *
 * A month counts 30 days and a year 365 days: an age is a rough statement, not a date calculation.
 *
 * @property length How long one of this unit is; [NOW] has no length.
 */
internal enum class AgeUnit(val length: Duration) {
    NOW(Duration.ZERO),
    MINUTES(Duration.ofMinutes(1)),
    HOURS(Duration.ofHours(1)),
    DAYS(Duration.ofDays(1)),
    WEEKS(Duration.ofDays(7)),
    MONTHS(Duration.ofDays(30)),
    YEARS(Duration.ofDays(365)),
}

/**
 * How long ago something happened, in the largest unit that fits at least once.
 *
 * @property unit The unit counted in.
 * @property count The whole number of units; 0 for [AgeUnit.NOW].
 */
internal data class Age(val unit: AgeUnit, val count: Long)

/**
 * The age at [now] of what happened at [then]. Less than a minute, also a [then] after [now] (a file written on a
 * machine whose clock runs ahead), is [AgeUnit.NOW].
 */
internal fun ageBetween(then: Instant, now: Instant): Age {
    val passed = Duration.between(then, now)
    val unit = AgeUnit.entries.lastOrNull { it != AgeUnit.NOW && passed >= it.length } ?: return Age(AgeUnit.NOW, 0)
    return Age(unit, passed.dividedBy(unit.length))
}
