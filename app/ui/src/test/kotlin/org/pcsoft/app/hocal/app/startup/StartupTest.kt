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

import javafx.application.Platform
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.startup.step.LoadSettingsStep
import org.pcsoft.app.hocal.app.startup.step.LoadStatusStep
import org.pcsoft.app.hocal.app.startup.step.LoadTemplatesStep
import org.pcsoft.app.hocal.app.startup.step.PrepareGpuStep
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Tests of [Startup] and [StartupContext] with steps of their own: the order, the threads and the failure. */
@ExtendWith(ApplicationExtension::class)
class StartupTest {

    /** What [Startup.run] reported. */
    private class Outcome {
        val ended = CountDownLatch(1)
        var done = false
        var failure: Throwable? = null
        var onFxThread = false
    }

    /**
     * Starts the toolkit; the test framework needs a stage although the tests show none.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
    }

    private fun run(steps: List<StartupStep>, minimumDuration: Duration = Duration.ZERO): Outcome {
        val outcome = Outcome()
        Startup.run(
            StartupContext(),
            steps,
            minimumDuration,
            onDone = {
                outcome.done = true
                outcome.onFxThread = Platform.isFxApplicationThread()
                outcome.ended.countDown()
            },
            onError = {
                outcome.failure = it
                outcome.onFxThread = Platform.isFxApplicationThread()
                outcome.ended.countDown()
            },
        )
        return outcome
    }

    /**
     * Use case: the steps run one after another in the order given, away from the FX thread, and the end is reported on
     * the FX thread.
     */
    @Test
    fun stepsRunInOrderInTheBackground() {
        val calls = mutableListOf<String>()
        val outcome = run(
            listOf(
                StartupStep { calls.add("first ${Platform.isFxApplicationThread()}") },
                StartupStep { calls.add("second ${Platform.isFxApplicationThread()}") },
            ),
        )

        assertTrue(outcome.ended.await(10, TimeUnit.SECONDS))
        assertEquals(listOf("first false", "second false"), calls)
        assertTrue(outcome.done)
        assertTrue(outcome.onFxThread)
    }

    /**
     * Use case: a step fails. The steps after it do not run, and what was thrown is reported on the FX thread instead of
     * the success.
     */
    @Test
    fun failingStepEndsTheStart() {
        val error = IllegalStateException("broken")
        var ranAfterwards = false
        val outcome = run(listOf(StartupStep { throw error }, StartupStep { ranAfterwards = true }))

        assertTrue(outcome.ended.await(10, TimeUnit.SECONDS))
        assertSame(error, outcome.failure)
        assertFalse(outcome.done)
        assertFalse(ranAfterwards)
        assertTrue(outcome.onFxThread)
    }

    /** Use case: the steps are over at once, but the end is not reported before the minimum duration has passed. */
    @Test
    fun endIsHeldBackForTheMinimumDuration() {
        val ran = CountDownLatch(1)
        val outcome = run(listOf(StartupStep { ran.countDown() }), Duration.ofSeconds(5))

        assertTrue(ran.await(10, TimeUnit.SECONDS))
        assertFalse(outcome.ended.await(500, TimeUnit.MILLISECONDS))
    }

    /** Use case: the application reads settings, state and templates and prepares the GPU before its first window. */
    @Test
    fun applicationHasItsStepsInOrder() {
        assertEquals(
            listOf(
                LoadSettingsStep::class,
                LoadStatusStep::class,
                LoadTemplatesStep::class,
                PrepareGpuStep::class,
            ),
            Startup.steps.map { it::class },
        )
    }

    /** Use case: without files of their own, the steps work with those of the application folder. */
    @Test
    fun contextNamesTheFilesOfTheApplication() {
        val context = StartupContext()

        assertEquals(AppHome.statusFile, context.statusFile)
        assertEquals(AppHome.settingsFile, context.settingsFile)
        assertEquals(AppHome.templatesDirectory, context.templatesDirectory)
    }
}
