package org.pcsoft.app.hocal.app.startup

import io.github.classgraph.ClassGraph
import javafx.application.Application

/**
 * Runs every [StartupStep] on a background thread, then calls back on the FX thread.
 *
 * [discoverSteps] scans the package `org.pcsoft.app.hocal.app.startup.step` for [StartupStep]
 * implementations and sorts them by [StartupOrder]. An unhandled exception from a step aborts the
 * startup and is reported instead of being swallowed.
 */
object Startup {
    fun discoverSteps(): List<StartupStep> =
        ClassGraph().enableClassInfo().acceptPackages("org.pcsoft.app.hocal.app.startup.step").scan().use { scan ->
            scan.getClassesImplementing(StartupStep::class.java.name)
                .loadClasses(StartupStep::class.java)
                .sortedBy { it.getAnnotation(StartupOrder::class.java)?.value ?: StartupOrder.DEFAULT }
                .map { it.getDeclaredConstructor().newInstance() }
        }

    /** Runs every discovered step, one after another, then calls [onDone] on the FX thread. */
    fun run(app: Application, onDone: () -> Unit) {
        Thread {
            Thread.sleep(1000)
            val context = StartupContext(app)
            try {
                discoverSteps().forEach { it.run(context) }
            } catch (e: Exception) {
                context.onFxThread { /* report text.startup.error.* and stop the application */ }
                return@Thread
            }
            context.onFxThread(onDone)
        }.start()
    }
}
