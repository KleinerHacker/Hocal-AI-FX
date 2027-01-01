---
name: ui-async
description: Rules for operations of the Java FX UI that run in the background - which running operation blocks which other entry, how the state is held, shown and bound, and how the result gets back. Load before an operation is moved to a background thread, before an entry, menu item or button is disabled because something runs, and before a guard against a second start is written.
---

# UI Async

## One Action At A Time

* Every background action runs as an `AsyncTask` of `lib/async`, submitted through `AsyncTasks` of `lib/fx-model`
  * FORBIDDEN: a thread, an executor or a coroutine of one's own for an action of the application
  * The one exception is the startup behind the splash screen (`startup` skill), and the thread of a save that replaces
    the project file
  * The playback of a video is no action: the player and its server of `lib/video` run threads of their own, no
    `AsyncTask`; whoever opens a player closes it, and it starts only while its component is on screen
  * The threads of the content server of `lib/video` are no action of the application: they only hand content to FFmpeg
* Never two tasks work at the same time; the priority decides which one goes first
  * `HIGH` - an operation the user started that must happen at once: load, save, import, export, move, paste of media;
    it never waits, and a second one is refused
  * `MEDIUM` - an edit the user asked for (filter, crop, later AI actions); waits in line in the order of submission
  * `LOW` - what starts by itself (thumbnails, cleanup); behind everything else
* A higher priority pauses a lower task at its next checkpoint; the lower one goes on afterwards
* The priority of a new action is part of its plan and of the KDoc of its start method

## Writing A Task

* A task is a function that runs from top to bottom: `asyncTask(kind, priority, ...) { ... }.asyncDone { result -> }`
  * Its steps run at once and give their result back: `asyncStep` (thread of the task), `asyncUiStep` (FX thread),
    `asyncForEach` (one checkpoint per item)
  * `asyncDone` gets what the function returned or its error
  * FORBIDDEN: a `var` that only carries a value from one step to the next
* Every call of a step is a checkpoint; the business logic never pauses or checks anything itself
  * Long work is cut into steps or items, so a higher priority is not kept waiting
  * Between steps stands cheap code only (branches, small allocations): it is neither paused nor cancelled
* A dropped task leaves the function at the next checkpoint; `try`/`finally` frees what a step holds
  * `onDiscard` only for what outlives the function, a result `asyncDone` may never get
* `cancellable` (default `true`): the user may cancel while the task waits or while this step runs or is next
  * The value of the task is the default of its steps; `cancellable = false` for what the application starts itself
  * The step that applies the result is `cancellable = false`; a `HIGH` task is never cancellable
* `pausable` (default `true`): `false` for a step that is interrupted and repeated instead of running to its end
* `visible` (default `true`): `false` hides a `MEDIUM` or `LOW` task from the user (thumbnails, cleanup); it is
  only left out of the display, locking and questions at closing stay the same
* `kind` names the action for the user interface (`TaskKinds`), `subject` what it works on, `name` what the user calls it
* `blocking = true` if the action rebuilds what is shown (load, move, paste): the main window shows the pop-up by itself
  * FORBIDDEN: a `showBusy` call of its own for an action
* `tag` is the id of the medium the task works on: the task is dropped when that medium leaves the project
* The preview of a video is a `LOW` task that is not pausable: it is interrupted and run again if a higher priority
  comes, and ended with its medium or project
  * A medium is found by its id when the step runs (`ProjectManager.findMedium`), never by a kept model
* A new or loaded project drops every task below `HIGH`; a failed load drops nothing

* In `app/ui` a task is started by a controller only (`ui-architecture`), never by a view, a view model, a window or a component

## Locking

* While a `HIGH` action runs, every other entry that would start one is disabled (`operationRunning`)
* Synchronous operations keep a matrix of their own, decided BEFORE the start
  * New and Open: blocked by every `HIGH` action; open edits are asked about ("Wait", "Discard", "Cancel")
  * Delete and Delete folder: blocked by every `HIGH` action, an export included, which reads the media
  * New folder, Rename folder, Rename medium, Paste of a copied folder: blocked by save, import, load and move, not by
    export
  * Cut and Copy of a folder or of media, the folder properties, dragging out and copying to the system clipboard only
    read and are never blocked
* Editing an image is never blocked by a running operation: the edit waits. Tools that work on a region are locked while
  an edit of their medium is open; tools and filters are locked while a project is loaded
* The owner refuses a start the rules forbid with `OperationInProgressException`, never with a boolean result that is
  silently ignored; the user interface already prevents it, so the exception means a programming error

## State

* The running state of every `HIGH` operation is a read-only property of the `ProjectManager`, named after the operation
  in the progressive form (`saving`, `importing`, `exporting`, `loading`, `moving`)
  * It is changed on the FX thread only, and reset on EVERY end of the operation - success, error, exception
* `AsyncTasks.tasks` lists every unfinished task with its state; it belongs to the FX thread
* What a view disables is a BINDING over these (`ui-architecture`), one per kind of lock; buttons of the same action (ribbon,
  caption bar, backstage) bind to the same one

## Work And Result

* A background step only PREPARES - it reads, checks, copies, computes, writes outside of the project
* The project and every FX model are changed in ONE `asyncUiStep` (or in `asyncDone`) after the background steps have
  ended successfully; a half-changed project is never visible
* A background thread MUST NOT call the owner of the FX models directly; it moves the call to the FX thread
  (`runOnFxThread` in `app/ui`) and waits for the answer
* The result, success or error, arrives on the FX thread; a view shows an error through the existing error alert, there
  is no second path
* A secret of the operation (a password) is wiped after the background task has ended, not when the call returns
* A failure of one part of an operation made of several parts (one file of many) does not stop the others; the
  failures are reported together at the end

## Display

* The status bar names the running `HIGH` operation that does not block the window (save, import, export) with an
  endless indicator and its text
* The button at its very right (`TaskQueueButton`) lists the visible `MEDIUM` and `LOW` tasks; a new kind of visible
  low task needs the key `component.taskQueueButton.kind.<kind>`, a medium task brings a `name`
* A blocking task shows a modal pop-up, which closes before its result or error is handled
* No progress value and no progress dialog, unless a plan asks for it explicitly
* Only `MEDIUM` tasks can be cancelled by the user
* A close request while an operation runs or an edit is open is never ignored and never carried out blindly: the user is
  asked what happens
  * "Wait and exit": a modal pop-up blocks the window until nothing is left, then the normal close follows (with the
    question about unsaved changes); it does NOT follow behind an operation or edit that ended with an error
  * "Exit now": a running operation is aborted (threads interrupted, results never applied) and the window closes; a save
    is split in two steps for that: writing the temporary file stops at once, replacing the project file by it runs on a
    thread that is NOT a daemon thread and is never interrupted; with open edits only, they are dropped and the unsaved
    changes are still asked about
  * "Cancel": nothing happens
* A close that the operation itself continues (the question "save changes?" answered with "Yes") is not a close request
  and is let through; the window closes itself after the save has ended, it never closes on the request itself

## Testing

* EVERY rule of the locking MUST be proven: the blocked entry is disabled in EVERY place it is offered (ribbon, caption
  bar, backstage), the allowed one stays enabled, and the owner throws the exception for a forbidden start in code
* The start returns at once, the property is true meanwhile and false afterwards, also after a failure
* A test holds a task open with a latch in one of its steps, or holds back the FX dispatcher of the `ProjectManager`
* A test of a background action waits for its end through the property, the task list or the result, NEVER with a fixed
  sleep
