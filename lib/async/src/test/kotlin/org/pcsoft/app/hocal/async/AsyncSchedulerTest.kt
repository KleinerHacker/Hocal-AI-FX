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

package org.pcsoft.app.hocal.async

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Tests of the [AsyncScheduler]. A step that has to be looked at while it runs waits at a [Gate]; the thread of the
 * user interface is either the thread of the task itself or, where the moment matters, a queue the test runs.
 */
class AsyncSchedulerTest {

    private val scheduler = AsyncScheduler { it() }

    private val log = LinkedBlockingQueue<String>()

    // Holds a step until the test lets it go.
    private class Gate {
        private val entered = CountDownLatch(1)
        private val released = CountDownLatch(1)

        fun pass() {
            entered.countDown()
            check(released.await(10, TimeUnit.SECONDS)) { "The gate was never opened" }
        }

        fun awaitEntry() = check(entered.await(10, TimeUnit.SECONDS)) { "The step never ran" }

        fun open() = released.countDown()
    }

    /** Ends whatever a test has left running. */
    @AfterEach
    fun abort() {
        scheduler.abortAll()
    }

    private fun next(): String = checkNotNull(log.poll(10, TimeUnit.SECONDS)) { "Nothing happened" }

    private fun rest(): List<String> = generateSequence { log.poll() }.toList()

    private fun task(name: String, priority: TaskPriority, gate: Gate? = null, cancellable: Boolean = false) =
        asyncTask(name, priority) {
            asyncStep(cancellable = cancellable) {
                log.put("$name:first")
                gate?.pass()
            }
            asyncStep(cancellable = cancellable) { log.put("$name:second") }
            onDiscard { log.put("$name:discarded") }
            asyncDone { log.put("$name:done") }
        }

    /**
     * Use case: a task runs its steps one after another and reports the end without an error.
     */
    @Test
    fun `a task runs its steps in order and reports the end`() {
        var failure: Throwable? = IllegalStateException("not called")

        scheduler.submit(
            asyncTask("work", TaskPriority.LOW) {
                var value = 0
                asyncStep { value = 1 }
                asyncUiStep { log.put("ui:$value") }
                asyncDone {
                    failure = it
                    log.put("done")
                }
            },
        )

        assertEquals("ui:1", next())
        assertEquals("done", next())
        assertNull(failure)
        assertTrue(scheduler.tasks().isEmpty())
    }

    /**
     * Use case: a second task of high priority is refused while one is not finished; a later one is accepted.
     */
    @Test
    fun `a second task of high priority is refused`() {
        val gate = Gate()
        scheduler.submit(task("first", TaskPriority.HIGH, gate))
        gate.awaitEntry()

        assertThrows(IllegalStateException::class.java) { scheduler.submit(task("second", TaskPriority.HIGH)) }

        gate.open()
        assertEquals(listOf("first:first", "first:second", "first:done"), listOf(next(), next(), next()))
        scheduler.submit(task("third", TaskPriority.HIGH))
        assertEquals("third:first", next())
    }

    /**
     * Use case: tasks of low priority run one at a time in the order they were submitted, and they overtake the tasks
     * the application started itself.
     */
    @Test
    fun `low tasks run in their order and before very low ones`() {
        val gate = Gate()
        scheduler.submit(task("running", TaskPriority.LOW, gate))
        gate.awaitEntry()
        scheduler.submit(task("automatic", TaskPriority.VERY_LOW))
        scheduler.submit(task("one", TaskPriority.LOW))
        scheduler.submit(task("two", TaskPriority.LOW))
        assertEquals(
            listOf(TaskState.RUNNING, TaskState.WAITING, TaskState.WAITING, TaskState.WAITING),
            scheduler.tasks().map { it.state },
        )

        gate.open()

        val order = (1..12).map { next() }.filter { it.endsWith(":done") }
        assertEquals(listOf("running:done", "one:done", "two:done", "automatic:done"), order)
    }

    /**
     * Use case: a task of high priority stops a running low one at its next checkpoint; the low one goes on afterwards
     * where it was stopped.
     */
    @Test
    fun `a high task pauses a low one at its next step`() {
        val gate = Gate()
        val highGate = Gate()
        scheduler.submit(task("low", TaskPriority.LOW, gate))
        gate.awaitEntry()
        scheduler.submit(task("high", TaskPriority.HIGH, highGate))

        gate.open()
        highGate.awaitEntry()

        assertEquals(listOf(TaskState.PAUSED, TaskState.RUNNING), scheduler.tasks().map { it.state })
        highGate.open()
        assertEquals(
            listOf("low:first", "high:first", "high:second", "high:done", "low:second", "low:done"),
            (1..6).map { next() },
        )
    }

    /**
     * Use case: a task the user starts stops one the application started at its next checkpoint.
     */
    @Test
    fun `a low task pauses a very low one`() {
        val gate = Gate()
        scheduler.submit(task("automatic", TaskPriority.VERY_LOW, gate))
        gate.awaitEntry()
        scheduler.submit(task("user", TaskPriority.LOW))

        gate.open()

        assertEquals(
            listOf("automatic:first", "user:first", "user:second", "user:done", "automatic:second", "automatic:done"),
            (1..6).map { next() },
        )
    }

    /**
     * Use case: the elements of a step per element are asked for when the task gets there, and between two of them a
     * higher priority takes over.
     */
    @Test
    fun `a step per element has a checkpoint between the elements`() {
        val gate = Gate()
        scheduler.submit(
            asyncTask("each", TaskPriority.LOW) {
                var elements = emptyList<Int>()
                asyncStep { elements = listOf(1, 2) }
                asyncForEach({ elements }) { element ->
                    log.put("element:$element")
                    if (element == 1) gate.pass()
                }
                asyncDone { log.put("each:done") }
            },
        )
        gate.awaitEntry()
        scheduler.submit(task("high", TaskPriority.HIGH))

        gate.open()

        assertEquals(
            listOf("element:1", "high:first", "high:second", "high:done", "element:2", "each:done"),
            (1..6).map { next() },
        )
    }

    /**
     * Use case: a step that must not stay unfinished is interrupted for a higher priority, is told so, and runs again
     * from its start afterwards.
     */
    @Test
    fun `a step that cannot pause is interrupted and repeated`() {
        val runs = AtomicInteger()
        val started = CountDownLatch(1)
        val told = CountDownLatch(1)
        scheduler.submit(
            asyncTask("outside", TaskPriority.LOW) {
                asyncStep(pausable = false, onInterrupt = { told.countDown() }) {
                    log.put("outside:run")
                    if (runs.incrementAndGet() == 1) {
                        started.countDown()
                        Thread.sleep(TimeUnit.SECONDS.toMillis(30))
                    }
                }
                asyncDone { log.put("outside:done:$it") }
            },
        )
        assertTrue(started.await(10, TimeUnit.SECONDS))

        scheduler.submit(task("high", TaskPriority.HIGH))

        assertEquals(
            listOf("outside:run", "high:first", "high:second", "high:done", "outside:run", "outside:done:null"),
            (1..6).map { next() },
        )
        assertTrue(told.await(10, TimeUnit.SECONDS))
    }

    /**
     * Use case: a step of the user interface that is already on its way does not run once a higher priority was
     * submitted; it runs when that one has ended.
     */
    @Test
    fun `a result is applied only while no higher priority waits`() {
        val queue = LinkedBlockingQueue<() -> Unit>()
        val queued = AsyncScheduler { queue.put(it) }
        queued.submit(
            asyncTask("low", TaskPriority.LOW) {
                asyncUiStep { log.put("low:applied") }
            },
        )
        val apply = checkNotNull(queue.poll(10, TimeUnit.SECONDS))
        queued.submit(task("high", TaskPriority.HIGH))

        apply()

        assertFalse("low:applied" in log)
        var tries = 0
        while (queued.tasks().isNotEmpty()) {
            check(tries++ < 1000) { "The tasks did not end" }
            queue.poll(10, TimeUnit.MILLISECONDS)?.invoke()
        }
        assertEquals(listOf("high:first", "high:second", "high:done", "low:applied"), rest())
        queued.abortAll()
    }

    /**
     * Use case: a waiting task that allows it is cancelled: it never runs and its discard is called.
     */
    @Test
    fun `a waiting task is cancelled without ever running`() {
        val gate = Gate()
        scheduler.submit(task("running", TaskPriority.LOW, gate))
        gate.awaitEntry()
        val id = scheduler.submit(task("waiting", TaskPriority.LOW, cancellable = true))

        assertTrue(scheduler.tasks().single { it.id == id }.cancellable)
        assertTrue(scheduler.cancel(id))

        gate.open()
        assertEquals(listOf("running:first", "waiting:discarded", "running:second", "running:done"), (1..4).map { next() })
    }

    /**
     * Use case: a running task that is cancelled in a step that allows it ends at the next checkpoint: the following
     * step does not start and no result is reported.
     */
    @Test
    fun `a running task is cancelled at its next checkpoint`() {
        val gate = Gate()
        val id = scheduler.submit(task("work", TaskPriority.LOW, gate, cancellable = true))
        gate.awaitEntry()

        assertTrue(scheduler.cancel(id))
        assertFalse(scheduler.tasks().single().cancellable)
        gate.open()

        assertEquals(listOf("work:first", "work:discarded"), listOf(next(), next()))
        assertTrue(scheduler.tasks().isEmpty())
    }

    /**
     * Use case: the task decides per step whether it can be cancelled; once a step that cannot is running, the cancel is
     * refused and the task ends as usual. A task of high priority and an unknown id are refused as well.
     */
    @Test
    fun `a cancel is refused where the task does not allow it`() {
        val gate = Gate()
        val id = scheduler.submit(
            asyncTask("apply", TaskPriority.LOW) {
                asyncStep(cancellable = true) { }
                asyncStep(cancellable = false) { gate.pass() }
                asyncDone { log.put("apply:done") }
            },
        )
        gate.awaitEntry()

        assertFalse(scheduler.tasks().single().cancellable)
        assertFalse(scheduler.cancel(id))
        val high = scheduler.submit(task("high", TaskPriority.HIGH, cancellable = true))
        assertFalse(scheduler.cancel(high))
        assertFalse(scheduler.cancel(999))

        gate.open()
        assertEquals(listOf("high:first", "high:second", "high:done", "apply:done"), (1..4).map { next() })
    }

    /**
     * Use case: discarded tasks end without a result, whether they can be cancelled or not: the waiting one never runs,
     * the running one stops at its next checkpoint; other tasks go on.
     */
    @Test
    fun `discarded tasks end without a result`() {
        val gate = Gate()
        scheduler.submit(task("running", TaskPriority.LOW, gate))
        gate.awaitEntry()
        scheduler.submit(task("waiting", TaskPriority.LOW))
        scheduler.submit(task("kept", TaskPriority.LOW))

        scheduler.discard { it.kind != "kept" }
        assertEquals(listOf("kept"), scheduler.tasks().map { it.kind })
        gate.open()

        val events = (1..6).map { next() }
        assertEquals(
            setOf("running:first", "waiting:discarded", "running:discarded", "kept:first", "kept:second", "kept:done"),
            events.toSet(),
        )
    }

    /**
     * Use case: "abort" ends everything at once: the running task is interrupted, no result is reported, what was
     * produced is discarded and a new task runs right away.
     */
    @Test
    fun `abort ends every task and frees the place`() {
        val started = CountDownLatch(1)
        scheduler.submit(
            asyncTask("long", TaskPriority.LOW) {
                asyncStep {
                    started.countDown()
                    Thread.sleep(TimeUnit.SECONDS.toMillis(30))
                }
                onDiscard { log.put("long:discarded") }
                asyncDone { log.put("long:done") }
            },
        )
        assertTrue(started.await(10, TimeUnit.SECONDS))

        scheduler.abortAll()

        assertTrue(scheduler.tasks().isEmpty())
        assertEquals("long:discarded", next())
        scheduler.submit(task("new", TaskPriority.HIGH))
        assertEquals(listOf("new:first", "new:second", "new:done"), (1..3).map { next() })
    }

    /**
     * Use case: a step that fails skips the steps after it, and the end reports its error.
     */
    @Test
    fun `a failing step ends the task with its error`() {
        val error = IllegalStateException("broken")
        var failure: Throwable? = null
        val done = CountDownLatch(1)

        scheduler.submit(
            asyncTask("broken", TaskPriority.HIGH) {
                asyncStep { throw error }
                asyncStep { log.put("never") }
                asyncDone {
                    failure = it
                    done.countDown()
                }
            },
        )

        assertTrue(done.await(10, TimeUnit.SECONDS))
        assertEquals(error, failure)
        assertTrue(rest().isEmpty())
    }

    /**
     * Use case: an error of a step of the user interface ends the task with that error as well.
     */
    @Test
    fun `a failing step of the user interface is reported`() {
        val error = IllegalStateException("broken")

        scheduler.submit(
            asyncTask("broken", TaskPriority.LOW) {
                asyncUiStep { throw error }
                asyncDone { log.put("done:${it?.message}") }
            },
        )

        assertEquals("done:broken", next())
    }

    /**
     * Use case: an observer is told about every change and reads the current tasks with their data; a released observer
     * is not called any more.
     */
    @Test
    fun `observers see the tasks and their data`() {
        val seen = LinkedBlockingQueue<List<TaskInfo>>()
        val listener: () -> Unit = { seen.put(scheduler.tasks()) }
        scheduler.addListener(listener)
        val gate = Gate()
        val done = CountDownLatch(1)

        scheduler.submit(
            asyncTask("named", TaskPriority.LOW, subject = "picture", blocking = true, tag = 7) {
                asyncStep { gate.pass() }
                asyncDone { done.countDown() }
            },
        )
        val info = checkNotNull(seen.poll(10, TimeUnit.SECONDS)).single()

        assertEquals("named", info.kind)
        assertEquals("picture", info.subject)
        assertEquals(TaskPriority.LOW, info.priority)
        assertTrue(info.blocking)
        assertEquals(7, info.tag)
        scheduler.removeListener(listener)
        gate.awaitEntry()
        seen.clear()
        gate.open()
        assertTrue(done.await(10, TimeUnit.SECONDS))
        assertTrue(seen.isEmpty())
    }
}
