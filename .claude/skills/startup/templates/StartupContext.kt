package org.pcsoft.app.hocal.app.startup

import java.util.concurrent.ConcurrentHashMap

/**
 * What the steps of one start hand over, named by a [StartupKey]. The context knows no step: a step defines its key in
 * its companion object and takes the files it reads as constructor parameters.
 */
class StartupContext {
    private val values = ConcurrentHashMap<StartupKey<*>, Any>()

    // Set by `Startup` for the step that runs.
    internal var onReport: (Double, String, List<Any>) -> Unit = { _, _, _ -> }

    operator fun <T : Any> set(key: StartupKey<T>, value: T) {
        values[key] = value
    }

    @Suppress("UNCHECKED_CAST")
    operator fun <T : Any> get(key: StartupKey<T>): T = checkNotNull(values[key] as T?) { "No value for ${key.name}" }

    /** For a step that can measure: how much of it is done, from 0 to 1, and the text to show. */
    fun report(fraction: Double, messageKey: String, vararg arguments: Any) {
        onReport(fraction.coerceIn(0.0, 1.0), messageKey, arguments.toList())
    }
}
