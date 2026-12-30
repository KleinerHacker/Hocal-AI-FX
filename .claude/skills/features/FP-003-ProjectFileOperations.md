# Feature Plan: Project File Operations (Completed)

## Objective

The `ProjectManager` works with real project files and the main window uses them: projects are opened and saved as
`*.hai` files, plain or protected by a password; unsaved changes are tracked and asked about before they would be
lost; the gallery shows the real pictures of image media; image files are imported as media; selected media are
deleted and exported. Every operation that takes time (save, load, import, export) runs in the background, shown in
the status bar or behind a blocking pop-up, and blocks exactly the entries that would clash with it.

## Implementation

### Modules and packages

* `lib/model` (`hocal-model`)
    * the storage of FP-001 is used as it is; `storage.internal` stays reachable for `hocal-fx-model` only
    * `EncryptedTempMediaStore` is safe for reading while it is written (`ConcurrentHashMap`, volatile `closed`; the
      record cipher builds a new `Cipher` per call), because an export or a save reads while an import writes
* `lib/fx-model` (`hocal-fx-model`), package `org.pcsoft.app.hocal.fx.model`
    * `ProjectManager` - the one singleton that owns the project, the held file, the password of the held file, the
      media store and the running operations (details below)
    * `ExportItem` (medium and target file), `ExportFailure` (name and cause), `ImportResult`, `ImportFailure` with
      `ImportFailureReason` (`NOT_AN_IMAGE`, `TOO_LARGE`, `UNREADABLE`), `OperationInProgressException`
* `app/ui` (`hocal-ui`)
    * `ui.window` - `MainWindow`, `MainWindowView` (all actions), `MainWindowViewModel` (bindings of the entries),
      `MediaExport` (plans an export: file names, collisions)
    * `ui.component` - `ProjectStatusBar` (indicators and popup), `Gallery`, `GalleryItem` (selection, context menu,
      tile design), `MediaPreview` (real picture, `PreviewFit`)
    * `ui.dialog` - password prompt and password choice, export collision dialog, busy pop-up `BusyDialog`;
      `HocalDialog` (the registry of all dialogs, alerts and file choosers)
    * source set `demo`: a demo per dialog and component; `runDemo<Name>` tasks

### ProjectManager

* Every call belongs to the FX thread (`threadCheck`); background threads never call it, they hop to the FX thread
  through `fxDispatcher` (`Platform.runLater`, replaced by tests)
* `load(file, password, onResult)`, `save(onResult)`, `save(file, password, onResult)`, `import(target, files,
  onResult)` and `export(items, onResult)` return at once and report on the FX thread; the read-only properties
  `loading`, `saving`, `importing`, `exporting`, `busy` and the flag `isBusy` tell what runs. The state is reset in
  `finally` before the result is handed over; a password is wiped after the background task
* The lock matrix of the skill `ui-async` is the guard: save and import (changing) refuse every start of `load`,
  `save`, `import`; a running load refuses everything; `export` refuses itself and a running load; `reset`, `delete`
  and `load` refuse while anything runs; a refused start throws `OperationInProgressException`, changes nothing
* Load reads on the thread "hocal-load", builds a new store and project, and replaces store, project, file, flag
  and remembered password in ONE step on the FX thread; a failure leaves the previous project untouched
* Save has two steps: the thread "hocal-save" (daemon, interruptible) writes the whole project into a temporary file
  beside the target (`ProjectFileWriter.prepare`); the thread "hocal-save-commit" (NON-daemon, never interrupted,
  not known to `abort()`) moves it atomically over the target (`PreparedProjectFile.commit`), so an abort stops a save
  while it writes and cannot cut it off while it replaces the file, and the JVM waits for the replacing
* Import has two phases: the reading, checking and storing of the content on the thread "hocal-import", then the
  names and the media on the FX thread in one step, which also marks the project modified
* Export snapshots its jobs on the FX thread; the thread "hocal-export" copies each medium, asking the FX thread for
  the content of every medium; a failed medium is reported without stopping the others, a half written target is
  removed, a medium without content leaves an existing file untouched; export never marks the project modified
* `abort()` interrupts every worker and drops the results of aborted operations; the user interface uses it for
  "Exit now"
* `requiresPassword(file)` is a cheap synchronous check of the plain header; `resolveContent(entry)` returns the
  decrypted content as an `InputStream` and never a path; `markModified()` is public; `hasUnsavedChanges` is cleared by
  a successful load, save and reset; the held password is remembered as a `CharArray` copy, so `save()` of an
  encrypted file encrypts again without asking
* The name of a project is the name of its file without the extension; `ProjectInfo` has no name of its own

### Main window

* "New", "Open", "Save", "Save As", "Import", "Export", "Delete" and "Exit" in menu and toolbar (and "Export" and
  "Delete" in the context menu of the tiles), all declared in the FXML; the flows live in `MainWindowView` and call
  `HocalDialog` with the window as parent
* The entries are disabled by bindings of `MainWindowViewModel`: "Save" without unsaved changes or while save, import
  or load runs; "Save As" and "Import" while save, import or load runs; "New", "Open" and "Delete" additionally
  while an export runs; "Export" without a selection or while an export runs
* "Open" asks for a `*.hai` file, asks for the password when the header says so, shows the pop-up `BusyDialog`
  (undecorated, modal to the window, no buttons, ESC and close requests consumed) while the file loads, and shows the
  error alert on failure
* "Save As" asks for a file and whether a password protects it; a name without `.hai` gets the extension
* The question about unsaved changes (Yes, No, Cancel) comes before "New", "Open" and every close request; "Yes"
  continues only after the save has succeeded; "Exit" fires the close request, so the close button, Alt+F4 and "Exit"
  share one path
* A close request while an operation runs asks "Wait and exit" (a modal pop-up until nothing runs any more, then the
  normal close; no close behind an operation that ended with an error), "Exit now" (`abort()`, close at once, without
  the unsaved-changes question) or "Cancel"
* "Import" chooses image files (suffixes of `ImageIO.getReaderFileSuffixes()`); a name is the file name without its
  last extension, a taken name gets ` (2)`, ` (3)`; failed files are listed in one error alert
* "Export" asks for a file (one medium) or a folder (several); a name collision in the folder is asked once for all:
  rename (default), overwrite, skip, cancel; `MediaExport` plans the items, `ProjectManager.export` copies
* "Delete" (synchronous, blocked while an operation runs) asks first (Cancel is the default) and removes the media
  and the content of all their versions; the project is modified afterwards
* The status bar shows an endless indicator with the name of the first running operation (saving, importing,
  exporting) and `+n` for the others; a click opens a popup (`PopOver`) listing all running operations, which closes
  with the last one
* The gallery selects with click, Ctrl+click, Shift+click and click on empty space; the ribbon group "Selection" has "Select
  All" (Ctrl+A) and "Select None"; the title and the project tree show an asterisk behind the
  name while there are unsaved changes

### Media preview and gallery tiles

* `ImageMediaPreviewProvider` decodes the real picture of the current version with `ImageIO` (through a memory based
  stream, converted to a `WritableImage` without `javafx.swing`); content that cannot be decoded shows the fallback
  icon; a version without stored content keeps the image icon
* The tiles look alike: `PreviewFit.COVER` (default) fills the tile and cuts in the middle, `CONTAIN` is the former
  fitting; the name lies in white on half transparent black; each tile has a shadow of 5 pixels, a gap of 10 pixels and
  grows to 1.25 times under the mouse (drawn above its neighbours inside the gallery)

## Decisions

* The media store is created when first needed and released when the project is replaced; nothing of a closed project
  stays reachable without its key; no medium content is ever on disk in the clear except by an export to a place the
  user chose
* `ProjectManager` keeps the password of the held file in memory (decided by the user), so "Save" needs no question
* The flows are in the view, not in the view model, and call `HocalDialog` directly (decided by the user)
* `markModified()` is public, because the tests of `app/ui` cannot reach an internal member of another module
* A failed file of an import never stops the others; the check of the content is a format check of the image reader
* The error alert, the unsaved-changes question and the delete question are plain `Alert`s of `HocalDialog`; only the
  password dialogs, the export collision dialog and the busy pop-up have a class and an FXML of their own
* The busy pop-up is an `Alert`-based dialog, not a stage; the close question answers with `CloseBusyChoice`
* A close request during an operation asks (user decision), instead of being held back as first planned
* `ProjectManager.export` copies; `MediaExport` only plans, so the choosers of the system, which a test cannot
  operate, stay in the view
* Test support: `fxDispatcher` and `threadCheck` are replaced in the tests of the library; the tests of `app/ui` use
  `ProjectManagerSupport` to run an operation to its end

## Known limits

* No progress value, no progress dialog and no cancelling of a single operation; "Exit now" aborts all of them
* The `PasswordField` offers a `String`, which cannot be wiped; the dialogs copy it into a `CharArray` at once
* `MediaPreview` decodes a picture again on every bind, without a cache; gallery and history show the stored
  thumbnails of FP-006 instead
* The dialogs of the system (file and folder choosers) cannot be operated by a test, so the flows of the view are
  covered by the tests of the manager, the planning and the state of the entries; the pop-up of "Wait and exit" and an
  error during that wait are not covered by a test
* A kill of the process or a shutdown of the system is not covered by the unsaved-changes question
* The look of the dialogs (light and dark scheme) has to be checked by the user in the demos

## Completion criteria

* [x] `ProjectManager` loads and saves `.hai` files, plain or password protected, and holds the current file as a
  nullable state, cleared by `reset()`
* [x] "Open", "Save" and "Save As" work from menu and toolbar with a `*.hai` file chooser; a password is asked only
  when a file needs one; a failure shows an error message and leaves the previous project in place
* [x] The project tracks unsaved changes; "New", "Open" and closing the window ask exactly when there are some
* [x] Every image medium shows its real picture in the gallery tile and in the media preview, falling back to the
  icon when it cannot be decoded
* [x] Several image files can be imported together into the selected container, each becoming a medium with an
  `original` history entry, and marking the project modified
* [x] The gallery selects one or several media; exporting one writes it to a file, several into a folder, with one
  question for name collisions; selected media can be deleted after a question
* [x] No medium content is ever held on disk in the clear
* [x] "Open" reads in the background behind a frameless modal pop-up; a failed load keeps the previous project
* [x] "Save", "Save As", "Import" and "Export" run in the background; the status bar shows each running operation,
  counts several and lists them in a popup; the entries follow the lock matrix; a forbidden start in code throws
* [x] A close request during an operation asks whether to wait, to exit now or to cancel
* [x] `build` passes with the tests of all affected modules; README, MkDocs, KDoc and the CHANGELOG are up to date
