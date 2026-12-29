# Feature Plan: Image Editor Window

## 1. Objective

An image medium of the gallery opens in a window of its own by a double click. The window shows the image large and
zoomable in its centre and offers editing options in vertical tab bars on its left, right and bottom side. This
feature builds the frame (window, zoom, tab bars, splitters, saved window state) and one demonstrative content per
area; it does not build the finished editor:

* left: tab "Tools" with a crop tool (it really cuts the image), grouped in an accordion
* right top: tab "Filters" with a negative filter (demo), grouped in an accordion, and an empty tab "AI"
* right bottom: tab "History" with a list of the history entries (icon of the type and stored name only)
* two project commands (`.claude/commands`) that describe how a further tool and a further filter are added

## 2. Current State

* FP-001, FP-002 and FP-003 are completed (see `.claude/skills/features/`)
    * FP-003 added `ProjectManager.resolveContent(historyEntry)` (decrypted content as a stream), the real image in
      gallery tile and preview, the gallery selection and the background operations (save, load, import, export with
      indicators in the status bar); this feature builds on those
* `Gallery` / `GalleryItem` (`app/ui`, `ui.component`) show one tile per medium; no activation (double click) event
* `HistoryEntry` carries `id`, `extension`, `created` and `data`; the only `HistoryEntryData` kind is `original`
  (static `@JsonTypeInfo` mapping, `manifest.schema.json` describes it); there is no name and no other kind
* FP-006 (Project Thumbnails, planned) gives every history entry a stored thumbnail, created by the `ProjectManager`; it follows this feature and adds them to the history list
* `MainWindow` is the only window; its state (bounds, maximized, divider position) is kept by `StatusStore` and
  `MainWindowStatus` in `app/ui` (`data`), the YAML file `status.yaml` with the entry `mainWindow`, described by
  `status.schema.json`; both classes are written for the main window only
* `Stage` of the main window has no owner and is not modal; no second window exists yet, no tab bar, no accordion,
  no zoomable view
* ControlsFX is available (`SegmentedButton`, `StatusBar` used)

## 3. Target State

* A double click on an image tile of the gallery opens the image editor window of that medium; media of every other
  type do nothing on a double click
* The window is not modal, has no owner (so it appears in the task bar of its own) and may be open several times for
  different media; a medium is open in at most one window at any time
* Centre: the current image in a `ScrollPane`; `Ctrl` + mouse wheel zooms between 50 % and 200 %; the image stays
  centred while it is smaller than the viewport
* Left, right and bottom: vertical tab bars with an icon instead of text (tooltip with the text); one tab of a bar is
  ALWAYS selected; each side has a splitter to resize its content
    * left: one tab, "Tools"
    * right: top bar with "Filters" and "AI", bottom bar with "History"; a splitter between top and bottom area
* "Tools": accordion of tool groups, tool = toggle button; group "General" holds "Crop"; an active crop tool lets
  the user drag a rectangle on the image; while dragging the rest of the image is darkened; on release the image is
  cut to the rectangle and a new history entry is created
* Every operation that changes the image creates a new history entry, without exception: a tool, a filter and every
  later kind of edit; nothing changes the image without leaving an entry
* "Filters": accordion of filter groups; selecting a filter shows its settings below it and an "Apply" button;
  group "General" holds "Negative" (no settings); apply creates a new history entry
* "AI": empty
* "History": list of the history entries of the medium, each with the icon of its type and its stored name;
  selectable; the selection is only marked, nothing else happens
* Every state value of the window (bounds, maximized, divider positions, selected tab per bar, zoom factor,
  expanded accordion group) is saved ONCE for the window type, not per window instance: the window that is closed
  last wins; the next window opens with it

## 4. Requirements

### Functional Requirements

* Opening
    * double click on a tile of a medium with an image extension (the same decision the media preview provider makes)
      opens the editor for that medium; the gallery reports the activation outward like its other state, it does not
      open windows itself
    * a medium that is already open in an editor window is NOT opened a second time; the double click brings the
      existing window of that medium to the front instead (restored first if it is minimized, focused)
    * "New" and "Open" first warn the user while editor windows are open: a dialog says that editor windows are
      still open and lets the user choose to go on or to cancel; only if the user goes on, the windows are closed once
      the project is really replaced; cancel changes nothing
    * closing the main window (the close button, Alt+F4 and the "Exit" entry share one close request, see FP-003)
      warns the same way while editor windows are open: "Editor windows are still open. Really quit?" with the
      buttons "Yes" and "No"; "No" keeps the main window and every editor window; "Yes" goes on, and once the main
      window really closes, every editor window is closed with it
    * the warning comes before the unsaved-changes question of FP-003; a cancel in either of the two stops the action;
      a failed "Open" leaves the windows open; closing writes the window state like any other close
    * one dialog serves all three actions; only its question differs (go on / really quit), buttons "Yes" and "No"
    * the window title shows the medium name (`<medium name> - Hocal AI`)
* Zoom
    * `Ctrl` + wheel up zooms in, down zooms out, in fixed steps; limits 200 % (in) and 50 % (out); outside `Ctrl`
      the wheel scrolls the `ScrollPane` as usual
    * below the viewport size the image is centred horizontally and vertically; above it the `ScrollPane` scrolls
    * the zoom factor is saved with the window state
* Tab bars
    * look like the tool windows of IntelliJ (vertical, icon only, text vertical only if no icon exists); behave as a
      tab bar: exactly one tab per bar is selected at any time, selecting another one replaces the content
    * left bar on the left edge, right bars on the right edge; bottom position of the History bar is the bottom of
      the right column, below a splitter
* Tools and filters
    * a tool and a filter belong to a group (title in the bundle); groups are `TitledPane`s of one `Accordion`, at
      most one expanded
    * crop tool: `ToggleButton` per tool; with the crop tool active a mouse drag on the image creates a rectangle in
      image coordinates (not screen coordinates, so it stays right while zooming); a click darkens the area outside
      of the rectangle; on release the image is cut to the rectangle (in image pixels), the result is stored as a new
      history entry named after the tool, and the overlay disappears
    * the rule "every change of the image creates a history entry" is part of the abstraction of tool and filter:
      a tool or filter reports a result together with the entry data, and the window stores both together; there is
      no way to change the image without an entry
    * filter: selecting it shows its settings (none for "Negative") and an "Apply" button below it; apply computes the
      filtered image from the current image and stores it as a new history entry
    * a filter runs on the GPU as an OpenCL kernel and has a CPU version with the same result; without an OpenCL
      platform the CPU version runs, split into stripes over all cores, and a warning with an icon appears in the
      status bar of the main window
* History
    * list entries newest first, each with the icon of its type and its name; a selection
      is only marked; nothing else
    * the name is a stored field of the history entry; the creator of the entry sets it (the filter name, the tool
      name); an empty name shows the localized name of the data kind (`original` -> "Original")
    * an entry shows the icon of its type; this feature reads and scales no thumbnail, stored thumbnails come with
      FP-006
    * edited versions are written as PNG
* Window state
    * all values above are written to the status file under the entry `imageEditorWindow`; reading and writing follow
      the rules of `MainWindowStatus` (missing or broken key -> default, logged)
    * the state is written when a window closes; with several windows open the last write wins, which is the
      intended behaviour

### Technical Requirements

* Kotlin, Gradle and MVVM FX only; a new dependency needs the approval of the user (rule `dependencies.md`)
* Skills to load: `window`, `component`, `ui-styling`, `ui-tooling`, `fx-component-lifecycle`, `icons`, `testing`,
  `fx-model`, `translation`, `project-docs`, `features`
* The window is created following the `window` skill; every part (zoom view, tab bar, tool panel, filter panel,
  history list) is a component of its own following the `component` skill, bound from outside, without project
  state of its own
* The edited image is held by the window (its view model) as a Java FX `Image`; the content is read through
  `ProjectManager.resolveContent`, never through a path
* Every image calculation stays out of the FX thread if it takes noticeable time; as long as the application has no progress
  dialog, the first version of a filter MAY run on the FX thread for the demo (see section 9)
* A filter and a tool are registered through one place each (no `if` per kind in the window); adding one is the job
  of the two commands
* Filters run on the GPU through LWJGL (core and OpenCL, natives per platform; approved by the user), with images as
  float arrays
    * EVERY filter has a kernel and a CPU version with the same result; the GPU always has precedence
    * The filter interface declares both as abstract members without a default, so a filter cannot be built with
      one of them missing; only the runtime chooses between them
    * A test runs over ALL registered filters and compares the two results, so a further filter is covered at once
    * Without an OpenCL platform or device the CPU version runs and a warning with an icon appears in the status bar
      of the main window
    * The CPU version splits the image into stripes and computes them in parallel on all available cores
* A new `HistoryEntryData` kind needs the data class, its static mapping, the JSON schema, the FX model support
  and tests, exactly as `original` has them
* Production code reads no wall clock directly (`AppClock`)
* Every text goes through the message bundles, every translation is written by the `translator` agent; every icon is
  drawn by the `icon-creator` agent and referenced through `HocalIcons` only
* Tests follow the `testing` skill; `IT` tests with TestFX for window opening, zoom, tab bars, crop, filter apply,
  state saving
* README, MkDocs, KDoc and CHANGELOG are checked; skill `window` and `features` are updated at completion

## 5. Architecture

### Modules and packages

* `lib/model` (`hocal-model`)
    * `model.project.history` - `HistoryEntry` gains the field `name`; new `HistoryEntryData` kinds `filter`
      (`FilterEntryData`: filter id, settings as a string map) and `crop` (`CropEntryData`: x, y, width, height in
      image pixels); `manifest.schema.json` gains all three
    * the write path that stores the result of a filter as a new version of a medium lives in `model.storage.internal`
      next to the media store of FP-003, exported to `hocal-fx-model` only
* `lib/fx-model` (`hocal-fx-model`)
    * `ProjectManager` gains `addHistoryEntry(medium, content, data)`: new entry with a new content, marks the project
      as modified (flag of FP-003)
    * `HistoryEntryModel` follows the new data kind
* `app/ui` (`hocal-ui`), root package `org.pcsoft.app.hocal.app`
    * `data` - the status handling is generalized: a status class per window type behind one `StatusStore`
      (`ImageEditorWindowStatus`, entry `imageEditorWindow`), the main window status stays as it is
    * `ui.window` - `ImageEditorWindow`, `ImageEditorWindowView`, `ImageEditorWindowViewModel`, FXML
    * `ui.component` - `ZoomImageView` (scroll pane, centring, zoom), `SideTabBar` (vertical icon tabs, one always
      selected), `ImageToolPanel`, `ImageFilterPanel`, `ImageHistoryPanel`; `Gallery` gains the activation event
    * `ui.component.provider.editor` (or similar) - the registration of tools and filters: `ImageToolGroup`,
      `ImageTool`, `ImageFilterGroup`, `ImageFilter` (names to be fixed in IP-03 and IP-04), `CropTool`,
      `NegativeFilter`
    * resources: bundles (English, German), icons (tool, filter, AI, history, crop, negative), FXML
* `.claude/commands` - `image-tool.md`, `image-filter.md` (project commands, files in English, console in German)
* `lib/thumbnail` is NOT built here (see section 9)

### Data flow

* Open: double click on a tile -> `Gallery` reports the medium -> `MainWindowViewModel` asks a window opener, which
  keeps the open editor windows by medium -> a window of that medium exists: it is restored and brought to the front;
  otherwise `ImageEditorWindow` is created with the medium and shown (no owner, not modal) and registered, the
  registration ends when the window closes -> its view model reads the current
  history entry through `ProjectManager.resolveContent` and decodes the image
* Zoom: `Ctrl` + wheel on the scroll pane -> `ZoomImageView` changes its zoom property inside 0.5..2.0 -> the image
  node is scaled; the content node is sized to at least the viewport so it centres
* Crop: tool toggle selected -> view model sets the active tool -> `ZoomImageView` forwards mouse events in image
  coordinates to the tool -> the tool publishes its rectangle while dragging -> an overlay darkens the outside -> on
  release the tool reports the final rectangle -> the window cuts the image, encodes it and calls
  `ProjectManager.addHistoryEntry` with `CropEntryData`
* Filter: selection in the filter panel -> settings node of the filter and "Apply" -> `ImageFilter.apply(image,
  settings)` -> result encoded -> `ProjectManager.addHistoryEntry` -> the history list and the shown image follow
* History: the history of the medium is a list of entry models -> the history panel shows the icon of the type
  and the stored name
* State: window close -> view reads bounds, dividers, selected tabs, zoom, expanded group -> `StatusStore` writes the
  status of the editor window type

## 6. Implementation Plan Overview

| ID    | Implementation Plan                  | Objective                                                                              | Dependencies              |
|-------|--------------------------------------|----------------------------------------------------------------------------------------|---------------------------|
| IP-01 | Side Tab Bar Component (COMPLETED)   | Vertical icon tab bar, one tab always selected, left, right or bottom                  | FP-002                    |
| IP-02 | Edit History Entries (COMPLETED)     | History entry `name`, data kinds `filter` and `crop`, `addHistoryEntry`, schema, FX model | FP-003                 |
| IP-03 | Tool Panel Component (COMPLETED)     | Accordion of tool groups, tool abstraction, crop tool that cuts the image              | IP-02                     |
| IP-04 | Filter Panel Component (COMPLETED)   | Accordion of filter groups, settings, Apply button, negative filter (demo)             | IP-02                     |
| IP-05 | AI Panel Component (COMPLETED)       | Empty AI panel as a component of its own                                               | FP-002                    |
| IP-06 | History Panel Component (COMPLETED)  | List with type icon and stored name, the view of the History tab                        | IP-02                     |
| IP-07 | Image View Component (COMPLETED)     | Image rendering, Ctrl + wheel zoom 50-200 %, centring, slot for overlays and tools     | FP-002                    |
| IP-08 | Editor Window Assembly (COMPLETED)   | Window that joins all components, tab bars, splitters, connections                     | IP-01 to IP-07            |
| IP-09 | Gallery Double Click And Opening     | Activation event of the gallery, opening the window from the main window               | IP-08, FP-003             |
| IP-10 | Window Status Extension (COMPLETED)  | Status of the editor window (once per window type), saving and restoring               | IP-08                     |
| IP-11 | Project Commands For Tools And Filters | Commands `image-tool` and `image-filter`                                             | IP-03, IP-04              |

## 7. Implementation Plans

### IP-01: Side Tab Bar Component (COMPLETED)

**Objective**

A vertical tab bar with icon tabs, usable on the left, the right and the bottom side.

**Scope**

* In: component `SideTabBar` bound from outside (tabs, selected tab); icon only, tooltip with the text; exactly one
  tab selected at any time; look similar to the tool windows of IntelliJ
* In: first icons (tool, filter, AI, history) through the `icon-creator`; demo; tests
* Out: the content of the tabs, splitters, saving the selection

**Affected Areas**

* `app/ui`: `ui.component`, resources (icons, bundles), demo, tests

**Dependencies**

FP-002 (completed).

**Expected Result**

* A bar with several tabs switches its selection; deselecting is impossible

**Technical Considerations**

* The icon buttons share one `ToggleGroup` that forbids deselecting
* The side (left, right, bottom) only changes the arrangement, not the behaviour

**As Built**

* Each tab button is a component of its own, `SideTabButton`, with demo and test
* All three sides are vertical bars; `BOTTOM` sits at the right edge and aligns its tabs at the bottom
* A caller keeps the selected tab in step with `bindBidirectional`; a corrected value is not written back

### IP-02: Edit History Entries (COMPLETED)

**Objective**

The result of an edit can be stored as a new history entry of a medium.

**Scope**

* In: field `name` of `HistoryEntry` (text, may be empty), schema, examples, FX model
* In: `FilterEntryData` (filter id, settings as a string map) and `CropEntryData` (x, y, width, height), static
  mapping, `manifest.schema.json`, examples
* In: `ProjectManager.addHistoryEntry(medium, name, content, data)`; write path of the media store; marks the project
  as modified; FX model of the history follows; it is the only way the content of a medium changes
* In: tests, including a round trip through a saved and re-opened file
* Out: any UI, undo, deleting an entry

**Affected Areas**

* `lib/model`, `lib/fx-model`, tests, `manifest.schema.json`, format documentation

**Dependencies**

FP-003 (media store write path, modified flag).

**Expected Result**

* A project with edited entries is written and read back with all entries and data kinds

**Technical Considerations**

* Skills `fx-model` and `features` apply; a new data kind follows the pattern of `original`
* The file format is extended; the project is not in productive use, so old files need no support and the file
  version stays `1`
* Entries of other creators (import of FP-003) may have an empty name

**As Built**

* `name` is optional in the manifest: a missing name reads as empty and an empty one is not written, so project files
  saved before stay readable
* `FilterEntryData` (`filterId`, `settings`) and `CropEntryData` are immutable value objects without FX models of their
  own (user decision, the `fx-model` skill names the exception); `HistoryEntryModel.data` holds them as a reference
* The schema allows exactly the kinds `original`, `filter` and `crop`
* Only the first entry of a history is `original`: the model validation and `addHistoryEntry` refuse a later one; the
  reference files of `ProjectFileRT` carry a filter entry as second version
* `addHistoryEntry(medium, name, content, data)` takes the content as PNG bytes and returns the model of the new entry;
  it is refused while a save, an import, a load or a move runs

### IP-03: Tool Panel Component (COMPLETED)

**Objective**

The component that shows the tools in an accordion of groups, with the crop tool that really cuts the image.

**Scope**

* In: tool group and tool abstraction (id, text key, icon, group, activation, mouse handling in image
  coordinates, optional overlay); one registration place; `ImageToolPanel` with `Accordion` and `ToggleButton` tools;
  exactly one active tool
* In: crop tool in group "General": drag creates a rectangle, the outside is darkened while dragging; on release the
  tool reports the rectangle in image pixels as a result (the overlay node is produced by the tool, hosted by IP-07)
* In: cutting the image to the rectangle, PNG encoding of the result and the `CropEntryData` of the new entry
* In: the tool abstraction reports a result only together with its entry data and name, so a tool cannot change the
  image without a history entry
* In: demo, tests, icon for crop (icon-creator), bundles
* Out: resize handles, undo, commands (IP-11)

**Affected Areas**

* `app/ui`: tool package, `ui.component`, resources, demo, tests

**Dependencies**

IP-02 (data kind `crop`).

**Expected Result**

* The panel shows group "General" with the crop toggle; the active tool is reported outward
* A drag with the crop tool ends with the cut image as result and the entry data, reported outward

**Technical Considerations**

* A tool always belongs to a group; the group is part of its declaration
* The tool reports mouse input in image coordinates, so it stays right while zooming
* A rectangle outside the image is clipped; an empty rectangle (a click) produces no result and no entry

**As Built**

* Package `ui.component.provider.editor`: `ImageOperation` and `ImageOperationGroup` are the base shared by tools and
  filters, `ImageEdit` is the result of both (name, entry data, image, PNG content)
* `ImageTool.standard()` is the registration place; a tool has no activation of its own, the panel holds the active
  tool; `release` returns the `ImageEdit`
* `RegionImageTool` follows the drag of a region; the form inside is a `RegionShape` (`RectangleShape`); with
  `keepsRegion` and no result it also serves tools that only mark a region, a selection for instance
* `CropTool` brings its own overlay and makes pixels outside of its shape transparent; `CropEntryData` names the
  region only, so another shape for the crop needs an extension of the file format
* `ImageToolPanel` derives from `ImageOperationPanel` (with `ImageOperationGroupPane` and `ImageOperationButton`),
  which the filter panel can reuse
* User decision: exactly one tool is always active, the first one from the start
* No CHANGELOG entry, because no window shows the panel yet
* Cropping at 50 % and 200 % zoom is tested with the image view (IP-07), which forwards the mouse in image pixels

### IP-04: Filter Panel Component (COMPLETED)

**Objective**

The component that shows the filters in an accordion of groups with settings and an Apply button, with the negative
filter as demonstration.

**Scope**

* In: filter group and filter abstraction (id, text key, icon, group, optional settings node and settings map, apply
  to an image); one registration place; `ImageFilterPanel` with accordion, selection, settings below the selected
  filter and an Apply button
* In: `NegativeFilter` in group "General", no settings, alpha kept; Apply reports the result, its name and its
  `FilterEntryData` outward; the filter abstraction offers no way to apply without that entry data
* In: the filter abstraction offers a kernel (GPU, LWJGL OpenCL) and a CPU version per filter; the GPU has
  precedence; the CPU version runs in parallel on all cores; the state "GPU available" is a read-only property, the
  warning with icon in the status bar of the main window is bound to it
* In: demo, tests, icons, bundles
* Out: filter preview, storing the result (IP-08), commands (IP-11)

**Affected Areas**

* `app/ui`: filter package, `ui.component`, resources, demo, tests

**Dependencies**

IP-02.

**Expected Result**

* Choosing "Negative" shows the Apply button; Apply reports the negative image

**Technical Considerations**

* Filter settings are kept as strings, so they fit the history data
* Every filter runs on the GPU first (LWJGL, OpenCL), with a parallel CPU version as fallback and a status bar
  warning with icon in the main window
* The first version may call the GPU execution from the FX thread (section 9)

**As Built**

* `ImageFilter` is an `ImageOperation` with `cpuKernel` in Kotlin and `gpuKernel`, the OpenCL C source; groups are
  the `ImageOperationGroup` of the tools, `ImageFilter.standard()` is the registration place
* Only `FilterRuntime.apply` applies a filter and returns an `ImageEdit` with `FilterEntryData`; it takes the GPU,
  else the processor, and falls back to the processor if the GPU fails
* A GPU is preferred, else any OpenCL device runs the kernels; the warning shows only without any device
* `ImageFilterPanel` with `ImageFilterList`: unlike the tools nothing is preselected; "Apply" appears with a
  selection, needs `imageProperty` and reports to `onApply`
* The new library `lib/gpu` holds everything native behind `AutoCloseable` objects (`GpuDevice`, `GpuKernel`); the
  application sees no LWJGL type
* LWJGL 3.4.3 (BSD-3-Clause, allowed by its licence URL); on Linux the library is loaded as `libOpenCL.so.1`
* The natives module `org.lwjgl.natives` is added by name; the pipeline does not run `jlink`, the image is unverified
* The pipeline installs PoCL and fails if the developer tests find no OpenCL
* Rules and documentation sources of LWJGL OpenCL are in the skill `project-docs`

### IP-05: AI Panel Component (COMPLETED)

**Objective**

The component for the AI tab, empty for now.

**Scope**

* In: `ImageAiPanel` as component of its own, no content, KDoc that names its later purpose, demo, test that it can be
  shown
* Out: any AI function

**Affected Areas**

* `app/ui`: `ui.component`, demo, tests

**Dependencies**

FP-002 (completed).

**Expected Result**

* An empty panel that a later feature fills without touching the window

**Technical Considerations**

* Very small plan; the component follows the `component` skill like every other

**As Built**

* `ImageAiPanel` is an empty `fx:root` `VBox` without content or properties, written without the component creator
* No CHANGELOG entry and no screenshot, because no window shows the panel

### IP-06: History Panel Component (COMPLETED)

**Objective**

The list of the history entries with the view of the History tab.

**Scope**

* In: `ImageHistoryPanel` with a `ListView`, a cell of type icon and name, a selectable list; the name is the stored
  name of the entry, an empty name shows the localized name of its data kind
* In: every entry shows the icon of its type
* In: demo, tests, bundles
* Out: restoring, deleting, renaming, further entry values, thumbnails (FP-006)

**Affected Areas**

* `app/ui`: `ui.component`, resources, demo, tests

**Dependencies**

IP-02.

**Expected Result**

* All entries of a medium are listed; a new entry appears without reopening

**Technical Considerations**

* No content of an entry is read or decoded in this component
* The panel is bound to the history list of the medium from outside

**As Built**

* `ImageHistoryPanel` with the properties `media` and `selectedEntry` (read-only); the newest version stands at the top
* A row is the component `ImageHistoryItem` with view and view model; the icon follows the extension (image or other)
* Below the name it says how long ago the version was created, the exact time in a tooltip; it moves on while shown
* For this the clock `AppClock` moved from `lib/model` into the new library `lib/resources`
* How often the age moves on is the setting `appearance.historyRefreshSeconds` (10 to 60, default 30), in the
  settings window under "History"; the panel takes it through `refreshIntervalProperty`, which IP-08 binds
* The list changes entry by entry, so the selection survives a new version
* Written without the component creator
* No CHANGELOG entry, because no window shows the list; the screenshot tour shows it in a window of its own

### IP-07: Image View Component (COMPLETED)

**Objective**

The component that renders the image with zoom and offers a place for logical elements.

**Scope**

* In: `ZoomImageView`: `ScrollPane`, image in the centre, `Ctrl` + wheel zoom in steps within 0.5..2.0, plain wheel
  scrolls, centring while the image is smaller than the viewport, zoom as observable property
* In: an overlay slot above the image (in image coordinates) and a hook that forwards mouse events in image
  coordinates to a given handler, so a tool can be integrated from outside
* In: failure to decode shows the existing "content cannot be displayed" icon; demo, tests
* Out: tools themselves, history, window

**Affected Areas**

* `app/ui`: `ui.component`, demo, tests

**Dependencies**

FP-002 (completed).

**Expected Result**

* The image is shown at 100 %; zoom works inside the limits; a small image stays centred

**Technical Considerations**

* Scale the node, not the image data
* Centring: the content node minimum size is bound to the viewport size
* Overlay and mouse hook are an interface, the view knows no tool
* Only the primary mouse button is forwarded; a crop drag at 50 % and 200 % zoom is tested here

**As Built**

* `ZoomImageView` is a `ScrollPane` with the properties `image`, `zoom` and `interaction`; zoom steps are 50, 75,
  100, 125, 150, 175 and 200 %, a written value is limited to this range
* The picture is centred by `fitToWidth` and `fitToHeight`, without a binding to the size of the viewport
* Overlay and mouse hook are one interface, `ImageInteraction`; the window wraps the active tool in it
* Written without the component creator
* No CHANGELOG entry, because no window shows the view; the screenshot tour shows it in a window of its own

### IP-08: Editor Window Assembly (COMPLETED)

**Objective**

Create the window and join all components.

**Scope**

* In: `ImageEditorWindow` following the `window` skill: no owner, not modal, task bar entry, icons, title
  `<medium name> - Hocal AI`, minimum size; its properties are asked from the user as the skill demands
* In: layout: `SplitPane` left | image | right, vertical `SplitPane` top | bottom in the right column; tab bars from
  IP-01 with tool panel (left), filter and AI panel (right top), history panel (right bottom)
* In: connections: current image from the content of the newest entry; active tool to the image view; the result of
  a tool and Apply of a filter to `ProjectManager.addHistoryEntry` and the shown image; history list to the entries of
  the medium
* In: the one place that stores an edit: whatever changes the image goes through it and always adds a history entry
* In: `module-info.java`, `IT` tests of the flows (crop drag, filter apply, history entry appears, tabs, zoom)
* Out: opening from the gallery (IP-09), saving the state (IP-10)

**Affected Areas**

* `app/ui`: `ui.window`, resources, `module-info.java`, tests

**Dependencies**

IP-01 to IP-07.

**Expected Result**

* The window can be created for a medium and works completely, with default sizes and positions

**Technical Considerations**

* The components stay unaware of each other; only the view and the view model of the window connect them
* An owner would hide the window from the task bar on some systems

**As Built**

* 1200 x 800, at least 900 x 600, resizable, application icon, centered over the window it is opened from by
  `centerOver`
* Filters, AI, tools and history are joined by the view; `ImageToolInteraction` wraps the active tool
* The sides are narrow by default (dividers at 0.13 and 0.85)
* Editing is locked while the project is saved, loaded or changed
* Written without the window creator
* No CHANGELOG entry, because nothing opens the window yet

### IP-09: Gallery Double Click And Opening

**Objective**

A double click on an image tile opens the editor window.

**Scope**

* In: activation event of `Gallery` and `GalleryItem` for media of an image type; the main window reacts and opens
  the editor window for that medium
* In: a registry of the open editor windows by medium, held by the main window side; a second double click on an
  open medium restores (if minimized) and brings its window to the front and focuses it, and creates no window; the
  entry leaves the registry when its window closes
* In: a medium that leaves the project (it or its folder is deleted, or it is replaced by a move or a paste) closes
  its editor window at once, without a question of its own
* In: the confirmation before such a delete or replace says in addition that the medium, or a medium of the folder,
  is open right now; texts in the bundles, translations by the `translator` agent
* In: a warning dialog (skill `dialog`) for "New", "Open" and closing the main window while editor windows are open,
  with the buttons "Yes" and "No"; texts in the bundles, translations by the `translator` agent
* In: closing the main window: the warning first, then the unsaved-changes question of FP-003; only when both allow
  it and the main window really closes, every registered editor window is closed too
* In: after the warning is confirmed and the unsaved-changes question of FP-003 is answered with save or discard, and
  once the project is replaced, every registered editor window is closed; cancel and a failed "Open" keep them
* In: `IT` tests: image opens, other types do not, two different media open two windows, the same medium opens only
  one window and brings it to the front, a medium can be opened again after its window was closed, the warning appears
  only while editor windows are open, going on closes all of them, cancel keeps them, a failed "Open" keeps them;
  quitting with editor windows open warns, "No" keeps everything, "Yes" closes the editors and the main window
* Out: anything inside the editor window

**Affected Areas**

* `app/ui`: `ui.component`, `ui.window`, tests, README, MkDocs, CHANGELOG

**Dependencies**

IP-08, FP-003 (real image, gallery selection, dialogs, unsaved-changes question).

**Expected Result**

* A double click opens a separate window in the task bar; a second one on the same medium brings that window forward

**Technical Considerations**

* The gallery only reports; opening a window is the job of the window above it
* The decision "image" is the same as the one of the media preview provider

### IP-10: Window Status Extension (COMPLETED)

**Objective**

Save and restore the state of the editor window once per window type.

**Scope**

* In: `StatusStore` handles several window types; `ImageEditorWindowStatus` under the entry `imageEditorWindow`: bounds,
  maximized, divider positions of the three splitters, selected tab per bar, zoom, expanded accordion groups
* In: written on close, read on open; the last closed window wins; tolerant reading as `MainWindowStatus`
* In: tests of reading, writing, broken values, keys of other windows untouched, last-writer-wins with two windows
* Out: per-window or per-medium state

**Affected Areas**

* `app/ui`: `data`, `ui.window`, tests

**Dependencies**

IP-08.

**Expected Result**

* The next editor window opens as the last one was closed; the main window state is unchanged

**Technical Considerations**

* The main window API and tests keep working or are migrated in the same plan

**As Built**

* Delivered together with IP-08
* One tab is remembered (upper bar on the right), the other bars have one tab only
* A panel shows at most one group, so one open group per panel is remembered
* A remembered position wins over `centerOver`
* `NormalBounds` holds the remembered place for the main window and the editor window
* No CHANGELOG entry and no MkDocs page, because nothing opens the window yet

### IP-11: Project Commands For Tools And Filters

**Objective**

Commands that tell how a further tool and a further filter are added.

**Scope**

* In: `.claude/commands/image-tool.md` and `.claude/commands/image-filter.md`: what it is, where it is placed, how
  the group and registration are declared, icon and bundle rules, skills to load, tests needed
* In: both commands state the rule that every change of the image creates a history entry and how a tool or filter
  fulfils it
* In: `image-filter.md` states the rule that every filter has a kernel for the GPU and a CPU version, both
  required by the filter interface, and that the comparison test over all filters covers the new one
* In: the two commands name the crop tool and the negative filter as examples; rules and skills that must name them
  are adjusted
* Out: new tools or filters

**Affected Areas**

* `.claude/commands`, `.claude/rules` or `.claude/skills` where they refer to commands

**Dependencies**

IP-03, IP-04.

**Expected Result**

* A new tool or filter can be added by calling one command

**Technical Considerations**

* Written from what was really built, in English; the console output of the commands is German

## 8. Dependency Graph

```
FP-002 (completed)
├── IP-01 Side Tab Bar Component (COMPLETED)
├── IP-05 AI Panel Component (COMPLETED)
└── IP-07 Image View Component (COMPLETED)
FP-003
└── IP-02 Edit History Entries (COMPLETED)
    ├── IP-03 Tool Panel Component (COMPLETED)
    ├── IP-04 Filter Panel Component (COMPLETED)
    └── IP-06 History Panel Component (COMPLETED)

IP-01 + IP-03 + IP-04 + IP-05 + IP-06 + IP-07 ──> IP-08 Editor Window Assembly (COMPLETED)
IP-08 ──> IP-10 Window Status Extension (COMPLETED)
IP-08 + FP-003 ──> IP-09 Gallery Double Click And Opening
IP-03 + IP-04 ──> IP-11 Project Commands For Tools And Filters
```

IP-01, IP-02, IP-05 and IP-07 start in parallel; IP-03, IP-04 and IP-06 follow IP-02;
IP-09 and IP-10 run in parallel after IP-08; IP-11 can start once IP-03 and IP-04 are done.

## 9. Risks and Open Questions

### Decisions Of The User

* The crop tool cuts the image and creates a history entry
* Every operation that changes the image creates a history entry, always
* Selecting a history entry only marks it
* The name of a history entry is a stored field of `HistoryEntry`
* The history list shows type icons and does not wait for FP-006, which adds the stored thumbnails afterwards
* Apply of a filter and the crop set the unsaved-changes flag
* A medium that is already open in an editor window is never opened a second time; its window comes to the front
* "New" and "Open" close every open editor window, after a warning in which the user chooses to go on or to cancel
* Closing the main window warns while editor windows are open ("Really quit?"); on "Yes" every editor window is closed
  with it

### Open Questions

* Removing a single medium from the project while its editor is open: FP-003 has no such operation; to be decided
  when a feature adds it
* Crop on release: the user described "the area stays" - read here as the image being cut at once; there is no undo
  before a later feature

### Risks

* Zoom and centring inside a `ScrollPane` are known to be fiddly (viewport size bindings, scroll bars flicker);
  to be solved and tested in IP-07
* A filter on a large image takes time on the FX thread; accepted for the demo, to be moved when FP-003 or a later
  feature has a progress concept
* A CI machine has no GPU; the kernel test runs only where an OpenCL platform exists (software OpenCL on the CI
  machine is a pipeline change, to be agreed)
* New `HistoryEntryData` kinds and the field `name` extend the file format; the file version stays `1`, no old file is
  supported
* The status file grows with every window type; keys must stay stable

### Assumptions

* The icons of the tabs and tools are new files drawn by the `icon-creator`
* Window properties not named in the request (minimum size, icon) are decided in IP-08 with the user
* The name of an entry is written in the UI language at the time of its creation
* Edited versions are written as PNG

## 10. Feature Completion Criteria

* [ ] A double click on an image tile opens a separate non-modal editor window that shows in the task bar; other media
  types do nothing
* [ ] A medium that is already open is not opened again; its window comes to the front
* [ ] "New" and "Open" warn while editor windows are open and, if the user goes on, close all of them
* [ ] Closing the main window warns while editor windows are open and, if the user confirms, closes them all
* [ ] The image is shown in a `ScrollPane`; `Ctrl` + wheel zooms between 50 % and 200 %; a smaller image stays centred
* [ ] Left, right and bottom show vertical icon tab bars; one tab per bar is always selected
* [ ] Each side is resizable by a splitter; between the top and the bottom area of the right column is a splitter
* [ ] The crop tool in group "General" darkens the outside while dragging and cuts the image on release, adding a history entry
* [ ] The negative filter in group "General" shows an Apply button and adds a history entry when applied; no operation changes the image without an entry
* [ ] Tools and filters are shown in an accordion of groups; the tab "AI" is empty
* [ ] The history list shows the icon of the type and the stored name per entry and can be selected
* [ ] Window state, divider positions, selected tabs and zoom are saved once for the window type; the last closed
  window wins
* [ ] The commands `image-tool` and `image-filter` exist and describe how to add a tool and a filter
* [ ] Every text exists in English and German; every icon is reachable only through `HocalIcons`
* [ ] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the skills `window` and
  `features` are up to date
