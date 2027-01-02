---
name: ui-tooling
description: Helpers of app/ui for recurring Java FX plumbing - ReentryGuard (echo of two synchronized states), runOnFxThread (reach the FX thread). Load before writing or changing a listener, binding or flag that keeps two states in step, and before code that has to run on the FX thread.
---

# UI Tooling

* The helpers live in the package `org.pcsoft.app.hocal.app.ui.util` of `app/ui`; helpers that know no Java FX at all, for
  instance for `java.nio.file.Path`, live in `org.pcsoft.app.hocal.app.util`
* A recurring pattern MUST be solved with the helper, never with a hand-made copy of it
* A hand-made copy of a pattern found while a file is changed MUST be replaced in the same change

## Echo Guard - `ReentryGuard`

* Applies to two states that follow each other: a control and a property, the selection of a tree and a view
  model property, two properties bound by listeners
  * Writing one side fires the listener of the other side, which would write the change back
* FORBIDDEN: a hand-made flag against that echo
  * `private var applying = false` together with `if (!applying)` and `try { ... } finally { ... }`
* `ReentryGuard` MUST be used instead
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
* Registrations follow `fx-component-lifecycle`, operations in the background `ui-async`

## Icon In FXML - `HocalIcon`

* An icon in an FXML file (the `graphic` of a menu entry or a button) MUST be `<HocalIcon name="open"/>`, with
  `<?import org.pcsoft.app.hocal.app.ui.HocalIcon?>`
  * It is an `ImageView` that loads `<name>@32.png` through `HocalIcons` and shows it at 16 px
  * FORBIDDEN: a file name or a path of an icon in an FXML file; code goes through `HocalIcons` (`icons`)

## Window Of A Node - `Node.window`

* The window a node is shown in is read with the extension property `node.window` (`ui.util.FxNodes.kt`), `null` while the node
  has no scene or its scene no window
* FORBIDDEN: `node.scene?.window`; a dialog the node's view opens takes `node.window` as its owner

## Window Frame - `useChromeFrame`

* A window gets the frame of PaneliumFX with `stage.useChromeFrame(tuple.view)` (`ui.util.ChromeFrame.kt`): transparent
  stage and scene, the `ChromePane` as root; it returns the scene
* FORBIDDEN: setting `StageStyle.TRANSPARENT`, the scene fill and `attachStage` by hand
* The rules of the frame are in the `window` skill

## Remembered Place Of A Window - `NormalBounds`

* A window that remembers its bounds uses `NormalBounds(stage, bounds, maximized, minWidth, minHeight)`
  (`ui.util.NormalBounds.kt`) before it is shown: it applies them, limited to the screens, and `current()` gives the
  bounds of the normal state afterwards
* FORBIDDEN: following `x`, `y`, `width` and `height` of a stage by hand

## In View - `Node.isInView`

* Whether a node can really be seen, scrolled or clipped away included, is asked with `node.isInView()`
  (`ui.util.FxNodes.kt`); the screen state (`showingBinding`) alone does not tell it
* It is no observable value; it is asked when work is about to be done, for instance per step of an animation

## Media Below A Container - `mediaBelow`

* Whether the current version of a medium is an image or a video is asked with `medium.isImage` and `medium.isVideo`
  (`ui.util.ProjectModels.kt`), never by looking at its extension by hand
* The sizes of the versions of a medium and the tasks that work on it are read with `media.versionSizes()` and
  `tasks.ofMedium(media)` (`ui.util.MediaFacts.kt`)
* All media of the project root or of a folder, those of every folder below included, are read with
  `container.mediaBelow()` (`ui.util.ProjectModels.kt`)
  * FORBIDDEN: walking `folderModels` by hand for it

## New helper

* A pattern that appears a second time in `app/ui` becomes a helper in these packages, with its own test, and is
  added to this skill in the same change
