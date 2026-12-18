package org.pcsoft.app.hocal.app.startup

/**
 * One job the application has to do before its first window.
 *
 * Implementations live in the package `org.pcsoft.app.hocal.app.startup.step`, need a public
 * no-argument constructor, and are picked up by the scan on their own - there is no list to add them
 * to. Give one `@StartupOrder(n)` when it must run before or after another step.
 */
interface StartupStep {
    /** Runs on the startup background thread. Must finish on its own - no endless wait. */
    fun run(context: StartupContext)
}
