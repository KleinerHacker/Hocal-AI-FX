# Feature Plan: Project File Operations

## 1. Objective

Give the `ProjectManager` real file operations and wire the main window to them:

* load and save a project file (`.hai`) through the `ProjectManager`, replacing the project property it already
  holds
* the `ProjectManager` remembers the currently loaded/saved file as a nullable state and clears it on "New"
* the `ProjectManager` can read and write a password-protected (encrypted) `.hai` file, with the password asked
  from the user when it is needed
* the `ProjectManager` tracks whether the held project has unsaved changes, and "New", "Open" and "Exit" ask
  before such changes would be discarded
* "Open", "Save" and "Save As" work from menu and toolbar against that state
* the gallery preview shows the real stored image of a medium instead of only an icon, through the content the
  `ProjectManager` resolves for the current history entry
* images can be imported (everything `ImageIO` can read) into the selected folder, several files at once
* the media selected in the gallery can be exported: one medium to a chosen file, several media into a chosen
  folder

## 2. Current State

* FP-001 (Project File Management) is NOT_STARTED. It defines the `.hai` file (header + ZIP), the data classes,
  the manifest reader and writer, `lib/crypto` and the storage of `lib/model` (`storage`, `storage.internal`, a ZIP reader and
  writer, a media store with a directory and a memory implementation, exported qualified to `hocal-fx-model`
  only), and the FX FX models of `lib/fx-model`. None of it exists in code yet; this feature builds on its
  result. In particular, FP-001 now fixes that the media store's directory implementation never writes
  decrypted media content to disk in the clear: every temporary file it writes is protected by a record cipher
  of `lib/crypto` under a random, in-memory-only session key, unrelated to the project's own password. FP-001
  also fixes that `Project` is the root of the tree itself - it carries `folders` and `media` directly and there
  is no root folder with an id and a name - and that the project and every folder share the sealed interface
  `ProjectContainer`, mirrored on the FX side, so "the folders and media below this point" is one type
* FP-002 (Main Window And Project Manager) is NOT_STARTED. It defines the main window (menu, toolbar, project
  tree, gallery, media preview, status bar) and a first `ProjectManager` in `lib/fx-model` that only offers
  `reset()`; "Open", "Save", "Save As", "Export" and "Import" exist as disabled menu and toolbar entries. It
  already reserves a read-only "project file state" property on the `ProjectManager` that this feature is meant
  to fill, and explicitly leaves out loading, saving, a modified flag and recent files
* The media preview of FP-002 shows only an icon per medium type; no media content is read anywhere yet
* The gallery of FP-002 has no selection; `Gallery`, `GalleryView` and `GalleryViewModel` bind only to a
  container and show one tile per medium
* No module in the repository has a dependency on a `FileChooser` or `DirectoryChooser` filter, no error dialog
  and no password dialog pattern exists yet
* No code exists in `app/ui`, `lib/model` or `lib/fx-model` beyond their `module-info.java` at the time of this
  plan; both prerequisite features start from zero

## 3. Target State

* The `ProjectManager` can load a `.hai` file into its project property and save the held project back to a
  `.hai` file, using the storage of `lib/model`
* The `ProjectManager` holds the file of the currently loaded or last saved project as a nullable property;
  `reset()` clears it, as FP-002 already anticipated
* A `.hai` file can optionally be password protected; opening one asks the user for the password only when the
  file needs one, and saving lets the user choose to protect the file with a password
* The `ProjectManager` knows whether the held project has unsaved changes; "New", "Open" and closing the window
  ask the user to save, discard or cancel when there are unsaved changes, and do nothing extra when there are
  none
* "New" clears the file state and the unsaved-changes state (as before), "Open" replaces the project and the
  file state from a chosen `.hai` file (asking for a password first when the file needs one), "Save" writes to
  the held file (or behaves like "Save As" when none is held yet), "Save As" writes to a newly chosen file,
  optionally with a newly chosen password, and adopts it as the held file; all three show an error message on
  failure and otherwise leave the project untouched
* Menu and toolbar: "Open", "Save" and "Save As" are enabled and wired; a `.hai` file filter is used by their
  file choosers; the window title follows the held file as FP-002 already defines
* Every medium of an image type shows its real current image in the gallery tile and in the media preview,
  decoded from the content the `ProjectManager` resolves for the current history entry; the icon stays for every
  other medium and for a medium whose image cannot be decoded
* "Import" lets the user pick one or more image files (every extension `ImageIO` can read) and adds each as a
  new medium with an `original` history entry into the container currently selected in the project tree; this
  marks the project as having unsaved changes
* "Export" acts on the gallery selection: one selected medium is written to a file the user chooses; several
  selected media are written into a folder the user chooses, each under its stored name and extension; this
  never changes the project and never affects the unsaved-changes state
* The gallery supports selecting one or several tiles, needed by "Export" and reported outward like the other
  components
* No media content is ever held on disk in the clear, at any point of Open, Save, Import, preview or Export; the
  media store of FP-001 takes care of that transparently, hidden behind `lib/model`'s internal boundary
* "Save" and "Save As" run asynchronously: the write runs on a background thread, the status bar shows an endless
  indicator with the text "Saving" while it runs, and every entry that changes the project (New, Open, Save,
  Save As, Import) is disabled meanwhile; the `ProjectManager` also refuses a second save or any change of the
  project while a save runs, with an exception
* "Open" runs asynchronously too: the read runs on a background thread while a frameless, modal pop-up with an
  endless indicator and the text "Loading project" blocks the whole window; the project is replaced on the FX thread
  when the read has finished, a failure shows the error alert and leaves the project untouched
* "Import" and "Export" run asynchronously too, everything in the background; the status bar shows an endless
  indicator with the text "Importing" or "Exporting" at the place of the one for saving. The rule is the one of the
  skill `ui-async`: while an import runs, everything that writes or changes the file is disabled (New, Open, Save,
  Save As, Import) and Export stays usable; a running save blocks Import the same way and leaves Export usable; a
  running export blocks itself and New and Open, which would replace the project it reads, and nothing else
* No progress dialog with a progress value for long running file operations is part of this feature; see section 9

## 4. Requirements

### Functional Requirements

* `ProjectManager`
    * `load(file)` reads a `.hai` file through the storage of `lib/model`, replaces the wrapped project and sets
      the held file to it; a read failure leaves the previous project and held file untouched
    * `save()` writes the held project to the held file; without a held file it behaves like `save(file)`
    * `save(file)` writes the held project to the given file and adopts it as the held file on success; a write
      failure leaves the held file untouched
    * `reset()` additionally clears the held file (nullable) and the unsaved-changes state, on top of its
      existing behaviour
    * the held file is exposed as a read-only property for the main window title and the enabled state of "Save"
    * `load` and `save`/`save(file)` accept an optional password; a way to ask, for a given file, whether it is
      password protected before fully reading it (built on the header FP-001 already designs to be readable
      alone)
    * an unsaved-changes flag is exposed as a read-only property; it is cleared by a successful `load`, `reset`
      and `save`/`save(file)`, and set by every operation that changes the held project afterwards (in this
      feature: import)
    * every history entry of the held project resolves to its real, decrypted content through the
      `ProjectManager`, usable by the preview and by export, whether the project is new, imported into, or
      loaded from disk; this content is never exposed as a path into a decrypted file on disk, only as readable
      content (a stream), since the media store of FP-001 keeps its own temporary files protected
    * importing one or more image files adds one medium per file, with one `original` history entry each, into a
      given container of the held project - a folder or the project root - and marks the project as having
      unsaved changes
* Main window
    * "Open" asks for a `.hai` file; if the file needs a password, the user is asked for it before the project
      is replaced; `load` is then called; "Save" calls `save`; "Save As" asks for a `.hai` file and, optionally,
      whether and with which password to protect it, then calls `save(file)`; all three are enabled now; a
      failure of any of them shows an error message to the user
    * the title keeps following the held file exactly as FP-002 defines it
    * "New", "Open" and closing the main window ask the user to save, discard or cancel when the project has
      unsaved changes; choosing to save runs the normal save path first; none of the three ask anything when
      there are no unsaved changes
    * closing the application ALWAYS goes through that question, whichever way it is started: the "Exit" menu entry
      (Alt+F4), the close button of the window, the system menu and the keyboard; the entry "Exit" fires the close
      request of the window instead of closing it directly, so there is exactly one path
    * the question is a dialog with the text that there are unsaved changes and whether they should be saved, and
      the buttons "Yes" (save, then close), "No" (close without saving) and "Cancel" (stay open, change nothing)
    * "Yes" runs the normal save path: it asks for a file first when none is held yet; the application closes only
      after the save has finished successfully; a cancelled file chooser or a failed save (error alert shown) keeps
      the window open
    * "Import" asks for one or more image files (file chooser filtered by `ImageIO.getReaderFileSuffixes()`) and
      imports them into the container currently selected in the project tree (the project root when none is
      selected)
    * "Export" is enabled when the gallery holds a selection; with one selected medium it asks for a destination
      file (pre-filled with the stored name and extension); with several selected media it asks for a destination
      folder and writes every selected medium under its stored name and extension
    * "Import" and "Export" run in the background once the choosers have been answered; the entries are blocked
      and released as the skill `ui-async` and section 9 describe, and a failure shows the error alert at the end
    * the gallery lets the user select one or more tiles; the selection is readable from outside like the
      container selection of the project tree
* Media preview
    * the image provider decodes the real image of the current history entry from the content the
      `ProjectManager` resolves, instead of showing only the image icon; a medium that cannot be decoded as an
      image falls back to the existing "content cannot be displayed" icon
    * every other medium type keeps showing its icon exactly as before; nothing about provider selection changes

### Technical Requirements

* Kotlin, Gradle and MVVM FX only; no new dependency without the approval of the user (rule `dependencies.md`)
* `ProjectManager` stays the only caller of `storage.internal` of `lib/model`, as the qualified export of FP-001
  already limits it; every new file, password, import and export operation needed by this feature is added to
  `storage.internal` (and to the public `storage` package where a plain result or error type is needed), never
  called directly from `app/ui`
* No medium content is ever written to disk in the clear by anything this feature adds; the media store of
  FP-001 protects its own temporary files under a random, in-memory session key, and `ProjectManager` never
  exposes a path into those temporary files - only decrypted content as a stream, decrypted on demand when asked
  for
* Every `ProjectManager` call stays on the FX thread, checked exactly as the `fx-model` skill prescribes; only the
  write of a save, the read of a load, the reading and storing of an import and the copying of an export run on a
  background thread, their result is handed back on the FX thread and the project is changed there in one step;
  this feature adds no progress dialog with a progress value (see section 9)
* Which running operation blocks which entry follows the skill `ui-async`; the media store of `lib/model` MUST allow
  reading (export, save) while an import writes into it
* Passwords are held as `CharArray` and wiped after use, exactly as the `lib/crypto` rule of FP-001 already
  requires; `app/ui` never logs or stores a password
* `ImageIO` and `FileChooser`/`DirectoryChooser` filters use `ImageIO.getReaderFileSuffixes()` directly; no
  suffix list is hard coded, consistent with the media preview of FP-002
* The project file chooser is filtered to `.hai`; this is the first use of that filter in the application
* The password dialog, the confirmation dialog and the error dialog are built following the `dialog` skill; this
  feature creates the first dialogs of the application, so it also sets the pattern for later ones
* Components stay bound from outside and hold no project state of their own (rule already established by
  FP-002); the gallery selection is exposed the same way the project tree already exposes its container selection
* The import target is typed as the FX counterpart of `ProjectContainer` from FP-001, the same type the project
  tree already reports as its selection; nothing here distinguishes a folder from the project root
* Every text goes through the message bundles; every translation is written by the `translator` agent
* Every new icon is drawn by the `icon-creator` agent and referenced through `HocalIcons`
* Tests follow the `testing` skill: developer tests for `ProjectManager`, TestFX tests for the wired menu,
  toolbar, dialogs, gallery selection and the real preview; `IT` tests for the main window flows (open, save,
  save as, discard confirmation, import, export)
* KDoc, README and MkDocs are checked; the CHANGELOG gets an entry, since the end user now works with real files

## 5. Architecture

### Modules and packages

* `lib/model` (`hocal-model`)
    * `org.pcsoft.app.hocal.model.storage` - the public result and error types `load`, `save`, `save(file)` and
      the password check need beyond what FP-001 already defines; the public operation to import a file into a
      `ProjectContainer`
    * `org.pcsoft.app.hocal.model.storage.internal` - the media store gains the write path used by import (store
      a new file under a new history entry) and the read path used by preview and export (resolve the content of
      a history entry); both build on the directory-based media store FP-001 already designs as the default and
      now protects with a session key, so every history entry has real, protected content available at any time,
      independent of whether the project was loaded, is new, or only holds imported media
* `lib/fx-model` (`hocal-fx-model`)
    * `org.pcsoft.app.hocal.fx.model.project` (or a new package next to it) - `ProjectManager` gains `load`,
      `save`, `save(file)` (all password-aware), a way to check whether a file needs a password, the nullable
      held-file property, the unsaved-changes property, `resolveContent(historyEntry)` and
      `import(target, files)`; `reset()` is extended to clear the held file and the unsaved-changes state
* `app/ui` (`hocal-ui`)
    * `org.pcsoft.app.hocal.app.ui.window` - `MainWindowViewModel` gains the open/save/save-as/import/export
      actions, the file choosers and the unsaved-changes confirmation around New, Open and window closing
    * a new dialog area (named and placed following the `dialog` skill) - the password entry dialog, the
      "save changes?" confirmation and the error alert, all first created by this feature
    * `org.pcsoft.app.hocal.app.ui.component` - `Gallery*` gains the selection; the image preview provider reads
      the resolved content instead of only showing its icon
    * resources: new or changed message bundle keys, the new icons needed by the dialogs (if any), no new module
      dependency

### Data flow

* Open: menu/toolbar -> view model -> file chooser (`.hai` filter) -> a header check tells whether a password is
  needed -> the password dialog when it is -> `ProjectManager.load(file[, password])` -> storage of `lib/model`
  reads the file -> a new project replaces the root property -> tree, gallery, preview and status bar follow
  through the existing bindings -> the held file, the unsaved-changes state and the title follow
* Save / Save As: view model -> (file chooser and, for Save As, the password choice) -> `ProjectManager.save()` /
  `save(file[, password])` -> storage writes the held project -> the held file, the unsaved-changes state and the
  title follow on success; the project stays untouched on failure, and an error message is shown
* Discard confirmation: "New", "Open" or the window close request (fired by "Exit", the close button, Alt+F4 alike)
  -> the view model checks the unsaved-changes property -> with unsaved changes, the confirmation dialog offers
  yes / no / cancel -> "yes" runs the Save data flow first and continues only when it has finished successfully;
  "no" continues directly; "cancel" stops the action (and, for closing, keeps the window open)
* Import: menu/toolbar -> view model -> image file chooser (multi selection) -> `ProjectManager.import(target,
  files)` -> the media store stores each file's content, protected under its own session key, and the project
  model gains one medium and one history entry per file -> the unsaved-changes state is set -> tree selection
  stays, the gallery of the target follows through its existing binding; from IP-10 on the reading and storing run
  in the background and the media join the project in one step on the FX thread, behind an indicator in the status bar
* Preview: `MediaPreviewViewModel` asks `ProjectManager.resolveContent(historyEntry)` for the bound medium's
  current entry -> the media store decrypts its protected temporary file with the session key and hands back a
  stream -> the image provider decodes it with `ImageIO` and shows the picture, or falls back to the existing
  icon on failure
* Export: gallery selection -> view model -> (file chooser for one medium, directory chooser for several) ->
  `ProjectManager.resolveContent(historyEntry)` per selected medium -> the view model writes the resolved
  content to the chosen destination(s); no project state and no unsaved-changes state changes; from IP-10 on
  `ProjectManager.export` does this in the background, behind an indicator in the status bar

## 6. Implementation Plan Overview

| ID    | Implementation Plan                      | Objective                                                                    | Dependencies |
|-------|-------------------------------------------|-------------------------------------------------------------------------------|--------------|
| IP-01 | Project Manager Load And Save (COMPLETED)  | `load`, `save`, `save(file)` (plain files), the nullable held file, `reset()` clearing it | FP-001, FP-002 |
| IP-02 | Password And Encryption Handling (COMPLETED) | Password-aware `load`/`save`, the header password check, the password dialog  | IP-01        |
| IP-03 | Open Save And Save As Wiring (COMPLETED)   | Menu, toolbar, `.hai` file chooser, password dialog and error dialog wiring    | IP-02        |
| IP-04 | Modified Flag And Unsaved Changes Confirmation (COMPLETED) | Unsaved-changes tracking, the save/discard/cancel confirmation on New, Open, Exit | IP-03    |
| IP-05 | Real Image In Gallery And Preview (COMPLETED) | `resolveContent`, the image provider reading it, the gallery tile reading it  | IP-01        |
| IP-06 | Image Import (COMPLETED)                   | Multi file image chooser, `ProjectManager.import`, marking unsaved changes    | IP-01, IP-04 |
| IP-07 | Gallery Selection And Export (COMPLETED)   | Gallery single/multi selection, file/folder export wiring                     | IP-01        |
| IP-08 | Asynchronous Save                          | Save on a background thread, status bar indicator, disabled entries, exception on re-entry | IP-03, IP-04, IP-06 |
| IP-09 | Asynchronous Load                          | Load on a background thread behind a blocking frameless pop-up with an endless indicator | IP-03, IP-08 |
| IP-10 | Asynchronous Import And Export             | Import and export on a background thread, status bar indicators, locks by the rule of `ui-async` | IP-06, IP-07, IP-08 |

## 7. Implementation Plans

### IP-01: Project Manager Load And Save (COMPLETED)

**Objective**

Give the `ProjectManager` the ability to load and save a real, unencrypted project file and to remember which
file that was.

**Scope**

* In: `load(file)`, `save()`, `save(file)` on `ProjectManager` for plain `.hai` files, built on the storage of
  `lib/model` from FP-001; the nullable held-file property; `reset()` extended to clear it;
  `resolveContent(historyEntry)` resolving the real, decrypted content of a history entry against the media
  store that backs the held project
* In: the write and read path the media store of `lib/model` needs for `resolveContent` and for the import of
  IP-06, added as part of this plan since both later plans depend on it
* In: tests of `ProjectManager` for load, save, save-as-first-save, reset clearing the file, and of
  `resolveContent` against a loaded and against a freshly created project
* Out: password and encryption (IP-02), any menu, toolbar or file chooser, the unsaved-changes flag, the gallery,
  the preview provider, import, export

**Affected Areas**

* `lib/model`: `storage`, `storage.internal`
* `lib/fx-model`: `ProjectManager`, tests

**Dependencies**

FP-001 complete (storage, media store, data classes). FP-002 complete (the `ProjectManager` shell and its
reserved, so far unset, file-state property).

**Expected Result**

* `ProjectManager.load`, `save` and `save(file)` work against real, unencrypted `.hai` files and leave the
  project and the held file untouched on failure
* The held file is nullable, starts unset for a new project and is cleared by `reset()`
* `resolveContent` returns real, decrypted content for every history entry of the held project, whether that
  project was loaded, is new, or only holds media added by a later import

**Technical Considerations**

* Every public method stays on the FX thread, checked exactly as `fx-model` already does for `reset()`
* The media store defaults to the directory-based implementation FP-001 designs, for every held project without
  exception - a brand new project, a project only holding imported media, and a project loaded from a `.hai`
  file are all backed by the same kind of store. The reason: `resolveContent` must answer for *any* history
  entry at *any* time, including before the very first save, so the preview (IP-05) and export (IP-07) never
  need to ask "has this been saved yet" or handle a second, special-cased code path
* As FP-001 now fixes, every temporary file the directory implementation writes is protected by a record cipher
  under a random, in-memory-only session key - unrelated to the project's own password and held by neither
  `lib/fx-model` nor `app/ui`. `resolveContent` therefore never hands out a path into one of these temporary
  files; it only returns content that the media store has already decrypted with that session key. Nothing this
  feature adds ever needs to know that the content was protected at all - that is entirely `lib/model`'s concern
* The memory-based media store implementation FP-001 also designs is not used by the `ProjectManager` at
  runtime; it stays useful for the fast, file-system-free tests of FP-001 itself
* A previous media store is released when the held project is replaced (`reset()` or a new `load`), discarding
  its session key and its temporary files together, so repeated use does not accumulate orphaned temporary files
  and nothing of a closed project stays reachable without its key

**Built differently from the plan**

* `save()` without a held file throws an `IllegalStateException` instead of behaving like `save(file)`; it has no
  file to write to, so the caller chooses one and uses `save(file)` (IP-03)
* The media store is created when it is first needed (`load`, `save`, `resolveContent`), not with the manager, so a
  manager that is only reset leaves no temporary directory behind
* `load` and `save(file)` take a `Path`; `resolveContent` takes the `HistoryEntryModel`, returns an `InputStream`
  and throws a `NoSuchElementException` for an entry without content
* `lib/model` needed no change: `MediaStore` already offers the write and read path; a new project holds no content
  until the import of IP-06 adds some, so `resolveContent` is tested against a loaded project and, for a new one,
  against the missing content

### IP-02: Password And Encryption Handling (COMPLETED)

**Objective**

Let the `ProjectManager` read and write a password-protected `.hai` file, and let the user be asked for a
password only when one is actually needed.

**Scope**

* In: `ProjectManager.load` gains an optional password parameter; a call that reads only the plain header of a
  file (built on the header FP-001 already designs to be readable alone) and reports whether a password is
  required, so the caller can decide before attempting a full read
* In: `ProjectManager.save` and `save(file)` gain an optional password parameter; providing one writes an
  encrypted file, omitting it writes a plain one, exactly as the header of FP-001 already distinguishes
* In: the password entry dialog (opening a protected file) and the password choice dialog (protecting a file on
  save), both following the `dialog` skill; a first error alert for a wrong password or a corrupted header
* In: tests of a round trip with a password, a wrong password being rejected without altering the held project,
  and the header check correctly telling a plain file from a protected one without asking for anything
* Out: wiring these calls into the menu and toolbar (IP-03); the unsaved-changes flag; import, export, the real
  preview

**Affected Areas**

* `lib/model`: `storage` (the header/password check already designed by FP-001, exposed for this use)
* `lib/fx-model`: `ProjectManager`, tests
* `app/ui`: the new password dialogs and the first error alert, tests

**Dependencies**

IP-01.

**Expected Result**

* A password-protected `.hai` file can be opened with the correct password and refuses a wrong one without
  changing the previously held project
* `save`/`save(file)` can write a project either plain or protected with a password, chosen by the caller
* Checking whether a file needs a password never requires the correct one and never fails for a plain file

**Technical Considerations**

* Reuses the AES-256-GCM cipher and the key derivation of `lib/crypto` exactly as FP-001 designs them; this plan
  adds no cryptography of its own, only the `ProjectManager` and dialog wiring around what FP-001 already builds
* This is the password of the persisted `.hai` file only; it has no relation to the random session key the
  media store of FP-001 uses for its own temporary files (IP-01), which exists regardless of whether the project
  is password protected at all
* The password is a `CharArray` from the moment it leaves the dialog to the moment the cipher call finishes, and
  is wiped afterwards; `app/ui` never turns it into a `String`
* The error alert introduced here for a wrong password becomes the pattern IP-03 reuses for every other open/save
  failure

**Built differently from the plan**

* The error alert is a plain `Alert` built by `HocalDialog.error`, with no class, view or FXML of its own, as the
  `dialog` skill prescribes; only the password prompt and the password choice are dialog classes of `ui.dialog`
* The password choice returns the sealed class `PasswordChoice` (`Cancelled`, `Unprotected`, `Protected`), so
  cancelling the save is told apart from saving without a password
* `requiresPassword(file)` is checked on the FX thread like every other operation; `save()` and `save(file)` did not
  remember the password of a loaded file at first - IP-03 changed that, see there
* A `PasswordField` only offers a `String`; the dialogs read it once into a `CharArray` and clear the fields, which
  cannot wipe that `String`; the limit is named in the KDoc
* The lock icon exists in its light variant only, like every other icon; the build creates `runDemo<Name>` tasks for
  `ui.dialog` too
* The look of the dialogs in the demo (light and dark scheme) is still to be checked by the user

### IP-03: Open Save And Save As Wiring (COMPLETED)

**Objective**

Wire the "Open", "Save" and "Save As" entries of menu and toolbar to the `ProjectManager` of IP-01 and IP-02.

**Scope**

* In: the three actions in `MainWindowViewModel`, a `.hai`-filtered `FileChooser` for Open and Save As, enabling
  the three menu and toolbar entries; Open uses the header/password check and the password dialog of IP-02
  before calling `load`; Save As offers the password choice of IP-02 before calling `save(file)`
* In: `IT` tests of the three flows (success, a failing file, and a password-protected file for each relevant
  flow)
* Out: the unsaved-changes confirmation (IP-04), import, export, the gallery selection

**Affected Areas**

* `app/ui`: `ui.window`, resources, bundles, icons (enabling existing ones), tests; README, MkDocs, CHANGELOG

**Dependencies**

IP-02.

**Expected Result**

* "Open" replaces the shown project with the chosen file's content, asking for a password first when the file
  needs one, or shows an error and keeps the previous project
* "Save" writes the held project to its file, or behaves like "Save As" when no file is held yet
* "Save As" always asks for a file, optionally for a password, and adopts the file; the window title follows the
  held file as FP-002 already defines

**Technical Considerations**

* Reuses the error alert IP-02 introduces for every failure of Open, Save and Save As, so this plan adds no new
  dialog type, only new call sites of it
* "Save" needs to distinguish "no file held yet" from "a file is held"; this reuses the nullable property of IP-01
  directly, no extra state is introduced
* No confirmation of unsaved changes is asked yet before Open or New overwrite the shown project; that is added
  on top of this wiring by IP-04

**Built differently from the plan**

* The `ProjectManager` now remembers the password of the held file (a `CharArray` copy, overwritten when another file
  is held or on `reset()`), so `save()` writes an encrypted file encrypted again without asking; `save()` has no
  password parameter any more, `save(file, password)` sets the password of the new file, and `isFileEncrypted` tells
  whether one is remembered (decided by the user: keep the password in memory)
* The flows live in the view `MainWindowView` (`open`, `save`, `saveAs`), not in the view model or the `MainWindow`
  stage; the view calls `HocalDialog` directly with the window of the view as parent (decided by the user: no
  replaceable handlers); the dialogs of the system cannot be operated by a test, so the flows are not covered by window
  tests, only by the tests of the `ProjectManager`; `MainWindowIT` proves that every menu and toolbar entry has an
  action, and `MainWindowUnsavedChangesIT` covers "New", "Exit" and closing the window without unsaved changes
* `HocalDialog` also holds the file choosers (`openProjectFile`, `saveProjectFile`) with the one `*.hai` filter, the
  folder of the last file and the extension `.hai` appended to a name without it
* Built differently, changed afterwards: a project has no name of its own. `ProjectInfo.name` was removed from the
  format (manifest, schema, validator, FX model); the name of a project is the name of its file without the extension
  (`MainWindowViewModel.projectName`, `Path.baseName()`), shown in the window title and, through
  `ProjectTree.projectNameProperty()`, at the project root of the tree (default text without a file). The bundle text
  `window.main.project.untitled` is gone
* The toolbar got a "Save As" button next to "Save", because the plan asks for the three entries in menu and toolbar
* Errors of opening and saving name the file and a reason from the bundle (wrong password, newer or damaged file,
  no project file, incomplete project, file system)

### IP-04: Modified Flag And Unsaved Changes Confirmation (COMPLETED)

**Objective**

Let the `ProjectManager` know whether the held project has unsaved changes, and ask the user before "New",
"Open" or closing the window would discard them.

**Scope**

* In: a read-only unsaved-changes property on `ProjectManager`; an explicit "mark modified" entry point that a
  mutating operation calls (used by import, IP-06); the flag is cleared by a successful `load`, `reset` and
  `save`/`save(file)`
* In: a yes/no/cancel confirmation dialog ("There are unsaved changes. Save them?"), following the `dialog` skill;
  "New" and "Open" ask it first when the flag is set, and proceed, run Save first, or stop, depending on the answer;
  the main window's close request asks the same question and can cancel the close (`WindowEvent.consume()`)
* In: the "Exit" menu entry no longer closes the window directly (FP-002 behaviour): it fires the close request of the
  window, so "Exit", the close button and Alt+F4 all end in the same question
* In: tests that a change sets the flag, a save clears it, New/Open/closing ask only while it is set, and each of
  the three answers behaves correctly, for the "Exit" entry and for the close request of the window
* Out: autosave, undo, recent files; tracking any change this feature itself does not introduce (only import, in
  IP-06, marks the project modified)

**Affected Areas**

* `lib/fx-model`: `ProjectManager`, tests
* `app/ui`: `ui.window` (New, Open, window close), the new confirmation dialog, tests

**Dependencies**

IP-03.

**Expected Result**

* The project starts clean after `reset()`, after a load and after a save; it becomes unsaved after an import
* "New", "Open" and closing the window ask to save, discard or cancel exactly when the project is unsaved, and do
  nothing extra otherwise
* Choosing "save" in the confirmation runs the normal Save flow (asking for a file first if none is held yet)
  before the original action continues

**Technical Considerations**

* The flag is a simple boolean, not a change log; nothing about what changed is kept or shown
* "Save" chosen inside the confirmation can itself fail (as any save can); the original action (New, Open, close)
  is only continued after a successful save; a failed save or a cancelled file chooser cancels the action and leaves
  the window open
* FP-002 made "Exit" close the window without a question; this plan replaces that by firing the close request, so
  the question cannot be bypassed
* The question protects against loss by the user's own action; a kill of the process or a shutdown of the system is
  not covered
* Import (IP-06) is the only mutating operation this feature adds; the "mark modified" entry point is written
  generically so later features (editing, further import kinds) can call it too without changing `ProjectManager`

**Built differently from the plan**

* The confirmation is a plain `Alert` built by `HocalDialog.confirmUnsavedChanges` (standard buttons Yes, No, Cancel),
  with no class, view or FXML of its own, as the `dialog` skill prescribes, so no `dialog-creator` agent was used; it
  answers with the enum `UnsavedChoice` (`SAVE`, `DISCARD`, `CANCEL`; ESC and the close button answer `CANCEL`)
* The alert has its own icon `question` (light variant only) as symbol and as window icon, and a demo
  (`runDemoUnsavedChangesDialog`)
* `markModified()` is public, not internal, because the tests of `app/ui` cannot reach an internal member of
  `lib/fx-model` and no other mutating operation exists before IP-06 (decided by the user); the property is
  `hasUnsavedChangesProperty` / `hasUnsavedChanges`
* The question is asked by `MainWindowView.confirmDiscard()`, which "New" and "Open" call first and the close request of
  `MainWindow` calls through `setOnCloseRequest`; "Exit" of the view model fires that close request, so the close
  button, Alt+F4 and "Exit" end in the same question
* `save()` and `saveAs()` of the view return whether the project was written, so a cancelled file chooser or a failed
  save stops the original action
* Nothing marks the project modified yet, so the question cannot appear in the running application before the import of
  IP-06; the tests mark it with `markModified()`

### IP-05: Real Image In Gallery And Preview (COMPLETED)

**Objective**

Show the real stored image of a medium in its tile and in the media preview, instead of only an icon.

**Scope**

* In: the image provider of `MediaPreview` asks `ProjectManager.resolveContent` for the bound medium's current
  history entry and decodes the returned stream with `ImageIO`; a decode failure falls back to the existing
  "content cannot be displayed" icon
* In: the gallery tile uses the same provider, so its preview and the detail preview show the same image
* In: tests with a loaded and with an imported image, and with an image whose bytes cannot be decoded
* Out: scaling, caching or thumbnailing the image (left to a later thumbnail feature); every non-image provider

**Affected Areas**

* `app/ui`: `ui.component` (`MediaPreview*`, `Gallery*`), tests

**Dependencies**

IP-01.

**Expected Result**

* An image medium of a loaded or an imported project shows its real picture in the gallery tile and wherever its
  preview is used
* A medium whose content cannot be decoded as an image shows the existing fallback icon instead of failing
* No other medium type or provider selection logic changes

**Technical Considerations**

* The image is decoded again on every bind, with no cache; this is accepted for this feature and revisited once a
  thumbnail feature exists (`lib/thumbnail`, architecture rule)
* The provider keeps asking `ProjectManager.resolveContent`, never touching `storage.internal` itself and never
  seeing where or how the media store protects its temporary files, keeping the qualified export of FP-001 intact

**Built differently from the plan**

* `MediaPreviewProvider` got a second `createNode(resources, entry)` with a default that ignores the version, so only
  `ImageMediaPreviewProvider` reads content; `MediaPreviewViewModel` exposes the current version (`entry`) and a
  `selection` (provider and version) that changes exactly when one of them changes, and the view rebuilds the node
  from it; so a new current version shows its own picture, while a rename keeps the node
* The picture is decoded with `ImageIO`, converted to a `WritableImage` pixel by pixel (no `javafx.swing`), and shown
  in a pane that fits it to the space of the preview with its proportions kept (`userData` `image-content`)
* Content that cannot be decoded shows the fallback icon with its tooltip; a version without any stored content (an
  in-memory project without a media store entry) keeps the image icon as a placeholder, so the existing tests of the
  provider choice stay valid
* The tests load the fixture `app/ui/src/test/resources/fixtures/images.hai` (a "Picture" with a real 4 x 2 PNG and a
  "Broken" with bytes that are no image) through the `ProjectManager`, because `app/ui` cannot write content into a
  media store itself; the test "imported image" is not written, because the import only comes with IP-06, which writes
  into the same store the loaded one uses
* No demo shows real pictures: the demos of the source set `demo` cannot create content in a media store
* Added after the plan: the tiles of the gallery look alike. `MediaPreview` got the property `fit` (`PreviewFit`
  `COVER`, the default, fills the space and cuts the picture in the middle; `CONTAIN` is the former fitting), which the
  provider follows without decoding again; no setting and no user interface exists for it yet. The name lies on a
  black background at half opacity in white; the tiles have a shadow of 5 pixels, a gap of 10 pixels (padding 23: 5 pixels of shadow plus the 17.75 pixels the tile grows over its place) and
  grow to 1.25 times under the mouse (`GalleryItemView`, drawn above the neighbours by `viewOrder`, inside the gallery,
  no popup). The tests use the one fixture and limit the space of the preview instead of a second, upright picture

### IP-06: Image Import (COMPLETED)

**Objective**

Let the user add one or more existing image files to the project as new media.

**Scope**

* In: the "Import" action asks for one or more files through a `FileChooser` filtered by
  `ImageIO.getReaderFileSuffixes()`; `ProjectManager.import(target, files)` adds one medium with one `original`
  history entry per chosen file into the given target, and marks the project modified through the flag of IP-04
* In: the target is the container currently selected in the project tree, the project root when none is selected
* In: tests of importing one file, several files together, a file `ImageIO` cannot read (rejected, others still
  imported, or the whole call rejected - decided in the detailed plan), and that import marks the project
  modified
* Out: any other medium type, export, drag and drop, importing from outside a file chooser

**Affected Areas**

* `lib/model`: `storage.internal` (store a new file's content under a new history entry, protected like every
  other temporary file), `storage` if a typed result is needed
* `lib/fx-model`: `ProjectManager.import`, tests
* `app/ui`: `ui.window` (the action and its file chooser), tests

**Dependencies**

IP-01. IP-04, for the "mark modified" entry point import calls on success.

**Expected Result**

* Choosing one or more image files adds one medium per file to the selected container; the gallery of that
  container shows them through the existing binding, and the project is marked as having unsaved changes
* A name is derived from each file's name without extension, duplicate names are handled consistently (rule
  decided in the detailed plan, following the existing name rules of FP-001)

**Technical Considerations**

* Reuses the write path `resolveContent`'s media store already needs (IP-01), so a freshly imported medium is
  immediately resolvable by the preview of IP-05 without special-casing a "not yet saved" state
* The target is the FX counterpart of `ProjectContainer`, the very type the project tree reports as its
  selection, so `import` adds to `media` without asking whether the target is a folder or the project root
* The imported file itself is read from the user's own disk in the clear, as it already was there; only what the
  media store caches afterwards is protected, exactly like every other medium
* The project tree already reports its selection (FP-002); this plan only reads it, no change to the tree itself

**Built differently from the plan**

* `ProjectManager.import(target, files)` takes a `List<Path>` and returns an `ImportResult` (the models of the new
  media and the `ImportFailure`s with their `ImportFailureReason`: `NOT_AN_IMAGE`, `TOO_LARGE`, `UNREADABLE`); a file
  that fails never stops the others, which settles the open question of the plan
* The action lives in `MainWindowView.import()`, not in the view model, like every other action of the window; it
  calls the file chooser directly, so the window part is not covered by a test (the chooser of the system cannot be
  operated), only the wiring of menu and toolbar;
  the target is the selection of the view model, the project root if there is none; the failed files are listed in
  one error alert, each with its reason
* The check of the content is a format check of the image reader (`getImageReaders`), not a full decoding; the content
  is read through a memory based stream, so the reader writes no cache file with the picture in the clear; the same
  was done in the image provider of IP-05, which read through a stream with the default cache file before
* The name is the file name without its last extension; characters a name must not have become `_`, white space at
  the ends goes, a name of only an extension stays whole; a name that a medium of the target has already, without
  regard to case, gets ` (2)`, ` (3)` and so on within the length limit; a file without a usable extension and a file
  larger than the limit of a media version (`StorageLimits`) are rejected
* `FileChooser` offers the extensions of `ImageIO.getReaderFileSuffixes()` in lower and upper case with multiple
  selection (`HocalDialog.openImageFiles`); the entries "Import" in menu and toolbar are enabled
* The tests: `ProjectManagerImportTest` (library: files, names, failures, content, thread) and the wiring test of the
  entries in `MainWindowIT`

### IP-07: Gallery Selection And Export (COMPLETED)

**Objective**

Let the user select one or more media in the gallery and export them to a file or into a folder.

**Scope**

* In: single and multiple selection on the gallery's tiles (click, Ctrl+click, Shift+click for a range, click on empty
  space clears), reported outward as a list property, bound to the main window like the folder selection
* In: a menu "Selection" (no toolbar entries) with "Select All" (Ctrl+A), "Select None" and "Invert Selection"
* In: the "Export" action, enabled only with a non-empty selection; one selected medium asks for a destination
  file (pre-filled with the stored name and extension); several selected media ask for a destination folder and
  are written there under their stored name and extension; when files of that name exist in the folder already, one
  dialog asks once for all of them: rename (default), overwrite, skip or cancel
* In: tests of selecting one and several tiles, and of exporting one and several media
* Out: any change to the project itself, renaming on export, overwrite confirmation beyond what the chosen file
  chooser already offers

**Affected Areas**

* `app/ui`: `ui.component` (`Gallery*`), `ui.window` (the action, the file/directory choosers), tests

**Dependencies**

IP-01.

**Expected Result**

* The gallery can have zero, one or several tiles selected, shown by a coloured frame; the menu "Selection" selects
  all, none or the inverse; "Export" is disabled while the selection is empty
* Exporting one medium writes its current content to the chosen destination; exporting several writes every one
  of them into the chosen folder under its stored name and extension

**Technical Considerations**

* Export reads through `ProjectManager.resolveContent` exactly like the preview of IP-05; no new read path is
  added to `lib/model`
* The destination of an export is deliberately a plain file chosen by the user - that is the whole point of
  exporting, and is unrelated to how the media store protects its own temporary files
* Export never calls the "mark modified" entry point of IP-04, since it changes nothing in the project
* A name collision inside the chosen folder is decided by the user in a dialog, see section 9

**Built differently from the plan**

* The tile control had no selection, so it was built: `GalleryItem` got `selectedProperty()` and shows a frame in the
  accent colour over its content (`rgnSelection`, mouse transparent); `GalleryViewModel.selection` is a list property
  that `Gallery.selectedMediaProperty()` hands out. The gallery view reacts to the mouse (`MOUSE_PRESSED`): click,
  Ctrl+click (the shortcut key), Shift+click for the range from the anchor, Ctrl+Shift+click adds the range, and a click
  on empty space, but not on a scroll bar, clears. Exchanging the container clears the selection, a medium that leaves
  the container leaves the selection
* The window keeps `MainWindowViewModel.selectedMedia`, bound to the gallery with `bindContentBidirectional`; "Export"
  in menu and toolbar is disabled by a binding on its emptiness. A new menu "Selection" (no toolbar entries) has "Select
  All" (Ctrl+A), "Select None" and "Invert Selection", all carried out by the view model on that list
* The export asks in the view (`MainWindowView.export`) and writes in the view model: `exportFileName`, `exportToFile`
  and `exportToFolder` copy the content of the current version through `resolveContent` and return the failures
  (`ExportFailure`); a failed medium does not stop the others and a half written file is removed, but a medium without
  content leaves an existing file untouched. The choosers and the collision alert are in `HocalDialog`
  (`saveExportFile`, `chooseExportFolder`, `confirmExportCollision`, which opens the dialog)
* The collision in a folder is asked once for all colliding files: `ExportCollision` `RENAME` (default, ` (2)`, ` (3)`
  before the extension), `OVERWRITE`, `SKIP`, `CANCEL`; the dialog `ExportCollisionDialog` (own content, FXML) lists ALL
  names in a list that cannot be selected or focused and scrolls from nine names on. Its demo is
  `runDemoExportCollisionDialog`; the demo of the gallery got buttons for the selection
* Added after the plan: a context menu of the selected tiles with "Edit" (disabled, no function yet), "Export...", a
  separator and "Delete", each with an icon (`edit`, `export`, `delete`). The menu is declared in `GalleryView.fxml` and
  hands "Export" and "Delete" to the window through the handlers `onExport` and `onDelete` of `Gallery`, which
  `MainWindowView.fxml` sets; a right click on a tile outside the selection selects it first. "Delete"
  is a new entry of the menu "Content" as well, which carries the shortcut Delete (so it works without the menu open;
  disabled without a selection), and `ProjectManager.delete` removes the media from their containers, removes the
  content of all their versions from the media store and marks the project modified. It is always asked first, in the
  alert `HocalDialog.confirmDeleteMedia` (Yes or Cancel, Cancel is the default; demo `runDemoDeleteMediaDialog`). Delete
  is a synchronous changing operation of the skill `ui-async`, so IP-08 and IP-10 block it as they block New
* The tests: the selection in `GalleryIT` (mouse events fired on the real tiles), the menu, the states, the question
  before deleting and the wiring in `MainWindowIT` (the alerts are answered on screen with `AlertSupport`), and the
  writing in `MediaExportTest` on the fixture `images.hai`; the writing lives in `MediaExport`, because the choosers of
  the system cannot be operated, so the answers are passed in

### IP-08: Asynchronous Save

**Objective**

Run "Save" and "Save As" on a background thread, show the running save in the status bar and block every change of
the project meanwhile.

**Scope**

* In: `ProjectManager.save()` and `save(file)` start the write on a background thread and return at once; a read-only
  property tells that a save is running; the result (success or error) arrives on the FX thread
* In: a second `save` while one runs, and `load`, `reset` and `import` while one runs, throw a dedicated exception;
  the user interface prevents this on its own, the exception is the second line of defence
* In: the status bar shows an endless progress indicator with the text "Saving" while a save runs
* In: "New", "Open", "Save", "Save As" and "Import" of menu and toolbar are disabled while a save runs
* In: "Yes" of the unsaved-changes question continues the original action (New, Open, close) only after the save has
  finished successfully, also now that a save runs asynchronously; a failed save stops it and shows the error alert
  as before
* In: the close request that continues after such a save is let through; only a NEW close request of the user while a
  save runs is held back
* In: tests of the guard, the status bar, the disabled entries and the continuation after a save
* Out: a progress dialog, cancelling a save, a progress value, asynchronous load (IP-09), asynchronous import or
  export (IP-10)

**Affected Areas**

* `lib/fx-model`: `ProjectManager`, tests
* `app/ui`: `ProjectStatusBar` (component, bound from outside), `ui.window` (enabled state, continuation), bundles,
  tests; README, MkDocs, CHANGELOG

**Dependencies**

IP-03 (save wiring), IP-04 (confirmation that saves first), IP-06 (import entry).

**Expected Result**

* While a save runs, the window stays responsive, the status bar shows the indicator, and no entry that changes the
  project can be used; after the save the indicator disappears and the entries are enabled again
* A save, load, reset or import attempted in code during a save fails with the exception and changes nothing

**Technical Considerations**

* Skills `fx-model`, `ui-async`, `ui-tooling` and `ui-styling` apply; the background work and the hand-over to the
  FX thread follow `runOnFxThread`
* The project must not change while the write runs; the guard keeps every mutating call out, and the background
  thread reads the project and the media store only
* The password is wiped after the background task has finished, not when the call returns
* The enabled state is one binding of the view model to the saving property, used by menu and toolbar entry alike
* The rule which running operation blocks which entry is the one of the skill `ui-async`; the guard is built so that
  IP-10 extends it by import and export without rebuilding it
* The status bar stays a component bound from outside: it gets the saving property like its other values
* The write replaces the file atomically as FP-001 defines; a crash during the save leaves the old file intact
* The text "Saving" is a bundle key; the translation is written by the `translator` agent

### IP-09: Asynchronous Load

**Objective**

Run "Open" (`load`) on a background thread and block the user interface behind a frameless pop-up with an endless
indicator while the project is read.

**Scope**

* In: `ProjectManager.load(file[, password])` reads on a background thread and returns at once; a read-only property
  tells that a load is running; the project, the held file and the unsaved-changes flag are replaced on the FX thread
  when the read has finished successfully; the result (success or error) arrives on the FX thread
* In: the guard of IP-08 covers `load` too: a `load`, `save`, `reset` or `import` while a load runs throws the same
  dedicated exception; a `load` while a save runs already throws it
* In: a modal pop-up of the main window: no title bar, no border, no buttons, centred over the window, an endless
  progress indicator and the text "Loading project"; it opens when the load starts and closes when it ends; the user
  cannot close it, and the window below cannot be used
* In: the wiring of "Open" of IP-03 (file chooser, password check, password dialog) ends in this asynchronous call;
  the cheap check whether a file needs a password stays synchronous
* In: a failed load closes the pop-up, shows the error alert and leaves the previous project and held file untouched
* In: tests of the guard, the pop-up (shown only while loading, blocks the window, closes on success and on failure),
  the unchanged project after a failure and the replacement on success
* Out: cancelling a load, a progress value, asynchronous import or export (IP-10)

**Affected Areas**

* `lib/fx-model`: `ProjectManager`, tests
* `app/ui`: a new dialog area for the pop-up (skill `dialog`), `ui.window` (the Open action), bundles, tests; README,
  MkDocs, CHANGELOG

**Dependencies**

IP-03 (Open wiring), IP-08 (the background infrastructure, the guard and its exception).

**Expected Result**

* While a project loads, the window stays responsive in the sense of repainting, an endless indicator is visible and
  nothing underneath can be used; afterwards the new project is shown through the existing bindings
* A failed load shows the error and the user is back in the old project

**Technical Considerations**

* Skills `fx-model`, `dialog`, `ui-async`, `ui-tooling`, `ui-styling` and `translation` apply
* The pop-up is a dialog of the `dialog` skill with an undecorated, window-modal stage owned by the main window; it
  consumes close requests and key events; "Loading project" is a bundle key translated by the `translator` agent
* The project is replaced in one step on the FX thread, so tree, gallery, preview and status bar see no half-loaded
  project; the replaced media store is released as before
* The password is wiped after the background task has finished
* The close request of the window is held back while a project loads, like during a save
* Editor windows are closed after the replacement, as FP-004 requires, not when loading starts
* The pop-up must also appear for a very short load without flicker troubles: it is shown when the load starts and
  removed when it ends; a minimum display time is not required

### IP-10: Asynchronous Import And Export

**Objective**

Run "Import" and "Export" in the background, show them in the status bar and block exactly the entries that would
clash with them.

**Scope**

* In: `ProjectManager.import(target, files)` returns at once; the reading, checking and storing of the files run on a
  background thread, the models of the new media join the project in one step on the FX thread, which also marks the
  project modified; a read-only property tells that an import runs
* In: `ProjectManager.export` (new; the copying of IP-07 moves from the view model into it) returns at once; the
  copying runs on a background thread; a read-only property tells that an export runs; the content of every medium
  is requested through the FX thread
* In: the lock matrix of the skill `ui-async`: import blocks New, Open, Save, Save As and Import, not Export; save
  blocks Import as before, not Export; export blocks Export, New and Open and nothing else; a forbidden start in
  code throws the exception of IP-08
* In: the status bar shows an endless indicator with "Importing" or "Exporting" at the place of "Saving";
  indicators of operations that run together stand next to each other
* In: menu and toolbar follow the matrix through bindings of the view model; a close request of the user is held
  back while an import or an export runs
* In: failed files of an import and failed media of an export are reported together in one error alert at the end,
  as the import already does
* In: tests of every cell of the matrix, of the results and of the status bar
* Out: a progress value, a progress dialog, cancelling, drag and drop, any other medium type

**Affected Areas**

* `lib/model`: the media store, where it has to allow reading while it is written, tests
* `lib/fx-model`: `ProjectManager`, tests
* `app/ui`: `ProjectStatusBar`, `ui.window` (entries, import and export actions, close request), bundles, tests;
  README, MkDocs, CHANGELOG

**Dependencies**

IP-06 (import), IP-07 (export), IP-08 (guard, exception, status bar indicator).

**Expected Result**

* While an import runs, the window stays responsive, the status bar shows "Importing", and nothing that writes or
  changes the file can be used; Export still can
* While a save runs, Import is blocked and Export is not, as before
* While an export runs, the status bar shows "Exporting"; Export, New and Open are blocked, and Import, Save and
  Save As stay usable
* The media of an import appear in one step; a failed file never stops the others
* A forbidden start in code throws the exception and changes nothing

**Technical Considerations**

* Skills `fx-model`, `ui-async`, `ui-tooling`, `ui-styling` and `translation` apply
* Import is CHANGING and export NON-CHANGING in the sense of `ui-async`; the matrix of the skill, not an own rule,
  decides what is blocked
* The reading of an import and the copying of an export need the media store at the same time as a running save or
  export; the store has to be safe for reading while it is written, which is checked first and secured where needed
* The names of an import depend on the names already in the target, which cannot change meanwhile because every
  other changing operation is blocked; they are still decided on the FX thread, together with the models
* An export copies from the content the `ProjectManager` resolves, never from a path, as before; a half-written
  target file of a failed medium is removed again
* The close request is held back while an import or an export runs, because it would cut the work off
* The texts "Importing" and "Exporting" are bundle keys; the translations are written by the `translator` agent

## 8. Dependency Graph

```text
FP-001 (storage) ┐
FP-002 (ProjectManager, main window) ┘
└── IP-01 (COMPLETED)
    ├── IP-02 (COMPLETED)
    │   └── IP-03 (COMPLETED)
    │       └── IP-04 (COMPLETED)
    │           └── IP-06 (COMPLETED) (also uses IP-01's import write path)
    │               └── IP-08 (also needs IP-03, IP-04)
    │                   └── IP-09 (also needs IP-03)
    │                       └── IP-10 (also needs IP-07, IP-08)
    ├── IP-05 (COMPLETED)
    └── IP-07 (COMPLETED)
```

* IP-02, IP-05 and IP-07 can all start as soon as IP-01 is complete
* IP-03 needs IP-02, IP-04 needs IP-03, and IP-06 needs IP-04 (plus IP-01); this chain is sequential by the
  user's own ordering of the five original requests plus the two inserted plans
* IP-05 and IP-07 stay independent of the whole IP-02 … IP-06 chain
* IP-08 needs IP-03, IP-04 and IP-06 and is appended at the end by the user's order; IP-09 follows it
* IP-10 needs IP-06, IP-07 and IP-08, not IP-09; the user's order only places it after IP-09 as the last plan

## 9. Risks and Open Questions

### Decided by the user

* The implementation plans follow the order of the original request, with two plans inserted into it: Password
  And Encryption Handling right after IP-01 and before every other plan, and Modified Flag And Unsaved Changes
  Confirmation right after Open/Save/Save As Wiring
* The `ProjectManager` holds the currently loaded file as a nullable state and clears it on "New"
* A password-protected `.hai` file is part of this feature, not deferred to a later one
* An unsaved-changes flag with a save/discard/cancel confirmation on New, Open and closing the window is part of
  this feature, not deferred to a later one
* Import is limited to images (every extension `ImageIO` can read); several files can be imported together
* Export writes one selected medium to a file, several selected media into a folder
* No operation has a progress dialog; `save`, `save(file)`, `import` and `export` run asynchronously, shown by an
  endless indicator in the status bar; `load` runs asynchronously behind a blocking, frameless pop-up with an endless
  indicator (the last three implementation plans)
* What a running operation blocks follows the skill `ui-async`: a changing operation (save, import, load) blocks every
  other changing one and no non-changing one (export); a non-changing operation blocks only itself, plus the
  operations that would replace what it reads (New, Open); a running export therefore blocks Export, New and Open
* While an import or an export runs, a close request of the user is held back, as during a save
* While an import runs, "Export" stays usable: it only reads media that exist already, the import only adds new
  ones; the media store therefore has to read and write at the same time, and IP-10 secures it where it does not
* A name collision on the export of several media into a folder is asked in one dialog for all collisions together:
  rename the new file (` (2)`, ` (3)`, the default), overwrite, skip or cancel the export
* The gallery selects with click, Ctrl+click and Shift+click, Ctrl+A is a menu accelerator, and the menu "Selection"
  carries "Select All", "Select None" and "Invert Selection"; the toolbar gets no entry for it
* No medium content is ever held on disk in the clear. The directory-based media store of FP-001 protects every
  temporary file it writes with a random, in-memory-only session key, independent of the project's own
  password; `ProjectManager.resolveContent` exposes only already-decrypted content (a stream), never a path into
  a temporary file. This is the final design for the media store and supersedes every earlier assumption of
  this plan about a plainly readable temporary file or a mounted ZIP filesystem
* The import target is one type for a folder and for the project root: the FX counterpart of `ProjectContainer`
  that FP-001 delivers and the project tree already reports

### Assumptions (to be corrected by the user if wrong)

* While a project loads, the window cannot be used at all (modal pop-up), so no entry needs its own disabled state
* The wording of the question and the buttons "Yes", "No" and "Cancel" follow the request of the user; the exact text
  is decided in the detailed plan and translated by the `translator` agent
* While a save runs, "Import" is disabled too, and the code guard also refuses `load`, `reset` and `import`; "Export"
  stays usable, since it only reads
* While a save runs, a close request of the user is held back (the window stays open) until the save has ended; the
  close that "Yes" of the unsaved-changes question continues after its own save is the exception; not yet confirmed
  by the user

* Import targets the container currently selected in the project tree, the project root when none is selected
* Export never marks the project as having unsaved changes, since it changes nothing about the project itself

### Risks

* `resolveContent` makes `ProjectManager` the first real caller of `storage.internal`'s media store beyond what
  FP-001 itself tests; any mismatch between the session-key-protected directory-based media store design of
  FP-001 and what this feature needs from it surfaces only once this feature is implemented
* Decoding every image fresh on every bind (IP-05) may be slow for a project with many or large images; accepted
  until a thumbnail feature exists
* The sequential chain IP-01 → IP-02 → IP-03 → IP-04 → IP-06 is longer than the original five-plan shape; it
  delays import until after password handling and the unsaved-changes flag are both in place, even though import
  itself needs only the "mark modified" entry point of IP-04, not the password handling of IP-02/IP-03
* FP-001 and FP-002 are both still `NOT_STARTED`; this feature plan assumes their target state as currently
  written and may need adjustment if either changes during its own implementation
* An import writes into the media store while an export or a save reads from it; if the store of FP-001 is not safe
  for that, securing it widens IP-10 into `lib/model`

### Open Questions

* Whether an import with a mix of readable and unreadable files imports the readable ones and reports the rest,
  or rejects the whole call - decided in the detailed plan of IP-06
* Whether closing the application during a running save should wait for it, ask, or be held back - assumed held
  back, see the assumptions
* The exact shape of the password dialogs, the confirmation dialog and the error alert (buttons, icon, how the
  message text is built) - decided in the detailed plans of IP-02 and IP-04

## 10. Feature Completion Criteria

* `ProjectManager` loads and saves `.hai` files, plain or password-protected, and holds the current file as a
  nullable state, cleared by `reset()`
* "Open", "Save" and "Save As" work from menu and toolbar with a `.hai`-filtered file chooser; a password is
  asked only when a file needs one; a failure shows an error message and leaves the previous project in place
* The project tracks unsaved changes; "New", "Open" and closing the window ask to save, discard or cancel exactly
  when there are unsaved changes
* Every image medium shows its real picture in the gallery tile and in the media preview, falling back to the
  existing icon when it cannot be decoded
* Several image files can be imported together into the selected container, each becoming a new medium with an
  `original` history entry, and marking the project as having unsaved changes
* The gallery supports selecting one or several media; exporting one writes it to a chosen file, exporting several
  writes them into a chosen folder under their stored names and extensions
* No medium content is ever held on disk in the clear; only the media store of FP-001 knows how its temporary
  files are protected, and nothing outside `lib/model` ever sees a path into one
* "Open" reads in the background behind a frameless modal pop-up with an endless indicator and "Loading project";
  after a failure the previous project is still there
* "Save" and "Save As" run in the background; the status bar shows an endless indicator with "Saving"; New, Open,
  Save, Save As and Import are disabled meanwhile; a second save or a change of the project in code during a save
  fails with an exception
* "Import" and "Export" run in the background; the status bar shows "Importing" or "Exporting"; during an import
  New, Open, Save, Save As and Import are disabled and Export is not; during an export only Export, New and Open are
  disabled; a forbidden start in code fails with the same exception
* `build` passes with the tests of all affected modules; README, MkDocs, KDoc and the CHANGELOG are up to date
