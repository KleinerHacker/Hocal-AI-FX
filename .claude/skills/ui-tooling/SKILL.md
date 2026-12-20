---
name: ui-tooling
description: The small helpers of app/ui for recurring Java FX plumbing - ReentryGuard against the echo of two states that follow each other, runOnFxThread to reach the FX thread. Load before a listener, binding or flag that keeps two states in step is written or changed, and before code that has to run on the FX thread.
---

# UI Tooling

* The helpers live in the package `org.pcsoft.app.hocal.app.ui` of `app/ui`
* A recurring pattern MUST be solved with the helper, never with a hand-made copy of it
* A hand-made copy of a pattern found while a file is changed MUST be replaced in the same change

## Echo Guard - `ReentryGuard`

* Applies to two states that follow each other: a control and a property, the selection of a tree and a view
  model property, two properties bound by listeners
  * Writing one side fires the listener of the other side, which would write the change back
* FORBIDDEN: a hand-made flag against that echo
  * `private var applying = false` together with `if (!applying)` and `try { ... } finally { ... }`
* The class `ReentryGuard` MUST be used instead
  * One guard per protected direction, created without parameters as a field
  * The code that writes to the other side runs in `guard.runGuarded { ... }`; it also returns the result of the
    action, and the guard opens again after an exception
  * A listener that would write the change back does its work in `guard.tryRun { ... }`; it is skipped while the
    guard is active, and `tryRun` returns whether the action ran
  * Guarded sections may be nested; the guard is open again when the outermost one ends
  * The guard is NOT thread safe and belongs to the FX thread
* The field is named after what it protects (`selectionGuard`, `syncGuard`), never `lock`, because a lock means
  threading
* `ProjectTreeView` (`selectionGuard`) and `ProjectTreeViewModel` (`syncGuard`) are the templates

## FX Thread - `runOnFxThread`

* Code that has to run on the FX thread, for instance a notification of a global registry, MUST use
  `runOnFxThread { ... }`
  * On the FX thread the action runs at once, from any other thread it is queued with `Platform.runLater`
* FORBIDDEN: repeating `if (Platform.isFxApplicationThread()) ... else Platform.runLater(...)`
* The rules of `fx-component-lifecycle` for registrations stay as they are; `runOnFxThread` is only the way to the thread

## New helper

* A pattern that appears a second time in `app/ui` becomes a helper in this package, with its own test, and is
  added to this skill in the same change
