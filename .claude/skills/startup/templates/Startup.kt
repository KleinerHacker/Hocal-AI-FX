package org.pcsoft.app.hocal.app.startup

import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import kotlin.concurrent.thread

/** Simplified template: runs the listed steps on a background thread and reports the end on the FX thread. */
object Startup {
    /** The jobs of the application, run in this order. A new job is added here. */
    val steps: List<StartupStep>
        get() = listOf(/* TemplateStep() */)

    fun run(
        context: StartupContext,
        onProgress: (fraction: Double?, messageKey: String) -> Unit,
        onDone: () -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        thread(isDaemon = true, name = "hocal-startup") {
            val failure = runCatching {
                context.onReport = { fraction, messageKey, _ -> runOnFxThread { onProgress(fraction, messageKey) } }
                steps.forEach { step ->
                    runOnFxThread { onProgress(null, step.messageKey) }
                    step.run(context)
                }
            }.exceptionOrNull()
            runOnFxThread { if (failure == null) onDone() else onError(failure) }
        }
    }
}
