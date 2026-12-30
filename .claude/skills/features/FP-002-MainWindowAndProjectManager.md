# Feature Plan: Main Window And Project Manager (Completed)

## Objective

The first user interface of Hocal AI, built with MVVM FX on the Java FX models of the project: a main window with
menu, toolbar, project tree, gallery of media tiles and status bar, every part a component of its own, and a first
`ProjectManager` that owns the open project and can reset it, so that "New" is wired through it.

## Implementation

### Modules and packages

* `app/ui` (`hocal-ui`), root package `org.pcsoft.app.hocal.app`
    * `org.pcsoft.app.hocal.app` - `Launcher` (entry point), `HocalApplication`, `HocalIcons` (the only place that
      knows the icon file name scheme)
    * `org.pcsoft.app.hocal.app.ui` - helpers: `FxNodes.kt` (`Node.showingBinding()`), `FxThread.kt`
      (`runOnFxThread`), `ReentryGuard`, `HocalIcon` (icon in FXML)
    * `ui.window` - `MainWindow`, `MainWindowView`, `MainWindowViewModel`, `MainWindowView.fxml`
    * `ui.component` - `ProjectTree`, `Gallery`, `GalleryItem`, `ProjectStatusBar`, each with view,
      view model and FXML (`fx:root`)
      * The component `MediaPreview` and its providers were removed after FP-006, when no view used them any more
    * resources: `messages/bundle.properties` (English) and `bundle_de.properties` (German), `icons/*.png`
      (`<name>@<size>.png`, flat), `log4j2.xml`
    * source set `demo` (`app/ui/src/demo/kotlin`): a demo per window and dialog (first one per component), started with
      `gradlew :app:hocal-ui:runDemo -Pdemo=<Name>`; compiled by `check`, skipped by Kover and Dokka
* `lib/fx-model` (`hocal-fx-model`)
    * `ProjectManager` in `org.pcsoft.app.hocal.fx.model`, public and exported; the module now requires
      `javafx.graphics`, of which only `javafx.application.Platform` is used
* `lib/model` stays untouched

### Behaviour

* `./gradlew run` opens the main window: 1280 x 800, minimum 900 x 600, resizable, not modal, with the application
  icon in seven sizes
* Menu "File" (New, Open, separator, Save, Save As, separator, Exit) and "Content" (Export..., Import...), toolbar
  (Open, Save, separator, Export, Import), all defined in `MainWindowView.fxml`: text through `%key`, shortcut as
  `KeyCodeCombination` (Ctrl+O, Ctrl+S, Ctrl+Shift+S, Alt+F4, Ctrl+E, Ctrl+I; New has none), icon as `<HocalIcon/>`
* Only "New" and "Exit" work; every other entry is shown and disabled. "Exit" closes the window without a question
* The project tree shows the folders below one root node for the project; the gallery shows the media of the
  selected container (project root or folder) as tiles with preview and name; the status bar counts all media of
  the project (root plus folders at any depth) and the media directly in the selected container
* A preview shows an icon only: an image icon for every extension `ImageIO` reads, "content cannot be displayed" for
  everything else; further providers are added without touching the component
* The selected container lives in the view model of the main window; the view binds the components in `initialize`
  and sets the project root as start value of the selection. Components are bound from outside through one property
  each and own no project state; a change of the model reaches tree, gallery and counts
* `ProjectManager` is a Kotlin `object` and owns the ONE `ProjectProperty` of the run, which is never replaced
    * `reset()` sets a fresh empty `Project` (empty name, current time as creation and modification time) into it and
      rejects a caller that is not on the FX thread; "New" calls it and the view model selects the project root
    * `projectFileProperty` (read-only `Path?`) is empty until a later feature loads or saves
* The window title is `Hocal AI`; with a file of the project it is `<project name> - Hocal AI`, the file name taking
  the place of an empty name. The view binds the file of the view model to the project manager; tests release that binding to give the title a file

## Decisions

* The `ProjectManager` is a singleton the view models use directly; there is no injector and no registry
* The `ProjectProperty` is created once; "New" and a later loading only set a new `Project` into it, so no component
  is ever bound again and the tree knows no exchange of its bound object
* The project root and a folder are one type (`ProjectContainerModel`) to every consumer
* The gallery is a `FlowPane` in a `ScrollPane`, not the ControlsFX `GridView`; nothing is virtualized. ControlsFX is
  used for the `StatusBar` only
* The status bar counts itself from the project and the selection it is bound to; the main window view model does not
  derive counts
* A component keeps its `ViewTuple` in a field, otherwise its `showing` binding is collected and its registration at
  the model never happens
* Values that follow from others are bindings, not properties; menu and toolbar share the one definition in the FXML
* Title format is `<project name> - Hocal AI` (planned: `Hocal AI - <project name>`); it needs no bundle key of its own
* The jlink options of `app/ui` name the two Log4j 2 modules, which only the SLF4J service loader finds

## Known limits

* Open, Save, Save As, Export and Import do nothing; no project is loaded, saved or closed with a question
* The title shows a project name only once a later feature sets the project file; today it is always `Hocal AI`
* The toolbar has no "New" button
* The preview decides by extension only; no media content is loaded, so a file with a wrong extension is not detected
* The gallery builds one node per medium; to be measured with large projects
* The numbers of the status bar are written in the default locale
* The count over a recursive tree is recomputed on a change and optimized only when measured

## Completion criteria

* [x] `./gradlew run` shows the main window titled `Hocal AI` with menu bar, toolbar, tree, gallery and status bar
* [x] Menu and toolbar show the specified entries with icons; the shortcuts of the active entries work, disabled
  entries do nothing
* [x] The tree shows the folders, the gallery the media of the selected folder, the status bar the two counts; each
  follows a change of the model
* [x] Media of an image type show the image icon, every other medium the icon "content cannot be displayed"
* [x] "New" resets the project through the `ProjectManager`; tree, gallery and counts show the empty project and the
  project root is selected
* [x] Tree, preview, gallery and status bar are components of their own, bound from outside and without own project
  state
* [x] Each of the four components has a demo in the source set `demo` (later replaced by the demos of the windows)
* [x] Every text exists in English and German; every icon is reachable only through `HocalIcons`
* [x] `build` passes with the tests of all modules; README, MkDocs, KDoc, CHANGELOG and the skills `window` and
  `component` are up to date

## Later change

* The menu bar and the toolbar of the main window were replaced by the window frame and the ribbon of PaneliumFX
  (plan `MainWindow-PaneliumChrome`): the caption bar offers "Open" and "Save", the "File" page "New", "Open", "Save",
  "Save As" and "Exit", the tab "Start" "Import...", "Export..." and the selection; "Delete" works through the Delete
  key and the context menu of the tiles; the shortcuts are registered at the scene
