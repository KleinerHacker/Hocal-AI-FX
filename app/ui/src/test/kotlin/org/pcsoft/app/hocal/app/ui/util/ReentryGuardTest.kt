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

package org.pcsoft.app.hocal.app.ui.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Tests of [ReentryGuard]: an open guard lets work through, an active one holds it back, and the guard opens again
 * after every guarded section.
 */
class ReentryGuardTest {

    private val guard = ReentryGuard()

    /**
     * Use case: a new guard is open, so the listener runs its work and learns that it did.
     */
    @Test
    fun openGuardRunsTheAction() {
        var ran = false

        val result = guard.tryRun { ran = true }

        assertTrue(result)
        assertTrue(ran)
        assertFalse(guard.isActive)
    }

    /**
     * Use case: a listener fires while the guarded code runs, which is the echo of that very code; the listener
     * does nothing and learns that it was skipped.
     */
    @Test
    fun activeGuardSkipsTheAction() {
        var ran = false
        var result = true

        guard.runGuarded {
            assertTrue(guard.isActive)
            result = guard.tryRun { ran = true }
        }

        assertFalse(result)
        assertFalse(ran)
    }

    /**
     * Use case: the guarded section hands its result back to the caller.
     */
    @Test
    fun guardedSectionReturnsItsResult() {
        assertEquals("done", guard.runGuarded { "done" })
    }

    /**
     * Use case: after a guarded section ended, the next change of the user passes the guard again.
     */
    @Test
    fun guardOpensAgainAfterTheSection() {
        guard.runGuarded { }

        assertFalse(guard.isActive)
        assertTrue(guard.tryRun { })
    }

    /**
     * Use case: the guarded code fails; the guard must not stay closed, or every later change of the user would be
     * lost.
     */
    @Test
    fun guardOpensAgainAfterAnException() {
        assertThrows(IllegalStateException::class.java) {
            guard.runGuarded { throw IllegalStateException("failed") }
        }

        assertFalse(guard.isActive)
        assertTrue(guard.tryRun { })
    }

    /**
     * Use case: a guarded section starts another one; the guard stays closed until the outer section ended, not
     * only until the inner one did.
     */
    @Test
    fun nestedSectionsKeepTheGuardActiveUntilTheOutermostEnds() {
        var afterInner = false

        guard.runGuarded {
            guard.runGuarded { }
            afterInner = guard.isActive
        }

        assertTrue(afterInner)
        assertFalse(guard.isActive)
    }
}
