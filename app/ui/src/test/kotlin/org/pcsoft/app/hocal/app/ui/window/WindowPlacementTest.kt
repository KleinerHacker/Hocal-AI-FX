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

package org.pcsoft.app.hocal.app.ui.window

import javafx.geometry.Rectangle2D
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Tests of [WindowPlacement] with two sample screens side by side.
 */
class WindowPlacementTest {

    private val left = Rectangle2D(0.0, 0.0, 1920.0, 1040.0)
    private val right = Rectangle2D(1920.0, 0.0, 1280.0, 1000.0)
    private val screens = listOf(left, right)

    /** A window well inside a screen can be reached. */
    @Test
    fun positionInsideAScreenIsReachable() {
        assertTrue(WindowPlacement.isReachable(100.0, 100.0, 1280.0, screens))
    }

    /** A window on the second screen can be reached as long as that screen exists. */
    @Test
    fun positionOnTheSecondScreenIsReachableOnlyWithThatScreen() {
        assertTrue(WindowPlacement.isReachable(2500.0, 50.0, 1000.0, screens))
        assertFalse(WindowPlacement.isReachable(2500.0, 50.0, 1000.0, listOf(left)))
    }

    /** A window of which only a thin strip lies on the screen cannot be grabbed and is not reachable. */
    @Test
    fun positionAlmostOutsideIsNotReachable() {
        assertFalse(WindowPlacement.isReachable(-1250.0, 100.0, 1280.0, screens))
        assertTrue(WindowPlacement.isReachable(-1100.0, 100.0, 1280.0, screens))
    }

    /** A window below the usable area, with its title bar off the screen, is not reachable. */
    @Test
    fun positionBelowTheScreenIsNotReachable() {
        assertFalse(WindowPlacement.isReachable(100.0, 1100.0, 1280.0, screens))
        assertFalse(WindowPlacement.isReachable(100.0, -500.0, 1280.0, screens))
    }

    /** Without any screen nothing is reachable. */
    @Test
    fun noScreenMeansNothingIsReachable() {
        assertFalse(WindowPlacement.isReachable(0.0, 0.0, 1280.0, emptyList()))
    }

    /** A size that fits a screen stays as it is. */
    @Test
    fun fittingSizeStays() {
        assertEquals(1280.0 to 800.0, WindowPlacement.limitSize(1280.0, 800.0, 900.0, 600.0, screens))
    }

    /** A size larger than the largest screen is limited to it, but never below the minimum size of the window. */
    @Test
    fun oversizeIsLimitedToTheLargestScreen() {
        assertEquals(1920.0 to 1040.0, WindowPlacement.limitSize(5000.0, 4000.0, 900.0, 600.0, screens))
        assertEquals(900.0 to 600.0, WindowPlacement.limitSize(5000.0, 4000.0, 900.0, 600.0, listOf(Rectangle2D(0.0, 0.0, 800.0, 500.0))))
    }

    /** Without a screen the size is only limited from below. */
    @Test
    fun withoutScreensOnlyTheMinimumApplies() {
        assertEquals(900.0 to 600.0, WindowPlacement.limitSize(10.0, 10.0, 900.0, 600.0, emptyList()))
        assertEquals(5000.0 to 4000.0, WindowPlacement.limitSize(5000.0, 4000.0, 900.0, 600.0, emptyList()))
    }
}
