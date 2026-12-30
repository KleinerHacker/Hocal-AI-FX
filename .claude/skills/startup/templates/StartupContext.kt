package org.pcsoft.app.hocal.app.startup

import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KType
import kotlin.reflect.typeOf

/**
 * What the steps of one start hand over, named by its type. The context knows no step: a step puts what it read and takes
 * the files it reads as constructor parameters.
 */
class StartupContext {
    private val values = ConcurrentHashMap<KType, Any>()

    // Set by `Startup` for the step that runs.
    internal var onReport: (Double, String, List<Any>) -> Unit = { _, _, _ -> }

    inline fun <reified T : Any> put(value: T) = put(typeOf<T>(), value)

    inline fun <reified T : Any> get(): T = get(typeOf<T>()) as T

    @PublishedApi
    internal fun put(type: KType, value: Any) {
        check(values.putIfAbsent(type, value) == null) { "$type has been handed over already" }
    }

    @PublishedApi
    internal fun get(type: KType): Any = checkNotNull(values[type]) { "No value of $type" }

    /** For a step that can measure: how much of it is done, from 0 to 1, and the text to show. */
    fun report(fraction: Double, messageKey: String, vararg arguments: Any) {
        onReport(fraction.coerceIn(0.0, 1.0), messageKey, arguments.toList())
    }
}
