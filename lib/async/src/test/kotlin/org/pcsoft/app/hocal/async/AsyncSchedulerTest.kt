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
        asyncTask(name, priority, cancellable = cancellable) {
            onDiscard { log.put("$name:discarded") }
            asyncStep {
                log.put("$name:first")
                gate?.pass()
            }
            asyncStep { log.put("$name:second") }
        }.asyncDone { log.put("$name:done") }

    // A failure of a step that gives nothing back.
    private fun fail(error: Throwable): Unit = throw error

    /**
     * Use case: a task runs from top to bottom, every step gives its result to the next one, and the end gets what the
     * function returned.
     */
    @Test
    fun `a task runs its steps in order and reports the result`() {
        var result: Result<Int>? = null

        scheduler.submit(
            asyncTask("work", TaskPriority.MEDIUM) {
                val value = asyncStep { 1 }
                asyncUiStep { log.put("ui:$value") }
                value + 1
            }.asyncDone {
                result = it
                log.put("done")
            },
        )

        assertEquals("ui:1", next())
        assertEquals("done", next())
        assertEquals(Result.success(2), result)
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
     * Use case: tasks of medium priority run one at a time in the order they were submitted, and they overtake the
     * tasks the application started itself.
     */
    @Test
    fun `medium tasks run in their order and before low ones`() {
        val gate = Gate()
        scheduler.submit(task("running", TaskPriority.MEDIUM, gate))
        gate.awaitEntry()
        scheduler.submit(task("automatic", TaskPriority.LOW))
        scheduler.submit(task("one", TaskPriority.MEDIUM))
        scheduler.submit(task("two", TaskPriority.MEDIUM))
        assertEquals(
            listOf(TaskState.RUNNING, TaskState.WAITING, TaskState.WAITING, TaskState.WAITING),
            scheduler.tasks().map { it.state },
        )

        gate.open()

        val order = (1..12).map { next() }.filter { it.endsWith(":done") }
        assertEquals(listOf("running:done", "one:done", "two:done", "automatic:done"), order)
    }

    /**
     * Use case: a task of high priority stops a running medium one at its next checkpoint; the medium one goes on
     * afterwards where it was stopped.
     */
    @Test
    fun `a high task pauses a medium one at its next step`() {
        val gate = Gate()
        val highGate = Gate()
        scheduler.submit(task("medium", TaskPriority.MEDIUM, gate))
        gate.awaitEntry()
        scheduler.submit(task("high", TaskPriority.HIGH, highGate))

        gate.open()
        highGate.awaitEntry()

        assertEquals(listOf(TaskState.PAUSED, TaskState.RUNNING), scheduler.tasks().map { it.state })
        highGate.open()
        assertEquals(
            listOf("medium:first", "high:first", "high:second", "high:done", "medium:second", "medium:done"),
            (1..6).map { next() },
        )
    }

    /**
     * Use case: a task the user starts stops one the application started at its next checkpoint.
     */
    @Test
    fun `a medium task pauses a low one`() {
        val gate = Gate()
        scheduler.submit(task("automatic", TaskPriority.LOW, gate))
        gate.awaitEntry()
        scheduler.submit(task("user", TaskPriority.MEDIUM))

        gate.open()

        assertEquals(
            listOf("automatic:first", "user:first", "user:second", "user:done", "automatic:second", "automatic:done"),
            (1..6).map { next() },
        )
    }

    /**
     * Use case: a step per element takes the elements an earlier step gave, and between two of them a higher priority
     * takes over.
     */
    @Test
    fun `a step per element has a checkpoint between the elements`() {
        val gate = Gate()
        scheduler.submit(
            asyncTask("each", TaskPriority.MEDIUM) {
                val elements = asyncStep { listOf(1, 2) }
                asyncForEach(elements) { element ->
                    log.put("element:$element")
                    if (element == 1) gate.pass()
                }
            }.asyncDone { log.put("each:done") },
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
            asyncTask("outside", TaskPriority.MEDIUM) {
                asyncStep(pausable = false, onInterrupt = { told.countDown() }) {
                    log.put("outside:run")
                    if (runs.incrementAndGet() == 1) {
                        started.countDown()
                        Thread.sleep(TimeUnit.SECONDS.toMillis(30))
                    }
                }
            }.asyncDone { log.put("outside:done:${it.exceptionOrNull()}") },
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
            asyncTask("medium", TaskPriority.MEDIUM) {
                asyncUiStep { log.put("medium:applied") }
            },
        )
        val apply = checkNotNull(queue.poll(10, TimeUnit.SECONDS))
        queued.submit(task("high", TaskPriority.HIGH))

        apply()

        assertFalse("medium:applied" in log)
        var tries = 0
        while (queued.tasks().isNotEmpty()) {
            check(tries++ < 1000) { "The tasks did not end" }
            queue.poll(10, TimeUnit.MILLISECONDS)?.invoke()
        }
        assertEquals(listOf("high:first", "high:second", "high:done", "medium:applied"), rest())
        queued.abortAll()
    }

    /**
     * Use case: a waiting task that allows it is cancelled: it never runs and reports nothing.
     */
    @Test
    fun `a waiting task is cancelled without ever running`() {
        val gate = Gate()
        scheduler.submit(task("running", TaskPriority.MEDIUM, gate))
        gate.awaitEntry()
        val id = scheduler.submit(task("waiting", TaskPriority.MEDIUM, cancellable = true))

        assertTrue(scheduler.tasks().single { it.id == id }.cancellable)
        assertTrue(scheduler.cancel(id))

        gate.open()
        assertEquals(listOf("running:first", "running:second", "running:done"), (1..3).map { next() })
        assertTrue(rest().isEmpty())
    }

    /**
     * Use case: a running task that is cancelled in a step that allows it ends at the next checkpoint: the following
     * step does not start and no result is reported.
     */
    @Test
    fun `a running task is cancelled at its next checkpoint`() {
        val gate = Gate()
        val id = scheduler.submit(task("work", TaskPriority.MEDIUM, gate, cancellable = true))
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
            asyncTask("apply", TaskPriority.MEDIUM) {
                asyncStep { }
                asyncStep(cancellable = false) { gate.pass() }
            }.asyncDone { log.put("apply:done") },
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
        scheduler.submit(task("running", TaskPriority.MEDIUM, gate))
        gate.awaitEntry()
        scheduler.submit(task("waiting", TaskPriority.MEDIUM))
        scheduler.submit(task("kept", TaskPriority.MEDIUM))

        scheduler.discard { it.kind != "kept" }
        assertEquals(listOf("kept"), scheduler.tasks().map { it.kind })
        gate.open()

        val events = (1..5).map { next() }
        assertEquals(
            setOf("running:first", "running:discarded", "kept:first", "kept:second", "kept:done"),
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
            asyncTask("long", TaskPriority.MEDIUM) {
                onDiscard { log.put("long:discarded") }
                asyncStep {
                    started.countDown()
                    Thread.sleep(TimeUnit.SECONDS.toMillis(30))
                }
            }.asyncDone { log.put("long:done") },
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
                asyncStep { fail(error) }
                asyncStep { log.put("never") }
            }.asyncDone {
                failure = it.exceptionOrNull()
                done.countDown()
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
            asyncTask("broken", TaskPriority.MEDIUM) {
                asyncUiStep { fail(error) }
            }.asyncDone { log.put("done:${it.exceptionOrNull()?.message}") },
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
            asyncTask("named", TaskPriority.MEDIUM, subject = "picture", blocking = true, tag = 7) {
                asyncStep { gate.pass() }
            }.asyncDone { done.countDown() },
        )
        val info = checkNotNull(seen.poll(10, TimeUnit.SECONDS)).single()

        assertEquals("named", info.kind)
        assertEquals("picture", info.subject)
        assertEquals(TaskPriority.MEDIUM, info.priority)
        assertTrue(info.blocking)
        assertEquals(7, info.tag)
        scheduler.removeListener(listener)
        gate.awaitEntry()
        seen.clear()
        gate.open()
        assertTrue(done.await(10, TimeUnit.SECONDS))
        assertTrue(seen.isEmpty())
    }

    /**
     * Use case: a task and its steps may be cancelled unless they say otherwise; the value of the task is the default of
     * its steps, and a task of high priority never may.
     */
    @Test
    fun `a task is cancellable unless it says otherwise`() {
        val gate = Gate()
        val highGate = Gate()
        scheduler.submit(asyncTask("plain", TaskPriority.MEDIUM) { asyncStep { gate.pass() } })
        scheduler.submit(asyncTask("waiting", TaskPriority.MEDIUM) { asyncStep { } })
        scheduler.submit(asyncTask("fixed", TaskPriority.LOW, cancellable = false) { asyncStep { } })
        gate.awaitEntry()

        assertEquals(listOf(true, true, false), scheduler.tasks().map { it.cancellable })
        scheduler.submit(asyncTask("high", TaskPriority.HIGH) { asyncStep { highGate.pass() } })
        assertFalse(scheduler.tasks().single { it.kind == "high" }.cancellable)

        gate.open()
        highGate.open()
    }

    /**
     * Use case: a paused task is cancelled with what its next step allows: it leaves at once, through the `finally`
     * blocks of its function, and reports nothing.
     */
    @Test
    fun `a paused task is cancelled through its finally blocks`() {
        val gate = Gate()
        val highGate = Gate()
        val id = scheduler.submit(
            asyncTask("medium", TaskPriority.MEDIUM, cancellable = false) {
                try {
                    asyncStep { gate.pass() }
                    asyncStep(cancellable = true) { log.put("medium:second") }
                } finally {
                    log.put("medium:finally")
                }
            }.asyncDone { log.put("medium:done") },
        )
        gate.awaitEntry()
        scheduler.submit(task("high", TaskPriority.HIGH, highGate))
        gate.open()
        highGate.awaitEntry()

        assertTrue(scheduler.tasks().single { it.id == id }.cancellable)
        assertTrue(scheduler.cancel(id))

        assertEquals(setOf("high:first", "medium:finally"), setOf(next(), next()))
        highGate.open()
        assertEquals(listOf("high:second", "high:done"), listOf(next(), next()))
        assertTrue(rest().isEmpty())
    }

    /**
     * Use case: a function that swallows the end of its task gets it again at the next step, and nothing it returns is
     * reported.
     */
    @Test
    fun `a dropped task that goes on applies nothing`() {
        val gate = Gate()
        val id = scheduler.submit(
            asyncTask("greedy", TaskPriority.MEDIUM) {
                runCatching {
                    asyncStep { gate.pass() }
                    asyncStep { log.put("never") }
                }
                log.put("swallowed")
                runCatching { asyncUiStep { log.put("never") } }
            }.asyncDone { log.put("greedy:done") },
        )
        gate.awaitEntry()

        assertTrue(scheduler.cancel(id))
        scheduler.submit(task("next", TaskPriority.MEDIUM))
        gate.open()

        assertEquals(
            listOf("swallowed", "next:first", "next:second", "next:done"),
            (1..4).map { next() },
        )
        assertTrue(rest().isEmpty())
    }

    /**
     * Use case: a task is listed by a user interface unless it says otherwise; a hidden one runs like any other, and a
     * task of high priority is always listed.
     */
    @Test
    fun `a hidden task says so and runs as usual`() {
        val gate = Gate()
        scheduler.submit(asyncTask("shown", TaskPriority.MEDIUM) { asyncStep { gate.pass() } })
        scheduler.submit(
            asyncTask("hidden", TaskPriority.LOW, visible = false) { asyncStep { log.put("hidden:ran") } },
        )
        gate.awaitEntry()
        scheduler.submit(asyncTask("high", TaskPriority.HIGH, visible = false) { asyncStep { } })

        assertEquals(listOf(true, false, true), scheduler.tasks().map { it.visible })

        gate.open()
        assertEquals("hidden:ran", next())
    }
}
