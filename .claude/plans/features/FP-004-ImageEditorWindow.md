# Feature Plan: Image Editor Window

## 1. Objective

An image medium of the gallery opens in a window of its own by a double click. The window shows the image large and
zoomable in its centre and offers editing options in vertical tab bars on its left, right and bottom side. This
feature builds the frame (window, zoom, tab bars, splitters, saved window state) and one demonstrative content per
area; it does not build the finished editor:

* left: tab "Tools" with a crop tool (demo), grouped in an accordion
* right top: tab "Filters" with a negative filter (demo), grouped in an accordion, and an empty tab "AI"
* right bottom: tab "History" with a list of the history entries (thumbnail and name only)
* two project commands (`.claude/commands`) that describe how a further tool and a further filter are added

## 2. Current State

* FP-001 and FP-002 are completed (see `.claude/skills/features/`), FP-003 is IN PROGRESS
    * FP-003 adds `ProjectManager.resolveContent(historyEntry)` (decrypted content as a stream), the real image in
      gallery tile and preview, and the gallery selection; this feature builds on those
* `Gallery` / `GalleryItem` (`app/ui`, `ui.component`) show one tile per medium; no activation (double click) event
* `HistoryEntry` carries `id`, `extension`, `created` and `data`; the only `HistoryEntryData` kind is `original`
  (static `@JsonTypeInfo` mapping, `manifest.schema.json` describes it); there is no name and no other kind
* `MainWindow` is the only window; its state (bounds, maximized, divider position) is kept by `StatusStore` and
  `MainWindowStatus` in `app/ui` (`data`), a properties file with keys `window.main.*`; both classes are written
  for the main window only
* `Stage` of the main window has no owner and is not modal; no second window exists yet, no tab bar, no accordion,
  no zoomable view
* `lib/thumbnail` is named in the architecture rules but does not exist yet
* ControlsFX is available (`SegmentedButton`, `StatusBar` used)

## 3. Target State

* A double click on an image tile of the gallery opens the image editor window of that medium; media of every other
  type do nothing on a double click
* The window is not modal, has no owner (so it appears in the task bar of its own) and may be open several times,
  once per medium or even several times for the same medium
* Centre: the current image in a `ScrollPane`; `Ctrl` + mouse wheel zooms between 50 % and 200 %; the image stays
  centred while it is smaller than the viewport
* Left, right and bottom: vertical tab bars with an icon instead of text (tooltip with the text); one tab of a bar is
  ALWAYS selected; each side has a splitter to resize its content
    * left: one tab, "Tools"
    * right: top bar with "Filters" and "AI", bottom bar with "History"; a splitter between top and bottom area
* "Tools": accordion of tool groups, tool = toggle button; group "General" holds "Crop"; an active crop tool lets
  the user drag a rectangle on the image; the rest of the image is darkened, the rectangle stays after release
* "Filters": accordion of filter groups; selecting a filter shows its settings below it and an "Apply" button;
  group "General" holds "Negative" (no settings); apply creates a new history entry
* "AI": empty
* "History": list of the history entries of the medium, each with a small thumbnail and a name; selectable; no
  other function
* Every state value of the window (bounds, maximized, divider positions, selected tab per bar, zoom factor,
  expanded accordion group) is saved ONCE for the window type, not per window instance: the window that is closed
  last wins; the next window opens with it

## 4. Requirements

### Functional Requirements

* Opening
    * double click on a tile of a medium with an image extension (the same decision the media preview provider makes)
      opens the editor for that medium; the gallery reports the activation outward like its other state, it does not
      open windows itself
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
      of the rectangle; after release the rectangle stays; this feature does not cut the image (see section 9)
    * filter: selecting it shows its settings (none for "Negative") and an "Apply" button below it; apply computes the
      filtered image from the current image and stores it as a new history entry
* History
    * list entries newest first or oldest first (decided in IP-08), each with a thumbnail and a name; a selection is
      visible; nothing else
    * the name comes from the data kind of the entry (`original` -> "Original", a filter entry -> the filter name)
* Window state
    * all values above are written to the status file under keys `window.image-editor.*`; reading and writing follow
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
* Every image calculation stays out of the FX thread if it takes noticeable time; as long as FP-003 has no progress
  dialog, the first version of a filter MAY run on the FX thread for the demo (see section 9)
* A filter and a tool are registered through one place each (no `if` per kind in the window); adding one is the job
  of the two commands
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
    * `model.project.history` - new `HistoryEntryData` kind `filter` (`FilterEntryData`: filter id, settings as a
      string map); `manifest.schema.json` gains it
    * the write path that stores the result of a filter as a new version of a medium lives in `model.storage.internal`
      next to the media store of FP-003, exported to `hocal-fx-model` only
* `lib/fx-model` (`hocal-fx-model`)
    * `ProjectManager` gains `addHistoryEntry(medium, content, data)`: new entry with a new content, marks the project
      as modified (flag of FP-003)
    * `HistoryEntryModel` follows the new data kind
* `app/ui` (`hocal-ui`), root package `org.pcsoft.app.hocal.app`
    * `data` - the status handling is generalized: a status class per window type behind one `StatusStore`
      (`ImageEditorWindowStatus`, keys `window.image-editor.*`), the main window status stays as it is
    * `ui.window` - `ImageEditorWindow`, `ImageEditorWindowView`, `ImageEditorWindowViewModel`, FXML
    * `ui.component` - `ZoomImageView` (scroll pane, centring, zoom), `SideTabBar` (vertical icon tabs, one always
      selected), `ImageToolPanel`, `ImageFilterPanel`, `ImageHistoryPanel`; `Gallery` gains the activation event
    * `ui.component.provider.editor` (or similar) - the registration of tools and filters: `ImageToolGroup`,
      `ImageTool`, `ImageFilterGroup`, `ImageFilter` (names to be fixed in IP-05 and IP-07), `CropTool`,
      `NegativeFilter`
    * resources: bundles (English, German), icons (tool, filter, AI, history, crop, negative), FXML
* `.claude/commands` - `image-tool.md`, `image-filter.md` (project commands, files in English, console in German)
* `lib/thumbnail` is NOT built here (see section 9)

### Data flow

* Open: double click on a tile -> `Gallery` reports the medium -> `MainWindowViewModel` asks a window opener ->
  `ImageEditorWindow` is created with the medium and shown (no owner, not modal) -> its view model reads the current
  history entry through `ProjectManager.resolveContent` and decodes the image
* Zoom: `Ctrl` + wheel on the scroll pane -> `ZoomImageView` changes its zoom property inside 0.5..2.0 -> the image
  node is scaled; the content node is sized to at least the viewport so it centres
* Crop: tool toggle selected -> view model sets the active tool -> `ZoomImageView` forwards mouse events in image
  coordinates to the tool -> the tool publishes its rectangle -> an overlay darkens the outside
* Filter: selection in the filter panel -> settings node of the filter and "Apply" -> `ImageFilter.apply(image,
  settings)` -> result encoded -> `ProjectManager.addHistoryEntry` -> the history list and the shown image follow
* History: the history of the medium is a list of entry models -> the history panel shows thumbnail and name
* State: window close -> view reads bounds, dividers, selected tabs, zoom, expanded group -> `StatusStore` writes the
  status of the editor window type

## 6. Implementation Plan Overview

| ID    | Implementation Plan                  | Objective                                                                      | Dependencies   |
|-------|--------------------------------------|--------------------------------------------------------------------------------|----------------|
| IP-01 | Window Status Generalization         | Status store for several window types, status of the image editor window       | FP-002         |
| IP-02 | Editor Window And Opening            | Gallery activation, empty non-modal editor window with title and saved bounds  | IP-01, FP-003  |
| IP-03 | Zoomable Image View                  | Image in the centre, Ctrl + wheel zoom 50-200 %, centring                      | IP-02          |
| IP-04 | Side Tab Bars And Splitters          | Vertical icon tab bars left, right, bottom, splitters, empty AI tab, saved state | IP-02        |
| IP-05 | Tool Framework And Crop Tool         | Accordion of tool groups, toggle tool, crop demo, command `image-tool`         | IP-03, IP-04   |
| IP-06 | Edit History Entries                 | `filter` data kind, `addHistoryEntry`, schema, FX model                        | FP-003         |
| IP-07 | Filter Framework And Negative Filter | Accordion of filter groups, settings and apply, negative demo, command `image-filter` | IP-03, IP-04, IP-06 |
| IP-08 | History Panel                        | List with thumbnail and name for the history entries                           | IP-04, IP-06   |

## 7. Implementation Plans

### IP-01: Window Status Generalization

**Objective**

Let the status file hold the state of more than one window type, without changing the main window behaviour.

**Scope**

* In: `StatusStore` loads and saves a status per window type; `ImageEditorWindowStatus` with its keys and defaults
  (bounds, maximized, divider positions of the three splitters, selected tab per bar, zoom, expanded group)
* In: tests for reading, writing, broken values, keys of other windows staying untouched
* Out: the window itself, any UI

**Affected Areas**

* `app/ui`: `data`, tests

**Dependencies**

FP-002 (completed).

**Expected Result**

* The main window state is saved exactly as before; the editor status can be read and written beside it

**Technical Considerations**

* `StatusStore` today knows only `MainWindowStatus`; keep its tolerance (never throws, defaults on error)
* the existing main window API and tests must keep working or be migrated in the same plan

### IP-02: Editor Window And Opening

**Objective**

Open an empty, correctly behaving image editor window by a double click on an image tile.

**Scope**

* In: activation event of `Gallery` and `GalleryItem` (double click, image media only); the window opener in the
  main window; `ImageEditorWindow` following the `window` skill: no owner, not modal, task bar entry, icons, title
  `<medium name> - Hocal AI`, minimum size, bounds from the status of IP-01, written on close
* In: `module-info.java` opens the new packages
* In: `IT` tests: double click opens, other media do not, two windows may exist, bounds are restored
* Out: image display, tab bars, tools

**Affected Areas**

* `app/ui`: `ui.component` (gallery), `ui.window`, `module-info.java`, bundles, tests

**Dependencies**

IP-01, FP-003 (real image media, selection in the gallery).

**Expected Result**

* A double click on an image tile shows a separate window in the task bar; it remembers its size and position

**Technical Considerations**

* The window properties (title, modal, size, position, fixed size, icon) are asked from the user as the `window`
  skill demands; the values of section 3 are the starting answer
* An owner would hide the window from the task bar on some systems; the stage therefore has none
* The gallery only reports; opening a window is the job of the window above it

### IP-03: Zoomable Image View

**Objective**

Show the current image large in the centre with zoom and centring.

**Scope**

* In: component `ZoomImageView` (`ScrollPane` with a content node); `Ctrl` + wheel zoom in steps within 0.5..2.0;
  centring while the image is smaller than the viewport; zoom is an observable property
* In: the view model of the window reads the content of the current history entry and gives the `Image`
* In: tests of the zoom limits, the steps, centring and plain wheel scrolling; a demo in the `demo` source set
* Out: tools, overlays, history

**Affected Areas**

* `app/ui`: `ui.component`, `ui.window`, demo, tests

**Dependencies**

IP-02.

**Expected Result**

* The image is shown at 100 %; zoom works inside the limits; a small image stays in the centre at every size

**Technical Considerations**

* Scale the node, not the image data, so edits stay in image pixels
* The usual centring in a `ScrollPane`: the content node minimum size is bound to the viewport size
* Keep the cursor position stable while zooming if it is cheap, otherwise keep the viewport centre
* An image that cannot be decoded shows the existing "content cannot be displayed" icon

### IP-04: Side Tab Bars And Splitters

**Objective**

Build the three vertical tab bars with their splitters and the saved layout; the AI tab stays empty.

**Scope**

* In: component `SideTabBar` (icon only, tooltip, vertical, left or right edge, exactly one tab always selected);
  layout with a `SplitPane` left | centre | right and a vertical `SplitPane` top | bottom in the right column
* In: placeholder content for "Tools", "Filters", "History"; "AI" without any content
* In: divider positions and selected tabs are saved through IP-01
* In: first icons for tool, filter, AI, history (icon-creator)
* Out: the content of the tabs

**Affected Areas**

* `app/ui`: `ui.component`, `ui.window`, resources (FXML, bundles, icons), tests

**Dependencies**

IP-02.

**Expected Result**

* The window shows left tab "Tools", right top tabs "Filters" and "AI", right bottom tab "History"; dividers move
  and are remembered; there is never a bar without a selected tab

**Technical Considerations**

* Rule `ui-styling` applies to the sizes and the bindings; a tab bar is a component bound from outside
* A tab bar is a selection model of its own (the icon buttons in one `ToggleGroup` that forbids deselecting)
* Collapsing a side by moving a divider to the edge is not a requirement of this feature

### IP-05: Tool Framework And Crop Tool

**Objective**

Give the tool tab its accordion, a tool abstraction and the demonstrative crop tool, plus the command that adds
further tools.

**Scope**

* In: tool group, tool (id, text key, icon, group, activation, mouse handling in image coordinates); one registration
  place; `ImageToolPanel` with `Accordion` and `ToggleButton` tools; the crop tool in group "General"
* In: overlay on the image: area outside the rectangle darkened while the rectangle exists
* In: `.claude/commands/image-tool.md`: says what a tool is, where it is placed, how its group and registration are
  declared, which skills apply, which tests it needs
* Out: cutting the image, handles for resizing the rectangle, undo

**Affected Areas**

* `app/ui`: tool package, `ui.component`, resources, tests; `.claude/commands`

**Dependencies**

IP-03, IP-04.

**Expected Result**

* The crop toggle activates the tool; dragging on the image draws the rectangle with a darkened outside; after
  release the rectangle stays; zooming keeps it on the same image area

**Technical Considerations**

* Exactly one tool is active; a second toggle deactivates the first
* The command is written after the first tool exists, from what was really built, and is in English
* The group is part of the tool declaration; a tool without a group is not possible

### IP-06: Edit History Entries

**Objective**

Make it possible to store the result of an edit as a new history entry of a medium.

**Scope**

* In: `FilterEntryData` (filter id, settings as a map), static mapping, `manifest.schema.json`, examples and tests
* In: `ProjectManager.addHistoryEntry(medium, content, data)`; write path of the media store; marks the project as
  modified; the FX model of the history follows
* In: tests of a round trip through a saved and re-opened file
* Out: any UI, undo, deleting an entry

**Affected Areas**

* `lib/model`, `lib/fx-model`, tests, `manifest.schema.json`, README of the format

**Dependencies**

FP-003 (media store write path, modified flag).

**Expected Result**

* A project with edited entries is written and read back with all entries and their data kinds

**Technical Considerations**

* Skill `fx-model` and `features` (FP-001) apply; a new data kind follows the pattern of `original`
* The schema stays the normative description of the format; the file version is checked against the rule of FP-001

### IP-07: Filter Framework And Negative Filter

**Objective**

Give the filter tab its accordion, the filter abstraction with settings, the demonstrative negative filter and the
command that adds further filters.

**Scope**

* In: filter group, filter (id, text key, icon, group, optional settings node and settings map, apply to an image);
  one registration place; `ImageFilterPanel` with accordion, selection, settings below the selection, "Apply" button
* In: `NegativeFilter` in group "General" without settings; apply stores the result through IP-06
* In: `.claude/commands/image-filter.md`, written like the command of IP-05
* Out: preview of a filter, several settings kinds beyond what the demo needs, running in the background

**Affected Areas**

* `app/ui`: filter package, `ui.component`, resources, tests; `.claude/commands`

**Dependencies**

IP-03, IP-04, IP-06.

**Expected Result**

* Choosing "Negative" shows an Apply button; apply shows the negative image and adds a history entry of kind
  `filter`

**Technical Considerations**

* Filter settings are saved in the history data as strings, so a later feature can repeat or change a step
* Alpha is kept unchanged by the negative filter

### IP-08: History Panel

**Objective**

Show the history of the medium as a list with thumbnail and name.

**Scope**

* In: component `ImageHistoryPanel`, a `ListView` with a cell of thumbnail and name; selectable; the name from the
  data kind of the entry (`original`, `filter`)
* In: thumbnails decoded in a small size from the content of each entry
* Out: restoring an entry, deleting, renaming, further values of the entries

**Affected Areas**

* `app/ui`: `ui.component`, resources, tests

**Dependencies**

IP-04, IP-06.

**Expected Result**

* The panel shows all entries of the medium; a new entry from a filter appears without reopening the window

**Technical Considerations**

* Thumbnails are loaded lazily and cached per entry id while the window is open; see section 9 for `lib/thumbnail`

## 8. Dependency Graph

```
FP-002 (completed)
└── IP-01 Window Status Generalization
    └── IP-02 Editor Window And Opening              (also needs FP-003)
        ├── IP-03 Zoomable Image View
        └── IP-04 Side Tab Bars And Splitters
FP-003
└── IP-06 Edit History Entries                       (parallel to IP-01..IP-04)

IP-03 + IP-04  ──> IP-05 Tool Framework And Crop Tool
IP-03 + IP-04 + IP-06 ──> IP-07 Filter Framework And Negative Filter
IP-04 + IP-06  ──> IP-08 History Panel
```

IP-03 and IP-04 run in parallel; IP-05, IP-07 and IP-08 run in parallel after their prerequisites.

## 9. Risks and Open Questions

### Open Questions (to be answered by the user)

* Crop: should the tool only draw the rectangle (as written in the request), or should it also cut the image and
  add a history entry (this would need a second data kind besides `filter`)? Assumption: only the rectangle
* History selection: does selecting an entry show that version in the centre? Assumption: no, the selection is
  only visible; the centre always shows the newest entry
* Name of a history entry: `HistoryEntry` has no name field. Assumption: the name is derived from the data kind
  (and the filter name); no new stored field
* Thumbnails: the architecture names `lib/thumbnail`, which does not exist. Assumption: this feature scales the
  images itself inside `app/ui`; building `lib/thumbnail` is a later feature
* Apply is the first edit that changes the project: the unsaved-changes flag of FP-003 is set; confirmed as wanted?
* The editor opens the medium of the selection of the gallery; may the same medium be opened twice? Assumption: yes

### Risks

* FP-003 is not finished; IP-02 and IP-06 cannot start before `resolveContent`, the modified flag and the media store
  write path exist
* Zoom and centring inside a `ScrollPane` are known to be fiddly (viewport size bindings, scroll bars flicker);
  to be solved and tested in IP-03
* A filter on a large image takes time on the FX thread; accepted for the demo, to be moved when FP-003 or a later
  feature has a progress concept
* A new `HistoryEntryData` kind extends the file format: older programs cannot read such files (FP-001 has no
  fallback for unknown kinds)
* The status file grows with every window type; keys must stay stable

### Assumptions

* The icons of the tabs and tools are new files drawn by the `icon-creator`
* Window properties not named in the request (minimum size, icon) are decided in IP-02 with the user

## 10. Feature Completion Criteria

* [ ] A double click on an image tile opens a separate non-modal editor window that shows in the task bar; other media
  types do nothing
* [ ] The image is shown in a `ScrollPane`; `Ctrl` + wheel zooms between 50 % and 200 %; a smaller image stays centred
* [ ] Left, right and bottom show vertical icon tab bars; one tab per bar is always selected
* [ ] Each side is resizable by a splitter; between the top and the bottom area of the right column is a splitter
* [ ] The crop tool in group "General" draws a rectangle by dragging and darkens the outside; the rectangle stays
* [ ] The negative filter in group "General" shows an Apply button and adds a history entry when applied
* [ ] Tools and filters are shown in an accordion of groups; the tab "AI" is empty
* [ ] The history list shows thumbnail and name per entry and can be selected
* [ ] Window state, divider positions, selected tabs and zoom are saved once for the window type; the last closed
  window wins
* [ ] The commands `image-tool` and `image-filter` exist and describe how to add a tool and a filter
* [ ] Every text exists in English and German; every icon is reachable only through `HocalIcons`
* [ ] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the skills `window` and
  `features` are up to date
