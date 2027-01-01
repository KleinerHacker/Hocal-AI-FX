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

import javafx.application.Platform
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.startup.step.LoadSettingsStep
import org.pcsoft.app.hocal.app.startup.step.LoadStatusStep
import org.pcsoft.app.hocal.app.startup.step.LoadTemplatesStep
import org.pcsoft.app.hocal.app.startup.step.PrepareExternalToolsStep
import org.pcsoft.app.hocal.app.startup.step.PrepareGpuStep
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.time.Duration
import java.util.ResourceBundle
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

    private fun step(key: String, action: (StartupContext) -> Unit): StartupStep = object : StartupStep {
        override val messageKey = key

        override fun run(context: StartupContext) = action(context)
    }

    private fun run(
        steps: List<StartupStep>,
        minimumDuration: Duration = Duration.ZERO,
        onProgress: (StartupProgress) -> Unit = {},
    ): Outcome {
        val outcome = Outcome()
        Startup.run(
            StartupContext(),
            steps,
            minimumDuration,
            onProgress,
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
                step("a") { calls.add("first ${Platform.isFxApplicationThread()}") },
                step("b") { calls.add("second ${Platform.isFxApplicationThread()}") },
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
        val outcome = run(listOf(step("a") { throw error }, step("b") { ranAfterwards = true }))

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
        val outcome = run(listOf(step("a") { ran.countDown() }), Duration.ofSeconds(5))

        assertTrue(ran.await(10, TimeUnit.SECONDS))
        assertFalse(outcome.ended.await(500, TimeUnit.MILLISECONDS))
    }

    /**
     * Use case: the splash learns on the FX thread which step runs. Only a step that can measure says how far it is; its
     * fraction is that of the step, and a value outside of 0 to 1 is limited.
     */
    @Test
    fun progressIsReported() {
        val reported = mutableListOf<StartupProgress>()
        var onFxThread = true
        val outcome = run(
            listOf(
                step("a") {
                    it.report(0.5, "a.half", 3, 12)
                    it.report(2.0, "a.over")
                },
                step("b") {},
            ),
            onProgress = {
                reported.add(it)
                onFxThread = onFxThread && Platform.isFxApplicationThread()
            },
        )

        assertTrue(outcome.ended.await(10, TimeUnit.SECONDS))
        assertEquals(
            listOf(
                StartupProgress(null, "a"),
                StartupProgress(0.5, "a.half", listOf(3, 12)),
                StartupProgress(1.0, "a.over"),
                StartupProgress(null, "b"),
            ),
            reported,
        )
        assertTrue(onFxThread)
    }

    /** Use case: a step names a part it cannot measure; the splash gets its text without a progress. */
    @Test
    fun reportWithoutAFractionKeepsTheBarOpen() {
        val context = StartupContext()
        var reported: Triple<Double?, String, List<Any>>? = null
        context.onReport = { fraction, messageKey, arguments -> reported = Triple(fraction, messageKey, arguments) }

        context.report(null, "a.open", "tool")

        assertEquals(Triple<Double?, String, List<Any>>(null, "a.open", listOf("tool")), reported)
    }

    /** Use case: a step is run on its own, as its test does; what it reports goes nowhere. */
    @Test
    fun reportWithoutAStartIsIgnored() {
        assertDoesNotThrow { StartupContext().report(0.5, "a") }
    }

    /** Use case: every step of the application has its text in the message bundle. */
    @Test
    fun everyStepHasItsText() {
        val bundle = ResourceBundle.getBundle("messages/bundle")

        Startup.steps.forEach { assertTrue(bundle.containsKey(it.messageKey), it.messageKey) }
    }

    /** Use case: the application reads its files, prepares the GPU and the downloaded software before its first window. */
    @Test
    fun applicationHasItsStepsInOrder() {
        assertEquals(
            listOf(
                LoadSettingsStep::class,
                LoadStatusStep::class,
                LoadTemplatesStep::class,
                PrepareGpuStep::class,
                PrepareExternalToolsStep::class,
            ),
            Startup.steps.map { it::class },
        )
    }

    /** The data of a made up step. */
    private data class Plugins(val names: List<String>)

    /** Use case: what a step hands over is read by its type, the type arguments included. */
    @Test
    fun valuesAreHandedOverByTheirType() {
        val context = StartupContext()

        context.put(Plugins(listOf("a")))
        context.put(listOf("b"))
        context.put(listOf(1))

        assertEquals(Plugins(listOf("a")), context.get<Plugins>())
        assertEquals(listOf("b"), context.get<List<String>>())
        assertEquals(listOf(1), context.get<List<Int>>())
    }

    /** Use case: two values of one type would overwrite each other, so the second one is refused. */
    @Test
    fun secondValueOfATypeIsRefused() {
        val context = StartupContext()
        context.put(Plugins(listOf("a")))

        val failure = assertThrows(IllegalStateException::class.java) { context.put(Plugins(listOf("b"))) }

        assertTrue(failure.message!!.contains("Plugins"), failure.message)
        assertEquals(Plugins(listOf("a")), context.get<Plugins>())
    }

    /** Use case: a value that no step has handed over is an error that names its type. */
    @Test
    fun missingValueIsNamed() {
        val failure = assertThrows(IllegalStateException::class.java) { StartupContext().get<Plugins>() }

        assertTrue(failure.message!!.contains("Plugins"), failure.message)
    }
}
