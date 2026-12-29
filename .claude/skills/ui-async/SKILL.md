---
name: ui-async
description: Rules for operations of the Java FX UI that run in the background - which running operation blocks which other entry, how the state is held, shown and bound, and how the result gets back. Load before an operation is moved to a background thread, before an entry, menu item or button is disabled because something runs, and before a guard against a second start is written.
---

# UI Async

## Classification

* EVERY operation that runs in the background MUST be classified once, before it is written
  * CHANGING - it changes the content of the project or writes the project file (import, save, load)
  * NON-CHANGING - it only reads the project and writes somewhere else (export)
* A synchronous operation that replaces the project (New) or removes media from it (Delete) takes part in the rules like a
  changing one, as the one that is blocked; it never runs at the same time as anything, because it is synchronous
* The classification is part of the plan of the operation and of the KDoc of its start method

## Locking

* The lock follows the classification, NEVER "everything is blocked while something runs"
* Every operation blocks its own second start
* A CHANGING operation blocks every other CHANGING operation, and nothing that is NON-CHANGING
* A NON-CHANGING operation blocks only itself
  * Exception: a CHANGING operation that REPLACES or RELEASES what it reads is blocked while it runs; the project
    replaced by New or Open, and the media removed by Delete, take the media store content of the export with them
  * A CHANGING operation that only ADDS to what the other reads (import) is not blocked
* An operation that cannot share the window with anything else (load) does not use this matrix: it blocks the whole
  window with a modal pop-up and needs no state per entry
* This is a pessimistic lock, decided BEFORE the start: nothing is started that would clash, a clash is never found
  and repaired afterwards, so there is no version check and no retry
* The matrix of the application, to be extended with every new operation
  * Save and Save As (changing): blocked by save, import, load; blocks New, Open, Save, Save As, Import
  * Import (changing): blocked by save, import, load; blocks New, Open, Save, Save As, Import and dropping files from
    outside onto the tree or the gallery
  * Export (non-changing): blocked by export; blocks Export, New and Open
  * Dragging out (non-changing, synchronous): blocked by nothing; also offered while moving is locked
  * Copying to the clipboard of the system (non-changing, synchronous): blocked by nothing
  * Pasting from the clipboard of the system (changing): it is an import, with the locks of it
  * Move of folders or media (changing): blocked by save, import, load and move; blocks New, Open, Save, Save As,
    Import, Export, Delete and every dragging, and blocks the whole window with a modal pop-up; a move that removes
    content (replace) is blocked by export as well
  * Paste of copied media (changing): locked, shown and blocked like Move, sharing its state `moving`; it replaces
    content only on "replace"
  * Delete (changing, synchronous): blocked by save, import, load and export; blocks nothing, it is over at once
  * Export is NOT blocked by save or import, and neither of them is blocked by an export
  * New folder, Rename folder, Rename medium, Paste of a copied folder (changing, synchronous): blocked by save, import, load; block nothing
  * Delete folder: locked like Delete
  * Editing an image in the editor window (changing, synchronous): blocked by save, import, load and move; blocks
    nothing, it is over at once
  * Cut and Copy of a folder or of media and the folder properties only read or remember and are never blocked
  * Creation of missing thumbnails (non-changing, started by the `ProjectManager` itself): blocked by nothing and
    blocks nothing, it does not count for `busy`; what it reads may be replaced or removed while it runs, its result is
    dropped then

## State

* The running state of every operation is a read-only property of the object that owns the operation, named after
  the operation in the progressive form (`saving`, `importing`, `exporting`, `loading`, `moving`)
  * It is changed on the FX thread only, kept read-only from outside through a `ReadOnly...Wrapper`
  * It is reset on EVERY end of the operation - success, error, exception - in a `finally`
* What a view disables is a BINDING over these properties, never a flag a listener writes (`ui-styling`)
  * One binding per kind of lock, for instance "a changing operation runs" and "a replacing entry is blocked"; buttons
    of the same action (ribbon, caption bar, backstage) bind to the same one
* The owner also refuses a start the matrix forbids, with a dedicated exception
  * The user interface already prevents it; the exception is the second line of defence and means a programming error
  * One exception type for every refusal, never a boolean result that is silently ignored

## Work and result

* The background part only PREPARES - it reads, checks, copies, writes outside of the project
* The project and every FX model are changed in ONE step on the FX thread when the background part has ended
  successfully; a half-changed project is never visible
* A background thread MUST NOT call the owner of the FX models directly; it moves the call to the FX thread with
  `runOnFxThread` and waits for the answer (`fx-model`, "Thread")
* The result, success or error, arrives on the FX thread; a view shows an error through the existing error alert, there
  is no second path
* A secret of the operation (a password) is wiped after the background task has ended, not when the call returns
* A failure of one part of an operation made of several parts (one file of many) does not stop the others; the
  failures are reported together at the end

## Display

* A running operation shows an endless progress indicator with a text in the status bar of the main window
  * Several operations at the same time: the bar names the first (order saving, importing, exporting) and counts the
    others like IntelliJ does (`+1`); a click opens a popup (`PopOver`) that lists ALL running operations, one row each
    with its indicator, and the popup closes with the last operation
  * A new operation adds its row to the popup in the FXML and its property to the status bar; the order of the rows is
    the order of naming
* Exception: the creation of missing thumbnails has NO row in the status bar and is neither asked about nor waited for
  at closing; its state is the list `entriesWithPendingThumbnail` of the `ProjectManager`, shown at the entry itself
* The status bar is a component bound from outside, it gets one property per operation like its other values
* No progress value, no progress dialog and no cancelling, unless a plan asks for it explicitly
* A close request of the user while ANY operation (save, import, export, load) runs is never ignored and never carried
  out blindly: the user is asked what happens
  * "Wait and exit": a modal pop-up blocks the window until no operation runs any more, then the normal close follows
    (with the question about unsaved changes); it does NOT follow behind an operation that ended with an error, because
    its error is what the user has to read
  * "Exit now": every operation is aborted (threads interrupted, results never applied) and the window closes; a save
    is split in two steps for that: writing the temporary file runs on a daemon thread and stops at once, replacing the
    project file by it runs on a thread that is NOT a daemon thread and is never interrupted, so a project file is
    never cut off while it is replaced; every other background thread is a daemon thread
  * "Cancel": nothing happens, the operations run on
* A close that the operation itself continues (the question "save changes?" answered with "Yes") is not a close request
  and is let through; the window closes itself after the save has ended, it never closes on the request itself

## Testing

* EVERY cell of the matrix MUST be proven: the blocked entry is disabled in EVERY place it is offered (ribbon, caption bar, backstage), the allowed one stays
  enabled, and the owner throws the exception for a forbidden start in code
* The start returns at once, the property is true meanwhile and false afterwards, also after a failure
* Two operations that are allowed at the same time (export and save) MUST be run together once, to prove that
  they do not disturb each other
* A test of a background operation waits for its end through the property or the result, NEVER with a fixed sleep
