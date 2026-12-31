package org.pcsoft.app.hocal.app.startup

/**
 * One job the application has to do before its first window.
 *
 * Implementations live in the package `org.pcsoft.app.hocal.app.startup.step` and are listed in `Startup.steps`.
 */
interface StartupStep {
    /** The key of the text the splash shows while the step runs. */
    val messageKey: String

    /** Runs on the startup background thread. Must finish on its own - no endless wait. */
    fun run(context: StartupContext)
}
