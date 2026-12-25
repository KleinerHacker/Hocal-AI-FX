# Feature Plan: Application Settings

## 1. Objective

The application gets persistent settings, a window to change them, and a "File" menu that makes use of them:

* the settings are stored as YAML, ordered by category ("General", "Appearance") and described by a JSON Schema
* recently opened and recently saved project files are remembered; tile size and hover zoom of the gallery can be chosen
* a settings window edits the settings by category
* the "File" page of the ribbon gets the pages "New" (templates), "Open" and "Save" (with recent entries) and the small
  direct actions "Settings" and "Exit" at its bottom

## 2. Current State

* `app/ui`, package `data`: `AppHome` (folder `.hocal-ai` in the home directory of the user), `StatusStore` and
  `MainWindowStatus` (`status.properties`: bounds and divider of the main window). There are no settings
* `StatusStore` never throws to its caller, falls back to defaults, logs problems and writes atomically through a
  temporary file
* YAML is read and written with Jackson 3 in `lib/model` only (`ManifestReader`, `ManifestWriter`), described by
  `manifest.schema.json`, which the tests validate against; `app/ui` has no dependency on the YAML format
* Gallery tiles have the fixed size 132 x 142 (`GalleryView.ITEM_WIDTH`, `ITEM_HEIGHT`) and grow under the mouse by the
  constant factor 1.25 (`GalleryItemView.HOVER_SCALE`), a scale transform on the tile
* The main window uses the ribbon of PaneliumFX 0.5.1. Its "File" page (`FXBackstageMenuPane`) has ONE entry
  "Project" with the plain buttons "New", "Open", "Save", "Save As" and "Exit"
* `FXBackstageMenuPane` offers `items` (entry with icon, text and `content` page) and `quickActions`, a list of icon-only
  `FXBackstageQuickAction` entries with an `onAction` callback in the footer below the entries
* "New" calls `ProjectManager.reset()`, which starts an empty project; there is no way to start with folders
* `HocalDialog` offers the file choosers; none of them can be told a start directory from outside
* `HocalIcon` always loads the 32 px file; there are no larger icons except the application icon
* The only media type with a real preview is the image; the documentation names images and videos as media

## 3. Target State

* `.hocal-ai/settings.yaml` holds the settings, `settings.schema.json` describes it normatively
* One observable settings object is shared by the whole application; every consumer is bound to it, so a change is
  visible at once and without a restart
* Opening and saving a project updates the lists of recent files
* The settings window shows the categories on the left and the content of the selected one on the right; "OK" applies
  and stores the changes, "Cancel" and the close button discard them
* The "File" page has the entries "New", "Open" and "Save", each with a page, and the direct actions "Settings" and
  "Exit" at the bottom

## 4. Requirements

### Functional Requirements

* Settings file, ordered by category

  ```yaml
  general:
    openRecent:
      - /home/user/projects/holiday.hai
    recentlySaved:
      - /home/user/projects/holiday.hai
    maxOpenRecent: 10
  appearance:
    tileScale: 1.0
    hoverZoom: 1.25
  ```

  | Key | Meaning | Default | Range |
  |-----|---------|---------|-------|
  | `general.openRecent` | fully qualified names of the opened and the saved files, newest first | empty | up to `maxOpenRecent` |
  | `general.recentlySaved` | fully qualified names of the saved files, newest first | empty | up to `maxOpenRecent` |
  | `general.maxOpenRecent` | largest number of remembered files per list; 0 remembers none | 10 | 0 or more, no upper limit |
  | `appearance.tileScale` | scale factor of a gallery tile | 1.0 | 0.75 to 1.25 |
  | `appearance.hoverZoom` | zoom factor of the tile under the mouse | 1.25 | 1.0 to 1.5 |

* Recent files
    * a successful "Open" puts the file at the front of `openRecent`, a successful "Save" or "Save As" at the front of
      `recentlySaved` AND of `openRecent`, so a project that was only saved is offered by the page "Open" as well
    * the path is compared with the entries of the list: a file that is listed already moves to the front and is never
      listed twice; a failed or cancelled operation changes nothing
    * a lower maximum shortens both lists at once
* Gallery
    * the layout size of a tile is its base size multiplied by `tileScale`
    * the size under the mouse is base size x `tileScale` x `hoverZoom`, so the zoom stays in proportion to the tile
    * with both defaults the gallery looks exactly as it does today
* Settings window
    * tool window: only a close button (X), no minimize and no maximize; buttons "OK" and "Cancel"
    * left: list of the categories; right: content of the selected category; "General" is selected at first
    * "General": the maximum number of recent files as a text field that accepts whole numbers from 0 on only, without an
      upper limit, and a button that clears the recent files; the lists themselves are NOT shown
    * "Appearance": one slider for the tile size and one for the hover zoom, each showing its value
* "File" page, entry "New"
    * list of templates; an entry is 150 px high with an icon of 128 px, beside it the name in bold and larger type and
      below it a detailed description in normal type that says what is special about the template
    * template "Empty project": what "New" does today
    * template "Structured by media type": the project root holds one folder per media type, "Images" and
      "Videos", named in the language of the user interface
* "File" page, entry "Open"
    * top: button "Browse", 128 px large with an icon of 64 px, opens the file chooser
    * separator, below it the list of `openRecent`; an entry is 64 px high with an icon of 48 px, beside it the name in
      bold and below it the fully qualified path in normal type; a click opens the file
* "File" page, entry "Save"
    * top: buttons "Save" (writes without a question, as today) and "Browse" ("Save As"), 128 px large with an icon of 64 px
    * separator, below it the folders of `recentlySaved` and `openRecent`, merged and without duplicates; an entry is
      64 px high with an icon of 48 px, beside it the name of the last folder of the path in bold and below it the
      fully qualified path of the folder in normal type
    * a click opens the "Save As" chooser, which starts in this folder
* "File" page, bottom: the icon-only direct actions "Settings" (opens the settings window) and "Exit" (ends the
  application the known way, with the questions about unsaved changes and running operations)

### Technical Requirements

* Kotlin, Gradle and MVVM FX only; the settings live in `app/ui`, package `data`, beside the status
* New dependencies of `app/ui`, both already used by `lib/model` in the same version and approved by the user
    * `tools.jackson.dataformat:jackson-dataformat-yaml`
    * `com.networknt:json-schema-validator`, tests only
* The store follows `StatusStore`: it never throws to its caller; a missing file gives the defaults; a missing, unusable
  or out-of-range value gives its default or is limited, and is logged; writing is atomic
* Tests and demos NEVER touch the settings file of the user: the file is replaceable like that of `MainWindow`
* The existing rules for unsaved changes, passwords and running operations (`ui-async`) apply unchanged to templates and
  recent entries; one flow per action, no second one for the recent entries
* Everything visible is defined in FXML and has its text in the bundles; translations through the `translator` agent
* Icons are drawn by the `icon-creator` agent and named `<name>@<size>.png`
* Skills to load: `features`, `ui-styling`, `ui-tooling`, `ui-async`, `component`, `window`, `icons`, `fx-model`,
  `translation`, `testing`, `project-docs`

## 5. Architecture

### Modules and packages

* `app/ui` (`hocal-ui`)
    * `data`: data classes `Settings`, `GeneralSettings`, `AppearanceSettings` (the stored form), `SettingsStore`
      (reads and writes `settings.yaml`), `AppSettings` (the one observable holder with FX properties, rules for the
      recent files), `AppHome.settingsFile`
    * resource `settings.schema.json` (JSON Schema 2020-12), the normative description of the YAML
    * `ui.window`: `SettingsWindow`, `SettingsWindowView`, `SettingsWindowViewModel`; changed `MainWindowView`
    * `ui.component`: a reusable entry (icon, bold title, normal text; the sizes are properties) for templates and recent
      entries; changed `Gallery` and `GalleryItem`
    * `ui`: `HocalIcon` with a selectable file size, `HocalDialog` with a start directory for "Save As"
    * `module-info.java`: requires the YAML format, opens `data` to `tools.jackson.databind`
* `lib/fx-model` (`hocal-fx-model`): `ProjectManager` starts a new project with given root folders in one step

### Data flow

* Start: `SettingsStore` reads `settings.yaml` -> `AppSettings` holds the values as properties
* Use: gallery and pages are bound to `AppSettings`
* Open / Save: success in `MainWindowView` -> `AppSettings` updates the lists -> `SettingsStore` writes the file
* Settings window: copy of the values -> user edits the copy -> "OK" hands it to `AppSettings` -> `SettingsStore`
  writes the file; "Cancel" drops the copy
* New: template -> names of the root folders (from the bundle) -> `ProjectManager` -> new project

## 6. Implementation Plan Overview

| ID | Implementation Plan | Objective | Dependencies |
|----|---------------------|-----------|--------------|
| IP-01 | Settings Storage And Usage (COMPLETED) | YAML file, JSON Schema, data classes and store; recent files recorded, gallery bound to the settings | FP-003 |
| IP-02 | Settings Window (COMPLETED) | Fully working window with categories, writing the settings back, with demo | IP-01 |
| IP-03 | File Menu | "File" page with "New", "Open", "Save" and the direct actions "Settings" and "Exit" | IP-01, IP-02 |

## 7. Implementation Plans

### IP-01: Settings Storage And Usage (COMPLETED)

**Objective**

Store the settings and connect them with everything in the application that already exists and depends on them.

**Scope**

* In: `settings.yaml`, `settings.schema.json`, data classes, `SettingsStore`, `AppSettings`, `AppHome.settingsFile`
* In: recording the recent files after a successful open and save, limited to the maximum
* In: tile size and hover zoom of the gallery follow the settings, also while the gallery is shown
* In: tests, including the validation of the written file against the schema
* Out: any new user interface

**Affected Areas**

* `app/ui`: `data`, `Gallery` and `GalleryItem`, `MainWindowView`, `module-info.java`, `build.gradle.kts`, tests

**Dependencies**

FP-003 (completed).

**Expected Result**

* The file is created with the defaults; values changed in it by hand take effect at the next start
* Opening and saving projects fills the two lists

**Built in addition and differently**

* The window status is YAML as well: `status.yaml` with the one entry `mainWindow` (`bounds`, `maximized`,
  `dividers.treeGallery`), `status.schema.json`, data classes `ApplicationStatus`, `MainWindowStatus`, `WindowBounds`,
  `MainWindowDividers`; the former `status.properties` is ignored
* `StatusStore` writes the file as a whole; unknown keys are not kept
* Both stores share `YamlFile` (tree reading, atomic writing) and `YamlSection` (value by value reading); the data
  classes are bound with `@JsonProperty` for writing only, there is no `@JsonCreator`
* `AppSettings` writes nothing before `load(file)` chose a file; `MainWindow` takes `settingsFile` beside `statusFile`

**Technical Considerations**

* The scale transform of a tile applies to a tile that already has its scaled layout size, so its factor is `hoverZoom`
  alone; `tileScale` in the transform as well would count it twice
* The components are bound from outside, as today: the gallery gets both factors as properties and does not reach for
  `AppSettings` itself

### IP-02: Settings Window (COMPLETED)

**Objective**

Let the user change the settings.

**Scope**

* In: `SettingsWindow` with view and view model, category list, contents "General" and "Appearance", "OK" and "Cancel"
* In: writing back through `AppSettings`; clearing the recent files
* In: demo with a settings file of its own, texts and translations, tests
* Out: the way into the window from the main window (IP-03)

**Affected Areas**

* `app/ui`: `ui.window`, FXML, bundles, `module-info.java`, demo source set and its Gradle tasks (first demo of a
  window), tests

**Dependencies**

IP-01.

**Expected Result**

* The demo shows the complete window; "OK" changes and stores the settings, "Cancel" and the close button do not

**Technical Considerations**

* The `window` skill demands that the user is asked about the properties of the window; the proposal is: title
  "Settings", modal to the main window, `StageStyle.UTILITY`, fixed size, centered over the main window
* The recent files are cleared with "OK" like every other change, so "Cancel" really discards everything
* The text field must not hand over an empty or unusable input: "OK" is disabled while it holds no valid number
* A further category must need only a list entry and a content, no change of the window

**Built in addition and differently**

* The entries of the category list are declared in the FXML; an entry and its content belong together by their order
* `AppSettings.apply` takes `clearRecent`, so "OK" writes all changes at once
* The list of the categories swallows Escape and Enter, so the view forwards both to "Cancel" and "OK"
* The window takes its copy of the values when it is created: it is built anew for every use, and the caller sets the
  owner with `initOwner` before `show()`
* No entry in the CHANGELOG, because the user cannot reach the window before IP-03

### IP-03: File Menu

**Objective**

Rebuild the "File" page of the ribbon on top of settings and settings window.

**Scope**

* In: pages "New", "Open" and "Save", the direct actions "Settings" and "Exit"; the entry "Project" is removed
* In: reusable entry component with demo; templates and the new project with root folders in `ProjectManager`
* In: opening a given file and "Save As" with a start directory, both through the existing flows
* In: icons: two templates (128 px), browse and save (64 px), project file and folder (48 px), settings (32 px);
  `HocalIcon` with a selectable size
* In: texts and translations, tests, documentation of the main window
* Out: own templates of the user, further settings

**Affected Areas**

* `app/ui`: `MainWindowView` (Kotlin and FXML), `MainWindowViewModel`, `ui.component`, `HocalDialog`, `HocalIcon`, icons,
  bundles, demos, tests (`RibbonSupport` and the tests of the main window)
* `lib/fx-model`: `ProjectManager`, tests
* `docs/docs/main-window.md`

**Dependencies**

IP-01 (recent files), IP-02 (target of "Settings").

**Expected Result**

* All actions of the former "File" page are reachable on the new one, with templates and recent entries in addition

**Technical Considerations**

* The shortcuts press the buttons of their actions (`registerShortcuts`); Ctrl+Shift+S has to stay with the button "Browse"
  of the page "Save"
* The lists of a page follow the settings, also after the page was built
* Templates, "Browse" and recent entries of the page "Open" are disabled with `replaceBlocked`, those of the page
  "Save" with `changingRunning`, "Save" with `saveDisabled`
* The backstage is closed before an action shows a dialog, as today
* A path that does not fit is shortened and complete in a tooltip

## 8. Dependency Graph

```
FP-003 (completed)
└── IP-01 Settings Storage And Usage (COMPLETED)
    ├── IP-02 Settings Window (COMPLETED)
    │   └── IP-03 File Menu
    └── IP-03 File Menu
```

The plans run one after the other.

## 9. Risks and Open Questions

### Open Questions

* None; the decisions of the user are part of the requirements

### Risks

* The documentation of PaneliumFX shows the direct actions in Kotlin only; whether they can be declared in the FXML, how
  they take an icon and whether they offer a tooltip is to be checked at the start of IP-03. If the FXML cannot express
  them, the user is asked, as `ui-styling` demands
* A tile of the largest size with the largest zoom is 1.875 times its base size; the box of the thumbnails planned in
  FP-006 (at most 72 px high) is much smaller than that and has to be checked there

### Assumptions

* "JSON structure" means a JSON Schema that describes the YAML, as `manifest.schema.json` does for the project file
* `maxOpenRecent` limits both lists; clearing the recent files clears both lists
* The merged list of the page "Save" shows the folders of the saved files first, then those of the opened ones, because
  the lists hold no times
* A click on a template starts the project at once, after the question about unsaved changes
* A project of a template has no unsaved changes, like the empty one, so its folders alone cause no question
* A recent file that no longer exists shows the error message of "Open" and is removed from the list; a folder that no
  longer exists is not offered on the page "Save"

## 10. Feature Completion Criteria

* [ ] `settings.yaml` is written by category, validates against `settings.schema.json` and is read again at the next start
* [ ] A missing or damaged file or value never prevents the start and gives the defaults
* [ ] Opening and saving fill the lists of recent files, limited to the maximum
* [ ] Tile size and hover zoom follow the settings without a restart; the zoom is relative to the size of the tile
* [ ] The settings window changes the settings with "OK" and leaves them alone with "Cancel" and the close button
* [ ] "New" offers the empty project and the one structured by media type
* [ ] "Open" and "Save" offer browsing and the recent entries as described
* [ ] "Settings" and "Exit" are direct actions at the bottom of the "File" page
* [ ] `build` passes with the tests of all affected modules; README, MkDocs, KDoc and CHANGELOG are up to date
