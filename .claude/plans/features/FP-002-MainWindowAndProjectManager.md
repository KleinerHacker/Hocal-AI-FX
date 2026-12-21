# Feature Plan: Main Window And Project Manager

## 1. Objective

Build the first user interface of Hocal AI with MVVM FX and wire it to the Java FX model of the project:

* a main window titled `Hocal AI` (plus the project name once the project is saved)
* a file menu, a content menu and a toolbar below the menu bar
* a project tree on the left, a gallery of media tiles in the middle and a status bar at the bottom
* every part (project tree, media preview, gallery, status bar) is a component of its own
* a first `ProjectManager` that can only reset the project, so that the menu entry "New" is already wired through it

## 2. Current State

* Modules: `app/ui` (`hocal-ui`), `lib/model` (`hocal-model`), `lib/fx-model` (`hocal-fx-model`)
    * `app/ui` contains only its `module-info.java`; there is no Kotlin source, no resource, no icon and no test
    * `app/ui/build.gradle.kts` already declares JavaFX 25 (`javafx.controls`, `javafx.fxml`), MVVM FX 1.8.0,
      ControlsFX 11.2.5, commons-lang3, SLF4J with Log4j 2, TestFX with Monocle, the `integrationTest` task and the
      jlink setup; its main class is `org.pcsoft.app.hocal.app.LauncherKt`, which does not exist yet
    * the module descriptor of `app/ui` requires only `hocal-fx-model`
* FP-001 (Project File Management) is NOT_STARTED; this feature starts only after FP-001 is complete (decided by the
  user). It delivers
    * the data classes `Project`, `ProjectInfo`, `ProjectFolder`, `ProjectMedia`, `HistoryEntry` in `lib/model`;
      `Project` is the root of the tree itself and carries `folders` and `media` directly, there is no root folder
    * the sealed interface `ProjectContainer` over `Project` and `ProjectFolder`, so "the folders and media below
      this point" is one type whether the point is the project root or a folder
    * the FX models `ProjectProperty` (root), `ProjectInfoModel`, `ProjectFolderModel`,
      `ProjectMediaModel`, `HistoryEntryModel` in `lib/fx-model`, with the FX counterpart of
      `ProjectContainer` over `ProjectProperty` and `ProjectFolderModel`, and a change anywhere firing up to
      the root
    * the project file storage, which this feature does NOT use
* The rules already prescribe the shape
    * `ui-styling`: MVVM FX, every text through I18N bundles (`bundle.properties` English, `bundle_de.properties`
      German, translation only through the `translator` agent)
    * `window` and `component` skills: Component + View + ViewModel per window and component, FXML with `fx:root` for
      components, a component bound from outside through one property; they name `MainWindow*.kt` and
      `ProjectTree*.kt` as templates - those do not exist yet and are created by IP-01 and IP-02
    * `icons`: PNG `<name>@<size>.png`, flat in `app/ui/src/main/resources/icons`, only through `HocalIcons`
    * `fx-component-lifecycle`: registrations outside the component bound to `Node.showingBinding()` (`FxNodes.kt`,
      not existing yet)
    * `fx-model`: the `ProjectManager` lives in `lib/fx-model`, is the only caller of the project operations and
      works on the FX thread
* The skills `window` and `component` mention names of an older state (`VirtualFolder`, `folderProperty()`); they are
  corrected while the first component is built

## 3. Target State

* `./gradlew run` starts the application and shows the main window
    * title `Hocal AI`; the project name is appended only after the project has been saved (never in this feature)
    * menu bar, toolbar, project tree on the left, gallery in the middle, status bar at the bottom
* The project tree shows the folders of the project, the gallery shows the media of the selected folder as tiles, the
  status bar shows the number of all media (left) and of the media in the selected folder (right)
* A tile shows a preview component; the first preview shows only an icon (type image: every extension `ImageIO` can
  read; everything else: an icon "content cannot be displayed")
* "New" resets the project through the `ProjectManager`; tree, gallery and status bar follow through the bindings
* All other file and content actions are visible with icon and shortcut but disabled until their later features
* No project content is loaded or saved; a new project is empty, so tree, gallery and counts show the empty project

## 4. Requirements

### Functional Requirements

* Main window
    * title `Hocal AI`; with a saved project `Hocal AI - <project name>`; an unsaved project adds nothing
    * size 1280 x 800, minimum 900 x 600, centered on the primary screen, resizable, not modal, with the application
      icon (derived from `docs/docs/assets/images/icon.png`)
* Menu "File": New (icon, no shortcut), Open (icon, Ctrl+O), separator, Save (icon, Ctrl+S), Save As (icon,
  Ctrl+Shift+S), separator, Exit (icon, Alt+F4)
* Menu "Content": Export... (icon, Ctrl+E), Import... (icon, Ctrl+I)
* Toolbar below the menu bar: Open, Save, separator, Export, Import
* Project tree (own component, left): the folders of the project as a tree below one root node for the project
  itself, selecting a node is the selection of the main window
* Gallery (own component, middle): the media of the selected folder as tiles, each tile with preview and name; the
  selection may be the project root, whose media are the ones directly in the ZIP root
* Media preview (own component): chosen by the type of the medium, exchangeable per type; first only an icon
    * type image: the extension of the current version is one `ImageIO` can read
    * every other medium: the new icon "content cannot be displayed"
* Status bar (own component, bottom): left the number of all media of the project, right the number of media in the
  selected folder
* `ProjectManager`: holds the project as FX model and offers `reset()` only; "New" calls it
* "Exit" closes the application; every other action is disabled in this feature

### Technical Requirements

* Kotlin, Gradle and MVVM FX only; no new dependency (all needed libraries are declared); a further dependency needs
  the approval of the user first
* The Java FX toolkit stays in `app/ui`; `lib/fx-model` uses only `javafx.base` and, from `javafx.graphics`, only
  `javafx.application` (rule `architecture.md`)
* `ImageIO` comes from `java.desktop`, which the module descriptor of `app/ui` requires
* Components are bound from outside through one property each and own no project state; the selected folder is managed
  in the view model of the main window (decided by the user)
* The selection is typed as the FX counterpart of `ProjectContainer`, so the project root and a folder are the same
  case to tree, gallery and status bar
* Components never copy project data; they observe the FX models
* Every text goes through the message bundles; every translation is written by the `translator` agent
* Every icon is drawn by the `icon-creator` agent and referenced through `HocalIcons`
* Every component has a demo in the source set `demo` of `app/ui`, started by hand with `runDemo`
* Tests follow the `testing` skill: TestFX headless, both binding directions on the real controls, `IT` tests for the
  main window, test data in English
* KDoc, README and MkDocs are checked; the CHANGELOG gets an entry because the end user sees a window

## 5. Architecture

### Modules and packages

* `app/ui` (`hocal-ui`), root package `org.pcsoft.app.hocal.app`
    * `org.pcsoft.app.hocal.app` - `Launcher.kt` (entry point), the Java FX application class, `HocalIcons`
    * `org.pcsoft.app.hocal.app.ui` - `FxNodes.kt` (`Node.showingBinding()`)
    * `org.pcsoft.app.hocal.app.ui.window` - `MainWindow`, `MainWindowView`, `MainWindowViewModel`
    * `org.pcsoft.app.hocal.app.ui.component` - `ProjectTree*`, `MediaPreview*`, `Gallery*`, `GalleryItem*`,
      `ProjectStatusBar*` (built on the ControlsFX `StatusBar`)
    * `org.pcsoft.app.hocal.app.ui.component.provider.preview` - `MediaPreviewProvider` with the image and the fallback provider
    * resources: `messages/bundle.properties`, `messages/bundle_de.properties`, `icons/*.png`, the FXML next to the
      classes in the mirrored resource directory
* `lib/fx-model` (`hocal-fx-model`)
    * `ProjectManager` in `org.pcsoft.app.hocal.fx.model`, exported in the module descriptor
* `lib/model` stays untouched

### Window structure

```text
+--------------------------------------------------------------+
| MenuBar:  File | Content                                     |
| ToolBar:  Open  Save | Export  Import                        |
+--------------------+-----------------------------------------+
| ProjectTree        | Gallery                                 |
|  (folders)         |  [MediaPreview + name] [..] [..]        |
|                    |  tiles of the selected folder           |
+--------------------+-----------------------------------------+
| ProjectStatusBar:  all media: N            in folder: M      |
+--------------------------------------------------------------+
```

### Data flow

* `ProjectManager.projectProperty` (`ProjectProperty`, root) -> `MainWindowViewModel`
    * -> `ProjectTree` (the project as tree root, bound to its `projectProperty()` by the view) -> selection (out) -> `MainWindowViewModel.selectedFolder`
    * -> `Gallery` (selected container in, the project root included) -> one `MediaPreview` per medium (medium in)
    * -> `ProjectStatusBar` (the project and the selection of the tree in), it counts itself
* "New": menu or toolbar action -> view model -> `ProjectManager.reset()` -> a new empty `Project` is set into the
  one existing `ProjectProperty` -> its change reaches tree, gallery and status bar; the selection falls back to the
  project root
* The `ProjectProperty` is created once by the `ProjectManager` and never replaced; "New" and any later loading only
  put a new `Project` into it, so no component is ever bound again
* Title: the view model combines `Hocal AI` with the project name the `ProjectManager` reports for a saved project

### Media preview

* The preview is chosen per medium by the extension of its current (last) history entry
* A preview provider answers "do I handle this extension" and builds the node; the first providers are the image
  provider (extensions of `ImageIO.getReaderFileSuffixes()`, case-insensitive) and the fallback provider
* Both providers show an icon only; loading content is a later feature

## 6. Implementation Plan Overview

| ID    | Implementation Plan             | Objective                                                                           | Dependencies       |
|-------|---------------------------------|-------------------------------------------------------------------------------------|--------------------|
| IP-01 | Main Window Foundation (COMPLETED) | Application start, module setup, I18N, app icon, empty main window                  | FP-001             |
| IP-02 | Project Tree Component (COMPLETED) | Component showing the folders of the project, selection out                         | IP-01              |
| IP-03 | Media Preview Component (COMPLETED) | Component with exchangeable preview providers; image and fallback icon          | IP-01              |
| IP-04 | Gallery Component (COMPLETED)   | Component showing the media of one folder as tiles with previews                    | IP-03              |
| IP-05 | Status Bar Component (COMPLETED) | Component showing two counts                                                        | IP-01              |
| IP-06 | Main Window Assembly (COMPLETED) | Menus, toolbar, icons, components in the window, wiring through the view model      | IP-02, IP-04, IP-05 |
| IP-07 | Project Manager                 | `ProjectManager` with `reset()`; "New" wired through it, title from its state       | IP-06              |

## 7. Implementation Plans

### IP-01: Main Window Foundation (COMPLETED)

**Objective**

Make the application start and show an empty, correctly configured main window on a complete UI foundation.

**Scope**

* In: `Launcher`, application class, module descriptor of `app/ui`, `FxNodes.kt`, message bundles (English and
  German), logging configuration, application icon and `HocalIcons`, `MainWindow` with view, view model and FXML as
  an empty `BorderPane`, the headless test setup
* In: the `ProjectManager` is a singleton the view models reach directly; no injector, no registry
* Out: menus, toolbar, components, the `ProjectManager`

**Affected Areas**

* `app/ui`: sources, resources, `module-info.java`, tests; `README.md` (run section)

**Dependencies**

FP-001 complete.

**Expected Result**

* `./gradlew run` opens a window titled `Hocal AI`, 1280 x 800, minimum 900 x 600, with the application icon
* The first window and the first view model are the template the `window` skill names

**Technical Considerations**

* `app/ui` has no template, so the explorer finds none; the pattern comes from the skills and the result becomes the
  template
* The module descriptor must open the packages MVVM FX and the FXML loader reach by reflection and require the
  modules of MVVM FX, ControlsFX, SLF4J and `java.desktop`; MVVM FX carries no module descriptor and is merged by
  jlink, so a successful `jlink` is part of the proof
* The application icon is derived 1:1 from `icon.png`; sizes that lose the motive when scaled are redrawn simplified
* The window properties are fixed by the user (1280 x 800, minimum 900 x 600)

**Result**

* Built as planned: `Launcher`, `HocalApplication`, `HocalIcons` (names the sizes of the application icon, the file
  name scheme lives only there), `FxNodes.kt`, `log4j2.xml`, the bundles `bundle.properties` and
  `bundle_de.properties`, the application icon in seven sizes (16, 24 and 32 redrawn simplified), and `MainWindow`,
  `MainWindowView`, `MainWindowViewModel` with `MainWindowView.fxml` as an empty `BorderPane`
* The title is read from the bundle by the view model (`@InjectResourceBundle`); the window binds to it
* No injector and no registry: the `ProjectManager` is a singleton the view models use directly (decided by the
  user; a registry built first was removed again)
* The module descriptor names the MVVM FX module `de.saxsys.mvvmfx`, opens the application package to
  `javafx.graphics` and the window package to `javafx.fxml` and `de.saxsys.mvvmfx`; every later package with views
  is opened the same way
* The jlink image needed an addition not planned: Log4j 2 is found only through the service loader of SLF4J, so no
  module requires it and jlink left it out; `app/ui/build.gradle.kts` names its two modules in the jlink options
* The tests run headless on the class path; the centered position is set but not asserted, because the headless
  screen gives no meaningful reference

### IP-02: Project Tree Component (COMPLETED)

**Objective**

Show the folder tree of the project model as a component and report the selected folder.

**Scope**

* In: `ProjectTree`, `ProjectTreeView`, `ProjectTreeViewModel` with FXML (`fx:root`), bound from outside to the
  project model, whose own node is the root of the tree; the selected container as a property that can be written
  from outside as well; the folder icon
* In: tests on the real tree control in both directions
* Out: placing it in the main window, drag and drop, context menu, any change of the tree by the user

**Affected Areas**

* `app/ui`: `ui.component`, resources, icons, bundles, tests; skill `component` (wording)

**Dependencies**

IP-01.

**Expected Result**

* The tree shows the folders of the bound project below its root node; media are not shown
* Adding, removing, renaming and exchanging folders in the model is followed by the tree, expanded state and
  selection stay with the same folder
* Selecting a node writes the selected container; setting it from outside selects the node
* This is the template the `component` skill names

**Technical Considerations**

* The project root has neither an id nor a name; its label is an I18N text, or the project name when the model has one
* The selection is typed as `ProjectContainerModel`, the FX counterpart of `ProjectContainer`, so the project root
  and a folder are one case; nothing here handles the root separately beyond its label
* Folder data classes are equal by value; selection and expanded state work on object identity of the FX model,
  as the `component` skill demands
* The model is long-lived, so a listener on it is bound to `showingBinding()` (`fx-component-lifecycle`)
* The bound `ProjectProperty` is passed once and never exchanged; exchanging the `Project` inside it rebuilds the tree
  and selects the project root

**Result**

* Built as planned: `ProjectTree` (a `BorderPane` with `fx:root`), `ProjectTreeView`, `ProjectTreeViewModel` and
  `ProjectTreeView.fxml`; the component offers `projectProperty()` and `selectedFolderProperty()`, both bound by the caller (first built with the project as constructor argument; changed in IP-06, see there)
* The tree items carry `ProjectContainerModel`, so the project root and a folder are one case; only the label
  differs (project name or the text `component.projectTree.root`, German "Projekt")
* Items and models are matched by identity (`IdentityHashMap`); the tree is synchronised, never rebuilt, so the
  expanded state of a folder survives changes elsewhere. A folder replaced by a value-equal copy is another model
  object and therefore a new node; a selected folder that disappears makes the project root the selection
* Two icons instead of one: `folder` (collapsed) and `folder-open` (expanded); the cell follows the `expanded`
  state of its item, the root starts expanded
* The module descriptor opens the package `ui.component` to `javafx.fxml` and `de.saxsys.mvvmfx`
* Not planned, added on request of the user: every component gets a demo. The source set `demo`
  (`app/ui/src/demo/kotlin`, neither `main` nor `test`) holds `ProjectTreeDemo` and `ProjectTreeDemoApplication`;
  `gradlew :app:hocal-ui:runDemo -Pdemo=ProjectTree` starts it by hand, `check` compiles it, Kover and Dokka skip it.
  The skill `component` now demands a demo for every component; the plans of the further components name it
* The skill `component` names `ProjectProperty` and `ProjectFolderModel` instead of the old `VirtualFolder`
* Simplified after review: the component first bound the project through a property and supported the exchange of the
  bound object and `null`. The application never does either - the `ProjectManager` keeps one `ProjectProperty` for the
  whole run and exchanges only the `Project` inside it - so both were removed; the tree still follows that exchange.
  The skill `component` forbids code for cases the application cannot produce
* CHANGELOG stays untouched: the tree is not visible to the user before the main window shows it

### IP-03: Media Preview Component (COMPLETED)

**Objective**

Show one medium as a preview component whose content depends on the type of the medium.

**Scope**

* In: `MediaPreview`, `MediaPreviewView`, `MediaPreviewViewModel`; the provider interface, the image provider and the
  fallback provider; the icons "image" and "content cannot be displayed" with tooltip text
* In: tests of provider choice and of the component bound to a medium model
* Out: loading, decoding or scaling any content, other media types, the gallery

**Affected Areas**

* `app/ui`: `ui.component`, resources, icons, bundles, tests

**Dependencies**

IP-01.

**Expected Result**

* A medium with an extension `ImageIO` can read shows the image icon; any other medium, a medium without history and
  a medium with a missing extension show the "content cannot be displayed" icon with a tooltip
* A change of the current history entry in the model changes the preview
* A further provider can be added without touching the component

**Technical Considerations**

* The decision uses the extension of the last history entry (the current version) and the reader suffixes of
  `ImageIO`; a suffix list is never hard coded
* The provider is chosen by asking the registered providers in order; the fallback is last and answers for everything
* No media content is read in this feature, so the preview never fails on a file
* `java.desktop` comes into the module descriptor in IP-01

**Result**

* Built as planned: `MediaPreview` (a `BorderPane` with `fx:root`), `MediaPreviewView`, `MediaPreviewViewModel` and
  `MediaPreviewView.fxml`; the only public API is `mediaProperty()`, which takes a `ProjectMediaModel` or `null`
  (a gallery tile rebinds the same preview to another medium)
* The providers live in their own package `ui.component.provider.preview` (moved there by the user):
  `MediaPreviewProvider` (`handles(extension)`, `createNode(resources)`, `standard()`), `ImageMediaPreviewProvider`
  and `UnsupportedMediaPreviewProvider`. The provider list is the constructor argument of the component, the
  standard list is the default, so a further provider is added without touching the component
* The view model holds no node, only the chosen provider; the view builds the node and replaces it only when the
  provider object changes. The view model listens to the medium while the component is on screen
  (`showingBinding()`) and moves the listener when the medium is exchanged
* Icons `media-image` and `media-unsupported` (32 px, no dark variants); the tooltip text
  `component.mediaPreview.unsupported` (German "Inhalt kann nicht angezeigt werden")
* Not done: the agent `component-explore` was skipped, because the finished project tree is the template and went
  directly to the `component-creator`
* Demo `MediaPreviewDemo` in the source set `demo`: `gradlew :app:hocal-ui:runDemo -Pdemo=MediaPreview`
* CHANGELOG stays untouched: the preview is not visible to the user before the main window shows it

### IP-04: Gallery Component (COMPLETED)

**Objective**

Show the media of one folder as a tile view.

**Scope**

* In: `Gallery`, `GalleryView`, `GalleryViewModel` with FXML (`fx:root`), bound from outside to the selected
  container - a folder model or the project root; one tile per medium with a `MediaPreview` and the name
* In: the empty state text; tests on the real tile control in both directions
* Out: opening or selecting a medium, sorting, filtering, thumbnails with content, placing it in the main window

**Affected Areas**

* `app/ui`: `ui.component`, resources, bundles, tests

**Dependencies**

IP-03.

**Expected Result**

* Binding a folder shows one tile per medium of that folder; media of sub folders are not shown
* Binding the project root shows the media directly in the project root
* Adding, removing, renaming and exchanging media, and exchanging the bound container, update the tiles
* A container without media (or no container) shows a short hint text

**Technical Considerations**

* The bound container is the FX counterpart of `ProjectContainer`; the component reads `media` from it and never asks
  whether that container is the project or a folder
* The tile control is chosen in the detailed plan; ControlsFX is declared and documented at
  `https://controlsfx.github.io/`; a virtualized control is preferred because a project may hold many media
* The tile keeps the preview component of its medium; a rebound medium reuses it instead of building a new one
* The name is the name of the model without extension, as stored

**Result**

* Built as planned, plus one component that was not planned and was asked for by the user: `GalleryItem` (with
  `GalleryItemView`, `GalleryItemViewModel` and `GalleryItemView.fxml`) is the content of one tile - the
  `MediaPreview` filling the tile (a `StackPane`), with the name of the medium laid over it at the bottom left,
  truncated with an ellipsis. Besides it
  `Gallery`, `GalleryView`, `GalleryViewModel` and `GalleryView.fxml`; the only API is `folderProperty()`, typed
  `ProjectContainerModel`, so the project root and a folder are one case
* The tile control is NOT the ControlsFX `GridView`: it was built first and replaced on request of the user by a
  `FlowPane` inside a `ScrollPane` (fit to width, horizontal bar never, vertical bar as needed). The tiles wrap by
  themselves when the window is resized and all have the identical fixed size 132 x 142. The price is that nothing
  is virtualized: every medium is a node; this is to be measured when projects get large. ControlsFX stays declared
  but is not used yet
* One `GalleryItem` per medium, kept as long as the medium is in the list of the view model (matched by object
  identity) and released when it leaves; the planned rebinding of a reused tile only existed for the grid cells
* The view model keeps its own list `items`; the view follows that list. The listener at the model
  (`mediaModels` of the container) exists only between `onShow` and `onHide` (`showingBinding()`) and moves when
  the container is exchanged
* Values that follow from others are bindings, not properties: `GalleryViewModel.empty`, `GalleryItemViewModel.name`
  (`flatMap` onto the name of the medium) and, changed on request of the user, `MainWindowViewModel.title`. The
  skills `component`, `dialog` and `window` and their templates now carry this rule
* Text `component.gallery.empty` (German "Keine Medien vorhanden") for the empty gallery
* Not done: the agent `component-explore` was skipped, because the finished components are the template and went
  directly to the `component-creator`
* Demos `GalleryItemDemo` and `GalleryDemo` in the source set `demo`: `gradlew :app:hocal-ui:runDemo -Pdemo=GalleryItem`
  and `-Pdemo=Gallery`
* CHANGELOG stays untouched: the gallery is not visible to the user before the main window shows it

### IP-05: Status Bar Component (COMPLETED)

**Objective**

Show the two counts as a component at the bottom of the window.

**Scope**

* In: `ProjectStatusBar`, `ProjectStatusBarView`, `ProjectStatusBarViewModel` with FXML (`fx:root`); the project
  property and the selection bound from outside, the counts calculated by the component; texts with
  placeholders in the bundles
* In: tests that a changed count changes the label
* Out: placing it in the main window

**Affected Areas**

* `app/ui`: `ui.component`, resources, bundles, tests

**Dependencies**

IP-01.

**Expected Result**

* The left side shows the number of all media, the right side the number of media in the folder
* A changed count is shown at once; both labels stay at their side when the window is resized

**Technical Considerations**

* The component receives the project FX model and the selection and counts itself
* The class is built on the ControlsFX `StatusBar` and named `ProjectStatusBar`

**Result**

* Built on the ControlsFX `StatusBar` (`ProjectStatusBar` extends it) instead of an own layout: `ProjectStatusBar`,
  `ProjectStatusBarView`, `ProjectStatusBarViewModel` and `ProjectStatusBarView.fxml`; the total is in its left items,
  the folder count in its right items, its own text stays empty
* Differs from the plan on request of the user: the bar is NOT given two numbers. It takes
  `ProjectStatusBar()` and counts itself; the counting does not live in the main window view model, which only
  passes the project model and the selection of the tree (bound by the view, see IP-06)
* Total = media of the project root plus all folders at any depth; folder count = media directly in the selected
  container (sub folders excluded). Both counts and both texts are bindings; one listener at the project property,
  registered only between `onShow` and `onHide`, raises a revision counter in a deferred step of the FX thread
* The model of the project is `projectProperty()` and the selection `selectedFolderProperty()`, both typed
  `ProjectContainerModel?` and bound by the caller (a first version took them as constructor arguments; changed
  because an FXML file cannot pass them and every binding belongs to the view)
* A defect found on the way: a component that drops the `ViewTuple` after loading loses the `showing` binding of its
  view to garbage collection (observers hold it weakly), so the registration at the model never happens and the counts
  stay stale. `ProjectStatusBar`, `Gallery`, `MediaPreview` and `ProjectTree` keep the tuple in a field now; the skills
  `component` and `fx-component-lifecycle` and the component template carry the rule
* The skill `component` carries a general rule against an FX model wrapped in a property of the component
* The resource bundle injected by MVVM FX reports no locale; the numbers are written in the default locale
* Texts `component.projectStatusBar.total` ("All media: {0}", German "Alle Medien: {0}") and
  `component.projectStatusBar.folder` ("In folder: {0}", German "Im Ordner: {0}")
* Not done: the agent `component-explore` was skipped, because the finished components are the template
* Demo `ProjectStatusBarDemo` in the source set `demo`: `gradlew :app:hocal-ui:runDemo -Pdemo=ProjectStatusBar`
* CHANGELOG stays untouched: the status bar is not visible to the user before the main window shows it

### IP-06: Main Window Assembly (COMPLETED)

**Objective**

Put menus, toolbar and the components into the main window and wire them to the project model.

**Scope**

* In: file and content menu, toolbar, the seven action icons, shortcuts, the actions in the view model, the layout
  with `SplitPane`, tree, gallery and status bar, the selected container in the view model, the title
* In: a provisional project (`ProjectProperty` holding an empty `Project`) in the view model, replaced in IP-07
* In: `IT` tests of the whole window, README, MkDocs page and CHANGELOG entry
* Out: any function behind Open, Save, Save As, Export, Import (they stay disabled); the `ProjectManager`

**Affected Areas**

* `app/ui`: `ui.window`, resources, icons, bundles, tests; `README.md`, `docs`, `CHANGELOG.md`

**Dependencies**

IP-02, IP-04, IP-05.

**Expected Result**

* The window shows menu, toolbar, tree, gallery and status bar; New and Exit work, all other actions are disabled
* Selecting a folder in the tree shows its media in the gallery and its count in the status bar
* A change in the model (a folder or medium added through the FX model) reaches tree, gallery and counts

**Technical Considerations**

* The selected container lives in the main window view model and is passed to the components, never held by them; it
  starts at the project root, which is the selection whenever no folder is chosen
* The status bar counts itself from the project property and the selection that it receives
* Menu and toolbar share one definition per action (text, icon, shortcut, enabled state)
* Shortcuts: Ctrl+O, Ctrl+S, Ctrl+Shift+S, Alt+F4, Ctrl+E, Ctrl+I; New has none (decided by the user)
* Icons are stored at 32 px and scaled down; dark variants only where the contrast needs them
* The provisional project is an interim step so that IP-06 is testable before IP-07 exists
* The tree and the status bar take the one `ProjectProperty` through their `projectProperty()`, bound by the view of
  the main window; both stay valid when its `Project` is exchanged

**Result**

* Built as planned: the menu "File" (New, Open, separator, Save, Save As, separator, Exit) and "Content" (Export...,
  Import...), the toolbar (Open, Save, separator, Export, Import), the seven icons `new`, `open`, `save`, `save-as`,
  `exit`, `export`, `import` (32 px, no dark variants, drawn by the `icon-creator`), the layout with a `SplitPane`
  (tree left, gallery right) and the status bar at the bottom; texts `window.main.menu.*` and `window.main.action.*`
  in English and German (written by the `translator`)
* Menu and toolbar are defined completely in `MainWindowView.fxml` (text through `%key`, shortcut as
  `KeyCodeCombination`, `disable="true"` for the entries without a function, `onAction` for New and Exit, the icon as
  `<HocalIcon name="..."/>`); the new helper `HocalIcon` (`ui-tooling`) loads the icon through `HocalIcons`, so no file
  name stands in the FXML. A first version with an own action
  class was removed on request of the user; the skill `window` has the rule "Menu And Toolbar"
* Differs from the plan: the counts are NOT derived in the view model; the status bar counts itself (IP-05). The view
  model holds only the provisional `ProjectProperty` (an empty `Project`) and the selection
  (`selectedFolder`). The view binds it in `initialize`: the tree bidirectionally, the gallery and the status bar read
  it. Tree, gallery and status bar are declared in the FXML without attributes; the view binds
  `projectProperty()` of tree and status bar to `MainWindowViewModel.projectModel` in `initialize`
* "New" already works on the provisional model: it sets an empty `Project` into the one `ProjectProperty`, which
  empties tree, gallery and counts and selects the project root; IP-07 moves this call to the `ProjectManager`.
  "Exit" calls a handler the window registers (`close()`) and ends the application with its last window; the
  tests close only their own window, because a `Platform.exit()` would stop the shared toolkit
* Not done: the agent `window-explore` was skipped, because `MainWindow` is the template
* CHANGELOG has an entry: the user sees a window now; MkDocs has the page `main-window.md`

### IP-07: Project Manager

**Objective**

Create the `ProjectManager` and wire "New" through it.

**Scope**

* In: `ProjectManager` in `lib/fx-model` with the project FX model, `reset()`, the thread check and the state
  of the project file (empty until a later feature saves), with tests and the export in the module descriptor
* In: the main window uses it: "New" calls `reset()`, the provisional project is removed, the title follows its state
* Out: loading, saving, closing questions, a modified flag, recent files

**Affected Areas**

* `lib/fx-model`: `ProjectManager`, `module-info.java`, tests
* `app/ui`: view model of the main window (direct access to the singleton), tests; docs

**Dependencies**

IP-06. The `lib/fx-model` part depends on FP-001 only and can be built earlier.

**Expected Result**

* `reset()` sets a new empty `Project` into the one `ProjectProperty`, which fires its change; the
  `ProjectProperty` object stays the same
* Choosing "New" in menu or toolbar empties tree, gallery and counts and selects the project root
* The title shows the project name only for a saved project; in this feature it always shows `Hocal AI`

**Technical Considerations**

* Every call belongs to the FX thread, recognized with `Platform.isFxApplicationThread()`; only the library tests
  replace the check (`fx-model` skill)
* The new project is a fresh `Project` with an empty name and the current time as creation and modification time
* The `ProjectProperty` is created once, when the `ProjectManager` is created, and never replaced; `reset()` and a
  later loading only set a new `Project` POJO into it, so no component is ever bound again and nothing handles an
  exchange of the `ProjectProperty` itself (decided by the user)
* The project file state is a read-only property the later file feature sets through its own entry point; this
  feature never sets it
* "New" asks nothing before it discards the project, because nothing can be unsaved yet; the question belongs to
  the file operations
* The `ProjectManager` is a singleton; view models use it directly and tests of the user interface return it
  to the empty project through `reset()`

## 8. Dependency Graph

```text
FP-001 (complete)
└── IP-01 (COMPLETED)
    ├── IP-02 (COMPLETED) ──┐
    ├── IP-03 (COMPLETED)   │
    │   └── IP-04 (COMPLETED) ──┤
    └── IP-05 (COMPLETED) ──┤
                            └── IP-06 (COMPLETED)
                                └── IP-07
```

* IP-02, IP-03 and IP-05 run in parallel after IP-01; IP-04 follows IP-03
* The `lib/fx-model` part of IP-07 may start as soon as FP-001 is complete
* Completed implementation plans: IP-01, IP-02, IP-03, IP-04, IP-05, IP-06

## 9. Risks and Open Questions

### Decided by the user

* This feature starts only after FP-001 is complete
* The selected folder is managed in the view model of the main window
* The preview shows only icons; no media content is loaded in this feature
* The window is 1280 x 800 with a minimum of 900 x 600; "New" has no shortcut
* The implementation plans are built in the order of the request: foundation, tree, preview, gallery, status bar,
  assembly, project manager
* The project root and a folder are one type to every consumer: FP-001 delivers `ProjectContainer` and its FX
  counterpart, and this feature binds that type instead of handling the root case per component
* The `ProjectManager` is a singleton (a Kotlin `object` in `lib/fx-model`), because the application holds
  exactly one open project at a time; view models use it directly, there is no injector and no registry
  (a registry built first in the foundation was removed again)
* The `ProjectManager` creates ONE `ProjectProperty` for the whole run; "New" and a later loading only set a new
  `Project` into it, and components take it once and are never bound again (the exchange of the bound object and
  `null` were removed from the tree for that reason)

### Assumptions (to be corrected by the user if wrong)

* Title format: `Hocal AI - <project name>`, the name only for a saved project
* Total count = all media of the project; folder count = media directly in the selected container, sub folders excluded
* Open, Save, Save As, Export and Import are visible but disabled; Exit closes the application without a question
* Standard shortcuts: Ctrl+O, Ctrl+S, Ctrl+Shift+S, Alt+F4 for Exit (the Windows standard), Ctrl+E, Ctrl+I
* The menus are named "File" and "Content" (German: "Datei", "Inhalt")
* The gallery has no selection and no action on a tile in this feature
* The root node of the tree shows the project name when there is one, else an I18N text

### Risks

* MVVM FX carries no module descriptor and the project uses jlink; the module descriptor of `app/ui` may need
  adjustments that only show in IP-01 when `jlink` runs
* No template exists for window and component; IP-01 and IP-02 set the pattern for everything after them, so the
  skills are corrected right after
* The FX models of FP-001 propagate a change to the root; a count derived from a recursive tree on every change
  may be slow for large projects and is optimized only when measured
* IP-06 uses a provisional project that IP-07 removes; the tests of IP-06 are adapted in IP-07
* `ImageIO` readers differ by JDK; the preview decides by extension only, so a file with a wrong extension is not
  detected until content is loaded in a later feature

### Open Questions

* None

## 10. Feature Completion Criteria

* `./gradlew run` shows the main window titled `Hocal AI` with menu bar, toolbar, tree, gallery and status bar
* Menu and toolbar show the specified entries with icons; the shortcuts of the active entries work, disabled entries
  do nothing
* The tree shows the folders of the project, the gallery the media of the selected folder, the status bar the two
  counts; each follows a change of the model
* Media of an image type show the image icon, every other medium the icon "content cannot be displayed"
* "New" resets the project through the `ProjectManager`; tree, gallery and counts show the empty project and the
  project root is selected
* Tree, preview, gallery and status bar are components of their own, bound from outside and without own project state
* Each of the four components has a demo in the source set `demo`
* Every text exists in English and German; every icon is reachable only through `HocalIcons`
* `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the skills `window` and
  `component` are up to date
