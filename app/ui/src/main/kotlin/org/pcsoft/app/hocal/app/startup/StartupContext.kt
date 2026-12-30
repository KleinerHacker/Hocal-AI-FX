/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app.startup

import java.util.concurrent.ConcurrentHashMap

/**
 * What the [StartupStep]s of one start hand over to each other and to the first window, as values named by a
 * [StartupKey]. The context knows no step: a new step brings its own keys and changes nothing here.
 *
 * The values are written by the steps on the startup thread and may be read by a later step, or once [Startup.run] has
 * reported the end.
 */
class StartupContext {
    private val values = ConcurrentHashMap<StartupKey<*>, Any>()

    // Set by [Startup] for the step that runs; outside of a start a report goes nowhere.
    internal var onReport: (Double, String, List<Any>) -> Unit = { _, _, _ -> }

    /**
     * Hands over a value; one written before under the same key is replaced.
     *
     * @param key what the value is
     * @param value the value
     */
    operator fun <T : Any> set(key: StartupKey<T>, value: T) {
        values[key] = value
    }

    /**
     * The value handed over under [key].
     *
     * @param key what is asked for
     * @throws IllegalStateException if no step has handed over such a value
     */
    operator fun <T : Any> get(key: StartupKey<T>): T {
        // Only set writes into the map, and it takes a value of the type of its key only.
        @Suppress("UNCHECKED_CAST")
        val value = values[key] as T?
        return checkNotNull(value) { "No step of the start has handed over '${key.name}'" }
    }

    /**
     * Tells the splash how far the running step is, for a step that can measure it. Until a step calls this, the bar of
     * the splash runs without telling how far.
     *
     * @param fraction how much of the step is done, from 0 to 1; a value outside is limited
     * @param messageKey the key of the text in the message bundle to show from now on
     * @param arguments what the placeholders of the text stand for
     */
    fun report(fraction: Double, messageKey: String, vararg arguments: Any) {
        onReport(fraction.coerceIn(0.0, 1.0), messageKey, arguments.toList())
    }
}
