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

import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutionException
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock

/** Where a task of an [AsyncScheduler] stands. */
enum class TaskState {
    /** Not begun yet. */
    WAITING,

    /** It has the one place and works. */
    RUNNING,

    /** Begun, and stopped at a checkpoint until no higher priority is left. */
    PAUSED,
}

/**
 * A task as an [AsyncScheduler] sees it at one moment.
 *
 * @property id identifies the task for [AsyncScheduler.cancel].
 * @property state where it stands.
 * @property cancellable whether [AsyncScheduler.cancel] would be accepted now.
 * @property visible whether a user interface lists it, see [AsyncTask.visible].
 */
data class TaskInfo(
    val id: Long,
    val kind: String,
    val priority: TaskPriority,
    val subject: String,
    val name: String,
    val blocking: Boolean,
    val tag: Any?,
    val state: TaskState,
    val cancellable: Boolean,
    val visible: Boolean = true,
)

/**
 * Runs [AsyncTask]s one at a time, never two at once.
 *
 * The task with the highest priority has the place; within a priority a paused one goes on before a waiting one, and the
 * waiting ones run in the order they were submitted. A lower priority that runs while a higher one is submitted stops at
 * its next checkpoint and goes on afterwards. A [TaskPriority.HIGH] task is never queued: a second one is refused.
 *
 * It may be used from any thread.
 *
 * @param uiDispatcher hands an action over to the thread of the user interface; it runs the UI steps and the
 * [AsyncTask.asyncDone] of the tasks.
 */
class AsyncScheduler(private val uiDispatcher: (() -> Unit) -> Unit) {
    private val lock = ReentrantLock()
    private val placeChanged = lock.newCondition()
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    // Every task that is not finished, in the order of submission.
    private val entries = ArrayList<Entry>()

    // The task that has the place; it may have left [entries] already while its step is still ending.
    private var active: Entry? = null
    private var nextId = 0L

    /** Calls [listener] after every change of [tasks], on the thread that made the change. */
    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    /** Releases a [listener] of [addListener]. */
    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }

    /** The tasks that are not finished, in the order of submission. */
    fun tasks(): List<TaskInfo> = lock.withLock {
        entries.map {
            val task = it.task
            val visible = task.visible || task.priority == TaskPriority.HIGH
            TaskInfo(
                it.id, task.kind, task.priority, task.subject, task.name, task.blocking, task.tag, it.state,
                it.cancellable, visible,
            )
        }
    }

    /**
     * Takes [task] over; it runs as soon as the place is free for it. Returns at once.
     *
     * @return the id of the task.
     * @throws IllegalStateException if the task is [TaskPriority.HIGH] and another one of that priority is not finished.
     */
    fun submit(task: AsyncTask<*>): Long {
        val id = lock.withLock {
            check(task.priority != TaskPriority.HIGH || entries.none { it.task.priority == TaskPriority.HIGH }) {
                "A task of high priority runs already, '${task.kind}' cannot start"
            }
            val entry = Entry(++nextId, task)
            entries += entry
            dispatchNext()
            entry.id
        }
        changed()
        return id
    }

    /**
     * Cancels the task [id] if it allows that now: a waiting or paused task ends at once, a running one at its next
     * checkpoint. A [TaskPriority.HIGH] task cannot be cancelled.
     *
     * @return `false` if the task is unknown or does not allow it; nothing happens then.
     */
    fun cancel(id: Long): Boolean {
        lock.withLock {
            val entry = entries.firstOrNull { it.id == id } ?: return false
            if (!entry.cancellable) return false
            val running = entry.step
            if (running == null) {
                drop(entry)
            } else {
                entry.cancelRequested = true
                if (!running.pausable) interrupt(entry)
            }
        }
        changed()
        return true
    }

    /**
     * Drops every task [matching] holds for, whether it may be cancelled or not: it never starts, or ends at its next
     * checkpoint, and its result is not applied.
     */
    fun discard(matching: (TaskInfo) -> Boolean) {
        val ids = tasks().filter(matching).map { it.id }.toSet()
        if (ids.isEmpty()) return
        lock.withLock {
            entries.filter { it.id in ids }.forEach { entry ->
                drop(entry)
                if (entry.step?.pausable == false) interrupt(entry)
            }
        }
        changed()
    }

    /**
     * Ends everything, for the end of the application: all tasks are dropped and their threads interrupted, the place
     * is free at once. A step that does not react to the interrupt runs to its end in the background.
     */
    fun abortAll() {
        lock.withLock {
            entries.toList().forEach { entry ->
                drop(entry)
                interrupt(entry)
            }
            active = null
        }
        changed()
    }

    // Under the lock: gives the free place to the best task, or makes a lower one give it up.
    private fun dispatchNext() {
        val best = entries.filter { it !== active }
            .minWithOrNull(compareBy<Entry>({ it.task.priority }, { if (it.state == TaskState.PAUSED) 0 else 1 }, { it.id }))
            ?: return
        val current = active
        if (current == null) {
            active = best
            best.state = TaskState.RUNNING
            if (best.thread == null) {
                best.thread = thread(isDaemon = true, name = "hocal-async-${best.task.kind}") { run(best, best.task) }
            } else {
                placeChanged.signalAll()
            }
        } else if (best.task.priority < current.task.priority && current.step?.pausable == false && !current.restart) {
            current.restart = true
            interrupt(current)
        }
    }

    // Under the lock: interrupts the thread of a task and tells its step, on a thread of its own because it may take long.
    private fun interrupt(entry: Entry) {
        val running = entry.thread ?: return
        running.interrupt()
        val handler = entry.step?.onInterrupt ?: return
        thread(isDaemon = true, name = "hocal-async-interrupt") { handler() }
    }

    private fun drop(entry: Entry) {
        entry.dropped = true
        entries.remove(entry)
        placeChanged.signalAll()
    }

    private fun higherWaits(entry: Entry): Boolean = entries.any { it.task.priority < entry.task.priority }

    private fun changed() = listeners.forEach { it() }

    // The life of a task on its own thread. A dropped task that never got the place runs nothing.
    private fun <T> run(entry: Entry, task: AsyncTask<T>) {
        try {
            if (!awaitPlace(entry, null)) return
            val result: Result<T> = try {
                Result.success(task.body(AsyncScope(Steps(entry), task.cancellable)))
            } catch (_: TaskDropped) {
                return
            } catch (e: Throwable) {
                Result.failure(e)
            }
            lock.withLock { entry.begun = true }
            while (awaitPlace(entry, null)) {
                if (finish(entry, task.doneAction, result)) return
            }
        } finally {
            if (!entry.completed) release(entry)
        }
    }

    // The checkpoint: gives the place up to a higher priority and waits until it is back, then marks [step] as the
    // running one. False if the task was dropped.
    private fun awaitPlace(entry: Entry, step: Step?): Boolean {
        var paused = false
        lock.withLock {
            entry.next = step
            if (!entry.dropped && active === entry && higherWaits(entry)) {
                entry.state = TaskState.PAUSED
                active = null
                dispatchNext()
                paused = true
            }
        }
        if (paused) changed()
        lock.withLock {
            while (active !== entry && !entry.dropped) {
                try {
                    placeChanged.await()
                } catch (_: InterruptedException) {
                    // Only a dropped task is interrupted while it waits, which the loop sees.
                }
            }
            if (entry.dropped) return false
            entry.step = step
            entry.next = null
            if (step != null) entry.begun = true
            return true
        }
    }

    // Runs one step on the thread of the task, again if it was interrupted or could not run on the user interface. A
    // result the step still has is returned although the task was dropped, so it can be freed; the next step throws.
    private fun <R> execute(entry: Entry, step: Step, work: () -> R): R {
        while (true) {
            if (!awaitPlace(entry, step)) throw TaskDropped()
            changed()
            val outcome: Result<R>? = if (step.ui) {
                var applied: Result<R>? = null
                onUi(entry) { applied = runCatching(work) }
                applied
            } else {
                runCatching(work)
            }
            var again = false
            var dropped = false
            lock.withLock {
                entry.step = null
                again = outcome == null || entry.restart
                if (entry.restart) {
                    // The same step runs again; its interrupt is used up.
                    entry.restart = false
                    Thread.interrupted()
                }
                if (entry.cancelRequested) drop(entry)
                dropped = entry.dropped
            }
            if (dropped && (again || outcome?.isSuccess != true)) throw TaskDropped()
            if (!again) return checkNotNull(outcome).getOrThrow()
        }
    }

    // Ends the task and reports it on the UI thread; false if that has to wait for a higher priority or the task was
    // dropped. A task without anything to report ends on its own thread.
    private fun <T> finish(entry: Entry, done: ((Result<T>) -> Unit)?, result: Result<T>): Boolean {
        if (done == null) return complete(entry) {}
        val answer = CompletableFuture<Boolean>()
        uiDispatcher {
            var reported = false
            try {
                reported = complete(entry) { done(result) }
            } catch (e: Throwable) {
                reported = true
                throw e
            } finally {
                answer.complete(reported)
            }
        }
        return await(entry, answer)
    }

    // Takes the finished task out, then runs [report]; observers see the task gone before its result is handled.
    private fun complete(entry: Entry, report: () -> Unit): Boolean {
        lock.withLock {
            if (entry.dropped || active !== entry || higherWaits(entry)) return false
            entry.completed = true
            entries.remove(entry)
            active = null
        }
        try {
            changed()
            report()
        } finally {
            lock.withLock { dispatchNext() }
            changed()
        }
        return true
    }

    // Runs [action] on the UI thread and waits for it; false if it did not run.
    private fun onUi(entry: Entry, action: () -> Unit): Boolean {
        val answer = CompletableFuture<Boolean>()
        uiDispatcher {
            if (lock.withLock { entry.dropped || active !== entry || higherWaits(entry) }) {
                answer.complete(false)
            } else {
                try {
                    action()
                    answer.complete(true)
                } catch (e: Throwable) {
                    answer.completeExceptionally(e)
                }
            }
        }
        return await(entry, answer)
    }

    private fun await(entry: Entry, answer: CompletableFuture<Boolean>): Boolean {
        while (true) {
            try {
                return answer.get()
            } catch (e: ExecutionException) {
                throw e.cause ?: e
            } catch (_: InterruptedException) {
                if (lock.withLock { entry.dropped }) return false
            }
        }
    }

    // Ends a task that did not finish: frees the place and what the steps produced.
    private fun release(entry: Entry) {
        lock.withLock {
            entries.remove(entry)
            if (active === entry) active = null
            dispatchNext()
        }
        // What is freed may use interruptible calls.
        Thread.interrupted()
        entry.discardActions.forEach { runCatching(it) }
        changed()
    }

    // What the function of the task [entry] runs its steps with; only its thread calls it.
    private inner class Steps(private val entry: Entry) : StepRunner {
        override fun <R> run(step: Step, work: () -> R): R = execute(entry, step, work)

        override fun onDiscard(action: () -> Unit) {
            entry.discardActions += action
        }
    }

    // Leaves the function of a dropped task. It is no Exception, so a `catch` of exceptions does not hold it.
    private class TaskDropped : Throwable()

    // The state of one task; guarded by the lock, except for the discard actions of its own thread.
    private class Entry(val id: Long, val task: AsyncTask<*>) {
        var state = TaskState.WAITING
        var thread: Thread? = null

        // The running step, and the one a task waits with at a checkpoint.
        var step: Step? = null
        var next: Step? = null

        // Whether the function has reached a step or its end.
        var begun = false
        var dropped = false
        var cancelRequested = false
        var restart = false
        var completed = false
        val discardActions = ArrayList<() -> Unit>()

        // The running or next step decides; before the first one the task does. Between two steps nothing is accepted.
        val cancellable: Boolean
            get() = when {
                task.priority == TaskPriority.HIGH || cancelRequested -> false
                else -> (step ?: next)?.cancellable ?: (!begun && task.cancellable)
            }
    }
}
