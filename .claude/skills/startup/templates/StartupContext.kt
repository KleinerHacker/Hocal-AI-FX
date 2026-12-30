package org.pcsoft.app.hocal.app.startup

import java.nio.file.Path

/** What the steps of one start work with: the files they read and the results they hand to the first window. */
class StartupContext(val templateFile: Path) {
    // Set by `Startup` for the step that runs.
    internal var onReport: (Double, String, List<Any>) -> Unit = { _, _, _ -> }

    /** For a step that can measure: how much of it is done, from 0 to 1, and the text to show. */
    fun report(fraction: Double, messageKey: String, vararg arguments: Any) {
        onReport(fraction.coerceIn(0.0, 1.0), messageKey, arguments.toList())
    }

    /** The result of a step; written on the startup thread, read after `Startup.run` has reported the end. */
    lateinit var templateResult: String
}
