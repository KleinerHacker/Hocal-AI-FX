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

/** The priority of an [AsyncTask], the highest first. */
enum class TaskPriority {
    /** Starts at once and is never queued; only one exists at a time. */
    HIGH,

    /** Started by the user, queued in the order of the starts. */
    MEDIUM,

    /** Started by the application itself, behind every [MEDIUM] task. */
    LOW,
}

/** Marks what a task runs in, so a step cannot start another step. */
@DslMarker
annotation class AsyncTaskDsl

/**
 * An action that runs in the background, described as a function that runs from top to bottom on a thread of its own;
 * it does nothing until an [AsyncScheduler] runs it. It is built with [asyncTask] and run once.
 *
 * The calls of the steps are the checkpoints: only there a task is paused for a higher priority or left because it was
 * cancelled. The function knows nothing of that. What it does between two steps runs without a checkpoint, so only
 * cheap code belongs there.
 *
 * @param T what the function returns, handed to [asyncDone].
 */
class AsyncTask<T> internal constructor(
    /** What kind of action this is, for instance `save`; a user interface names it by this. */
    val kind: String,
    /** The priority the task runs with. */
    val priority: TaskPriority,
    /** What the action works on, for instance the name of a picture; may be empty. */
    val subject: String,
    /** The name the user knows the action by; empty if its [kind] names it well enough. */
    val name: String,
    /** `true` if the user interface must not be used while the task runs. */
    val blocking: Boolean,
    /** Anything the caller finds its tasks by again. */
    val tag: Any?,
    /** Whether the user may cancel the task while it waits; also what its steps allow unless they say otherwise. */
    val cancellable: Boolean,
    /** Whether a user interface lists the task; a task of [TaskPriority.HIGH] is always listed. */
    val visible: Boolean,
    internal val body: AsyncScope.() -> T,
    internal val doneAction: ((Result<T>) -> Unit)?,
) {
    /**
     * The same task with [action] for its end. It is called on the thread of the user interface, with what the function
     * returned or the error it failed with. Like a UI step it waits while a higher priority runs. It is not called if
     * the task was cancelled, discarded or aborted.
     */
    fun asyncDone(action: (Result<T>) -> Unit): AsyncTask<T> =
        AsyncTask(kind, priority, subject, name, blocking, tag, cancellable, visible, body, action)
}

// One step as the scheduler sees it.
internal class Step(
    val ui: Boolean,
    val cancellable: Boolean,
    val pausable: Boolean,
    val onInterrupt: (() -> Unit)?,
)

// What the scheduler offers to the function of a running task.
internal interface StepRunner {
    fun <R> run(step: Step, work: () -> R): R

    fun onDiscard(action: () -> Unit)
}

/** What a step runs in; it offers nothing, so no step is started from inside a step. */
@AsyncTaskDsl
class AsyncStepScope internal constructor()

/**
 * What the function of a task runs in. Every step runs at once and gives its result back; before it starts, the task
 * gives the place to a higher priority if one waits. A task that was dropped leaves the function there by an internal
 * throwable, so `finally` blocks run. A function that catches it gets it again at the next step, and nothing it returns
 * is used.
 */
@AsyncTaskDsl
class AsyncScope internal constructor(private val runner: StepRunner, private val cancellableByDefault: Boolean) {
    private val scope = AsyncStepScope()

    /**
     * A step on the thread of the task.
     *
     * @param cancellable whether the user may cancel the task before or during this step.
     * @param pausable `false` if the step must not stay unfinished while a higher priority runs, for instance because
     * the work goes on elsewhere; it is interrupted then and runs again from its start afterwards.
     * @param onInterrupt called on another thread when the step is interrupted, to stop what a thread interrupt does
     * not reach.
     * @param work the work of the step.
     * @return what [work] returned.
     */
    fun <R> asyncStep(
        cancellable: Boolean = cancellableByDefault,
        pausable: Boolean = true,
        onInterrupt: (() -> Unit)? = null,
        work: AsyncStepScope.() -> R,
    ): R = runner.run(Step(false, cancellable, pausable, onInterrupt)) { scope.work() }

    /**
     * A step on the thread of the user interface, run only while no higher priority runs or waits.
     *
     * @param cancellable whether the user may cancel the task before this step.
     * @param work the work of the step.
     * @return what [work] returned.
     */
    fun <R> asyncUiStep(cancellable: Boolean = cancellableByDefault, work: AsyncStepScope.() -> R): R =
        runner.run(Step(true, cancellable, true, null)) { scope.work() }

    /**
     * One step per element of [items], with a checkpoint between them.
     *
     * @param items the elements.
     * @param cancellable whether the user may cancel the task before or during these steps.
     * @param pausable see [asyncStep].
     * @param work the work on one element.
     */
    fun <E> asyncForEach(
        items: Iterable<E>,
        cancellable: Boolean = cancellableByDefault,
        pausable: Boolean = true,
        work: AsyncStepScope.(E) -> Unit,
    ) {
        items.toList().forEach { item -> asyncStep(cancellable, pausable) { work(item) } }
    }

    /**
     * Frees what the task has produced if it ends without its [AsyncTask.asyncDone], because it was cancelled, discarded
     * or aborted. It is needed for what outlives the function; anything else is freed by `finally`. It is called once,
     * after the function has ended, on any thread.
     *
     * @param action frees it.
     */
    fun onDiscard(action: () -> Unit) = runner.onDiscard(action)
}

/**
 * Describes an asynchronous action; [AsyncScheduler.submit] runs it.
 *
 * @param kind see [AsyncTask.kind].
 * @param priority see [AsyncTask.priority].
 * @param subject see [AsyncTask.subject].
 * @param name see [AsyncTask.name].
 * @param blocking see [AsyncTask.blocking].
 * @param tag see [AsyncTask.tag].
 * @param cancellable see [AsyncTask.cancellable]; a task of [TaskPriority.HIGH] is never cancellable.
 * @param visible see [AsyncTask.visible]; `false` hides a task of a lower priority from the user, nothing else changes.
 * @param body what the task does.
 */
fun <T> asyncTask(
    kind: String,
    priority: TaskPriority,
    subject: String = "",
    name: String = "",
    blocking: Boolean = false,
    tag: Any? = null,
    cancellable: Boolean = true,
    visible: Boolean = true,
    body: AsyncScope.() -> T,
): AsyncTask<T> = AsyncTask(kind, priority, subject, name, blocking, tag, cancellable, visible, body, null)
