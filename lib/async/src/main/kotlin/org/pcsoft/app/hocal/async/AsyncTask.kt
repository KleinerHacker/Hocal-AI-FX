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
    LOW,

    /** Started by the application itself, behind every [LOW] task. */
    VERY_LOW,
}

/** Marks the builder of a task, so a step cannot be declared inside of another step. */
@DslMarker
annotation class AsyncTaskDsl

/**
 * An action that runs in the background, described as a sequence of steps; it does nothing until an [AsyncScheduler]
 * runs it. It is built with [asyncTask] and run once.
 *
 * The borders between two steps are the checkpoints: only there a task is paused for a higher priority or cancelled.
 * The steps know nothing of that.
 */
class AsyncTask internal constructor(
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
    internal val nodes: List<Node>,
    internal val discardActions: List<() -> Unit>,
    internal val doneAction: ((Throwable?) -> Unit)?,
) {
    internal class Step(
        val ui: Boolean,
        val cancellable: Boolean,
        val pausable: Boolean,
        val onInterrupt: (() -> Unit)?,
        val work: () -> Unit,
    )

    internal sealed interface Node {
        val cancellable: Boolean

        class Single(val step: Step) : Node {
            override val cancellable: Boolean get() = step.cancellable
        }

        // Becomes one step per element, asked for when the task gets there.
        class Each(override val cancellable: Boolean, val expand: () -> List<Step>) : Node
    }
}

/** What a step runs in; it offers nothing, so nothing of the builder is called from inside a step. */
@AsyncTaskDsl
class AsyncStepScope internal constructor()

/** Collects the steps of an [AsyncTask]; its methods only declare, nothing runs while the task is built. */
@AsyncTaskDsl
class AsyncTaskBuilder internal constructor() {
    private val nodes = ArrayList<AsyncTask.Node>()
    private val discardActions = ArrayList<() -> Unit>()
    private var doneAction: ((Throwable?) -> Unit)? = null
    private val scope = AsyncStepScope()

    /**
     * A step on a thread of the background.
     *
     * @param cancellable whether the user may cancel the task before or during this step.
     * @param pausable `false` if the step must not stay unfinished while a higher priority runs, for instance because
     * the work goes on elsewhere; it is interrupted then and runs again from its start afterwards.
     * @param onInterrupt called on another thread when the step is interrupted, to stop what a thread interrupt does
     * not reach.
     * @param work the work of the step.
     */
    fun asyncStep(
        cancellable: Boolean = false,
        pausable: Boolean = true,
        onInterrupt: (() -> Unit)? = null,
        work: AsyncStepScope.() -> Unit,
    ) {
        nodes += AsyncTask.Node.Single(AsyncTask.Step(false, cancellable, pausable, onInterrupt) { scope.work() })
    }

    /**
     * A step on the thread of the user interface, run only while no higher priority runs or waits.
     *
     * @param cancellable whether the user may cancel the task before this step.
     * @param work the work of the step.
     */
    fun asyncUiStep(cancellable: Boolean = false, work: AsyncStepScope.() -> Unit) {
        nodes += AsyncTask.Node.Single(AsyncTask.Step(true, cancellable, true, null) { scope.work() })
    }

    /**
     * One step per element of [items], with a checkpoint between them.
     *
     * @param items the elements; asked for when the task gets there, so an earlier step may produce them.
     * @param cancellable whether the user may cancel the task before or during these steps.
     * @param pausable see [asyncStep].
     * @param work the work on one element.
     */
    fun <T> asyncForEach(
        items: () -> Iterable<T>,
        cancellable: Boolean = false,
        pausable: Boolean = true,
        work: AsyncStepScope.(T) -> Unit,
    ) {
        nodes += AsyncTask.Node.Each(cancellable) {
            items().map { item -> AsyncTask.Step(false, cancellable, pausable, null) { scope.work(item) } }
        }
    }

    /**
     * Called if the task ends without its [asyncDone], because it was cancelled, discarded or aborted, to free what the
     * steps have produced. It runs once, after the last step has ended, on any thread.
     */
    fun onDiscard(action: () -> Unit) {
        discardActions += action
    }

    /**
     * Called on the thread of the user interface when the task has ended, with the error of the step that failed or
     * `null` after a success. Like a UI step it waits while a higher priority runs.
     */
    fun asyncDone(action: (Throwable?) -> Unit) {
        doneAction = action
    }

    internal fun build(
        kind: String,
        priority: TaskPriority,
        subject: String,
        name: String,
        blocking: Boolean,
        tag: Any?,
    ): AsyncTask = AsyncTask(kind, priority, subject, name, blocking, tag, nodes.toList(), discardActions.toList(), doneAction)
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
 * @param build declares the steps.
 */
fun asyncTask(
    kind: String,
    priority: TaskPriority,
    subject: String = "",
    name: String = "",
    blocking: Boolean = false,
    tag: Any? = null,
    build: AsyncTaskBuilder.() -> Unit,
): AsyncTask = AsyncTaskBuilder().apply(build).build(kind, priority, subject, name, blocking, tag)
