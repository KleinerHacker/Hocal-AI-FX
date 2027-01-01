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

package org.pcsoft.app.hocal.app.startup

import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KType
import kotlin.reflect.typeOf

/**
 * What the [StartupStep]s of one start hand over to each other and to the first window. A value is named by its type, its
 * type arguments included, so the context knows no step and whoever reads a value needs its type only. There is one value
 * per type: a step that would hand over a type another one uses already brings a class of its own for it.
 *
 * The values are written by the steps on the startup thread and may be read by a later step, or once [Startup.run] has
 * reported the end.
 */
class StartupContext {
    private val values = ConcurrentHashMap<KType, Any>()

    // Set by [Startup] for the step that runs; outside of a start a report goes nowhere.
    internal var onReport: (Double?, String, List<Any>) -> Unit = { _, _, _ -> }

    /**
     * Hands over a value under the type it is declared with.
     *
     * @param T the type the value is read with
     * @param value the value
     * @throws IllegalStateException if a value of that type has been handed over already
     */
    inline fun <reified T : Any> put(value: T) = put(typeOf<T>(), value)

    /**
     * The value handed over as [T].
     *
     * @param T the type asked for
     * @throws IllegalStateException if no step has handed over such a value
     */
    inline fun <reified T : Any> get(): T = get(typeOf<T>()) as T

    @PublishedApi
    internal fun put(type: KType, value: Any) {
        check(values.putIfAbsent(type, value) == null) { "A step of the start has handed over $type already" }
    }

    @PublishedApi
    internal fun get(type: KType): Any = checkNotNull(values[type]) { "No step of the start has handed over $type" }

    /**
     * Tells the splash what the running step does and how far it is. Until a step calls this, the bar of the splash runs
     * without telling how far.
     *
     * @param fraction how much of the step is done, from 0 to 1; a value outside is limited. `null` for a part of the
     * step that cannot be measured
     * @param messageKey the key of the text in the message bundle to show from now on
     * @param arguments what the placeholders of the text stand for
     */
    fun report(fraction: Double?, messageKey: String, vararg arguments: Any) {
        onReport(fraction?.coerceIn(0.0, 1.0), messageKey, arguments.toList())
    }
}
