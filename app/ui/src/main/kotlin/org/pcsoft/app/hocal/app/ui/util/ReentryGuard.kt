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

/**
 * Keeps a change from running its own echo: while code guarded by this object runs, listeners that would write the
 * same change back ask the guard and stay quiet.
 *
 * A typical case are two properties that follow each other. The code that writes the first one runs
 * [runGuarded]; the listener on the second one uses [tryRun] and does nothing in that time.
 *
 * ```kotlin
 * private val echo = ReentryGuard()
 *
 * fun apply() = echo.runGuarded { tree.select(item) }
 * tree.selectedItemProperty().addListener { _, _, item -> echo.tryRun { viewModel.userSelected(item) } }
 * ```
 *
 * The guard is NOT thread safe; it belongs to one thread, in the user interface the FX thread. Guarded sections may
 * be nested, the guard is open again when the outermost one ends.
 */
internal class ReentryGuard {
    private var depth = 0

    /** `true` while a section guarded by [runGuarded] is running. */
    val isActive: Boolean
        get() = depth > 0

    /**
     * Runs [action] only if no guarded section is running; the action itself is not guarded.
     *
     * @param action the work to do when the guard is open
     * @return `true` if the action ran, `false` if the guard was active and the action was skipped
     */
    fun tryRun(action: () -> Unit): Boolean {
        if (isActive) return false
        action()
        return true
    }

    /**
     * Runs [action] as a guarded section: [isActive] is `true` and [tryRun] skips its action until the action has
     * ended, also when it ends with an exception.
     *
     * @param action the work to do under guard
     * @return the result of the action
     */
    fun <T> runGuarded(action: () -> T): T {
        depth++
        try {
            return action()
        } finally {
            depth--
        }
    }
}
