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

import org.pcsoft.app.hocal.app.startup.step.LoadSettingsStep
import org.pcsoft.app.hocal.app.startup.step.LoadStatusStep
import org.pcsoft.app.hocal.app.startup.step.LoadTemplatesStep
import org.pcsoft.app.hocal.app.startup.step.PrepareGpuStep
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Runs the jobs the application has to do before its first window, on a background thread, so the splash stays
 * animated.
 */
object Startup {
    /** The jobs of the application; they run one after another in this order. A new job is added here. */
    val steps: List<StartupStep> = listOf(
        LoadSettingsStep(),
        LoadStatusStep(),
        LoadTemplatesStep(),
        PrepareGpuStep(),
    )

    /** How long the start takes at least, so the splash does not just flash up. */
    private val MINIMUM_DURATION: Duration = Duration.ofSeconds(1)

    /**
     * Runs [steps] on a daemon thread and reports the end on the FX thread, not before [minimumDuration] has passed.
     * The first step that fails ends the start: the steps after it do not run. The operation is non-changing and runs
     * before the first window, so it blocks nothing and nothing blocks it.
     *
     * @param context what the steps work with
     * @param steps the jobs to run; tests give jobs of their own
     * @param minimumDuration the least time the start takes; tests give a shorter one
     * @param onProgress called on the FX thread before every step, for every report of a step and after the last one;
     * every step is the same share of the whole
     * @param onDone called on the FX thread after every step has returned
     * @param onError called on the FX thread with what a step has thrown, instead of [onDone]
     */
    fun run(
        context: StartupContext,
        steps: List<StartupStep> = this.steps,
        minimumDuration: Duration = MINIMUM_DURATION,
        onProgress: (StartupProgress) -> Unit = {},
        onDone: () -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        val delayed = CompletableFuture.delayedExecutor(minimumDuration.toMillis(), TimeUnit.MILLISECONDS)
        val minimum = CompletableFuture.runAsync({}, delayed)
        thread(isDaemon = true, name = "hocal-startup") {
            // Everything is caught, errors included: the splash must never stay on screen for good.
            val failure = runCatching { runSteps(context, steps, onProgress) }.exceptionOrNull()
            minimum.join()
            runOnFxThread { if (failure == null) onDone() else onError(failure) }
        }
    }

    private fun runSteps(context: StartupContext, steps: List<StartupStep>, onProgress: (StartupProgress) -> Unit) {
        fun report(progress: StartupProgress) = runOnFxThread { onProgress(progress) }

        steps.forEachIndexed { index, step ->
            context.onReport = { fraction, messageKey, arguments ->
                report(StartupProgress((index + fraction) / steps.size, messageKey, arguments))
            }
            report(StartupProgress(index.toDouble() / steps.size, step.messageKey))
            step.run(context)
        }
        steps.lastOrNull()?.let { report(StartupProgress(1.0, it.messageKey)) }
    }
}
