---
name: window
description: Basic architecture for a Java FX window component; required to create or edit Java FX windows. Also holds the rules of the demos - load before a demo of a window or dialog is created or changed.
---

# Java FX Windows

## Window Frame - ChromePane

* EVERY window of the application (every `Stage`) MUST use the `ChromePane` of PaneliumFX as its frame, so that the
  frame can be styled like the rest of the application
  * FORBIDDEN: a window with the frame of the operating system (`StageStyle.DECORATED`, `UTILITY`, ...)
  * Dialogs (the `dialog` skill) are NOT windows in this sense and stay as they are
* The root of the FXML is the `ChromePane`, its content is the layout of the window; the controller keeps its `fx:id`s
  inside that content
* The stage gets the frame with `useChromeFrame(tuple.view)` (`ui-tooling`), before it is shown
* A plain `ChromePane` has NO ribbon; the ribbon (`MenuChromePane`, `FXMenuPane`) belongs to the main window and the
  image editor window ONLY and MUST NOT appear in the templates or in another window
* A window of a fixed size references `FixedWindow.css` (`stylesheets="@FixedWindow.css"`), which leaves the close button
  as the only caption button
* The size of the stage includes the frame: the content plus 24 in width and plus 58 in height

## Template

* Adopt the design and architecture (Component, View, ViewModel) of the templates under `templates/`:
  `TemplateWindow.kt`, `TemplateWindowView.kt`, `TemplateWindowViewModel.kt`, `TemplateWindowView.fxml`
* The first real window is the template as built: `MainWindow`, `MainWindowView`, `MainWindowViewModel` and
  `MainWindowView.fxml` in `app/ui` (`ui.window`)
  * The window loads its view with `FluentViewLoader` and the resource bundle `messages/bundle`
  * Every text of the window comes from that bundle; the title through the view model, which receives the bundle by
    `@InjectResourceBundle` and which the window only binds to, the texts of the controls through `%key` in the FXML
  * The window sets size, minimum size, icons and position itself; the icons come from `HocalIcons`
  * MVVM FX creates views and view models through their constructor without parameters; there is no injector and
    no registry, because the one shared object, the `ProjectManager`, is a singleton the view models use directly
* The constructor of a window (the `Stage`) has NO required parameter (a dialog is the exception, see the `dialog`
  skill)
  * What the window needs from outside (a file, a start state) is a property or a method used before the window is
    shown
  * A parameter is allowed ONLY with a default value and ONLY so that a test can replace it; production code never
    passes it, the default always applies (`MainWindow(statusFile = AppHome.statusFile)`)
* The templates omit the license header; every real source file carries it
* The package of every new window MUST be opened in `module-info.java` to `javafx.fxml` and `de.saxsys.mvvmfx`
* A test of the window is an integration test (`...IT`) with `ApplicationExtension` that reads the properties
  from the real stage, see `MainWindowIT`

## Structure

* The FXML always contains the complete window content, the components included
* A property a window offers to its caller is a `val <name>Property`, see "Properties Of A Component" of the
  `component` skill
  * A component is declared as `<ProjectTree fx:id="tree"/>`, without any attribute for its model; see "Model Binding"
    of the `component` skill
  * The VIEW binds every component in `initialize`: `tree.projectProperty.bind(project)`,
    `gallery.folderProperty.bind(viewModel.selectedFolder)`, `tree.selectedFolderProperty.bindBidirectional(...)`;
    FORBIDDEN: a model handed over by the FXML (`$controller...`) or by a constructor argument
* The window is assembled through the Stage class; integration always happens via the `scene`
* You MUST ask the user which properties apply to the window - ALL of them are relevant:
  * Window title
  * Modal?
  * Window size
  * Window position (relative to a parent?)
  * Fix the window size?
  * Is an icon required, and if so, which one or should a new one be generated?

## Editor Windows

* `ImageEditorWindow` has NO owner and no modality, so it stands on its own in the task bar
* Such windows belong to `EditorWindows` (`ui.window`), one per main window: one window per medium, closed when the
  medium leaves the project or the project is replaced
  * The main window asks before it replaces the project or closes while one of them is open
  * A new kind of window on a medium is opened and closed there as well
  * View models hold no windows, so the registry belongs to the view side
* The ribbon of `ImageEditorWindow` follows the rules of the next section, with the tab "View" and WITHOUT a file menu:
  neither `fileTab` nor `backstageContent` is set
  * What the ribbon does to the image goes through a method of the component (`ZoomImageView.zoomIn()`), and the enabled
    state comes from a property of the component

## Ribbon And Caption Bar (main window, image editor window)

* The main window is a `Stage` with the `MenuChromePane` of PaneliumFX as its content, the `ChromePane` with a docked
  ribbon; `MainWindow` sets it up with `useChromeFrame` like every window
  * The caption bar (`captionLeftItems`, `captionTitlePosition`), the ribbon (`FXMenuPane`: tab, group, small box,
    `collapsible`, `fileTab`, `backstageContent`) and the body are defined completely in the FXML
  * The ribbon builds the groups of its ACTIVE tab and the backstage the content of its SELECTED entry only; the view
    activates the tab and selects the entry in `initialize`
  * The ribbon knows no shortcuts: the view registers them at the scene (`registerShortcuts`); a shortcut presses the
    button of its action, so a disabled action stays inert
  * The backstage (`FXBackstageMenuPane`) has the pages "New", "Open" and "Save" as `items`, each with its `content` in
    the FXML, and the icon only actions "Settings" and "Exit" as `quickActions`; "New" is selected on every opening
    * The `onAction` of a `FXBackstageQuickAction` is a Kotlin function, so the view sets it in `initialize`; its icon
      and tooltip are declared in the FXML
    * An action closes the backstage before it runs, the quick actions included
    * The entries of the recent files and folders are `EntryButton`s, created by the view once per entry
  * A test finds the buttons by `fx:id`; the elements of the backstage only exist while the "File" tab is open and their
    page is selected, `RibbonSupport` (test) opens both
  * The rules below apply to every entry of the ribbon as well, with `Button` instead of `MenuItem`

## Menu And Toolbar (other windows)

* Menu and toolbar are defined completely in the FXML of the window, as `MenuBar`, `Menu`, `MenuItem` and `ToolBar`
  with `Button` entries
  * Text: `text="%key"` of the bundle; a toolbar button without text carries its text as `Tooltip` (`%key`)
  * Shortcut: the `accelerator` element with a `KeyCodeCombination`; every modifier is named
    (`control="DOWN" shift="UP" alt="UP" meta="UP" shortcut="UP"`), because the constructor requires them all
  * Enabled state: a fixed one is `disable="true"` in the FXML; one that follows the state of the window is bound
    to a binding of the view model in the view
  * Action: `onAction="#onName"` on the entry, a method of the view that calls ONE method of the view model; the
    menu entry and the toolbar button of the same action name the same method
  * An entry without a function yet has no handler and is `disable="true"`
* FORBIDDEN: an own class or a list that defines an action in code (text, icon, shortcut, handler) and is
  presented by menu and toolbar; the FXML is the one definition
  * Icon: `<graphic><HocalIcon name="open"/></graphic>`; the helper `HocalIcon` (`ui-tooling`) resolves the name
    through `HocalIcons`, so no file name stands in the FXML
* `MainWindowView.fxml` is the built example of the ribbon, the templates are the example of menu and toolbar

## Properties And Bindings

* The rules of `ui-styling` apply; `TemplateWindowViewModel.title` shows it, `MainWindowViewModel.title` is the
  built example
  * The window binds to it (`titleProperty().bind(viewModel.title)`); it does not copy the value
  * A binding on the injected bundle is built lazily, because the bundle arrives after the constructor
* A model that never changes (the project) is bound by the VIEW itself, as a BINDING without dependencies
  (`Bindings.createObjectBinding({ ProjectManager.projectProperty })` in `MainWindowView.initialize`); the state the
  user chooses (the selection) is a property of the view model (`MainWindowViewModel.selectedFolder`), whose start
  value the view sets in `initialize`; a property that holds a `ProjectProperty` is FORBIDDEN

## Demo

* A demo shows REAL windows and REAL dialogs of the application ONLY, built as the application builds them
  * FORBIDDEN: a demo of a single component, and a window or dialog the demo puts together itself out of components
  * FORBIDDEN: a control of the demo that repeats one of the application (zoom, select, rename, save); such an action is
    tried in the real window that offers it
  * Allowed beside the real window: a small stage with buttons that open it, one per variant, where it needs an owner or
    has variants; and sample data in place of the files of the user
* EVERY window and EVERY dialog MUST come with a demo, created in the SAME change set; `MainWindowDemo.kt` and
  `MainWindowDemoApplication.kt` are the template
* The demo lives in the source set `demo` of `app/ui`, in `app/ui/src/demo/kotlin` - NEVER in `main` or `test`
  * It sees the production code and its runtime classpath; nothing depends on it and it never ships
  * The package is mirrored: `ui.window` or `ui.dialog`
  * `<Name>Demo.kt` holds ONLY the top level `fun main`
  * The Java FX `Application` is the class `<Name>DemoApplication` in a file of its own
    (the launcher MUST NOT be a subclass of `Application` while the demo runs on the class path)
  * FORBIDDEN: a test class in the source set
* Files (settings, status, templates, projects) are written into a new temporary folder, NEVER to those of the user;
  a window that needs a project gets the one of `DemoProject`, imported through the `ProjectManager`
  * Sample data is fixed; the demo itself reads no clock
  * The texts of the demo itself are plain English, no I18N; a demo is a tool of the developer
* It is started with the task `runDemo<Name>` of the group `demo`, for example `gradlew :app:hocal-ui:runDemoMainWindow`
  * The build creates one task per file `<Name>Demo.kt` of the source set, so a new demo needs no build change
    and the Gradle tool window of the IDE lists it for a double click
  * `gradlew :app:hocal-ui:runDemo -Pdemo=<Name>` does the same by name; without the property it fails with a hint
  * FORBIDDEN: a session or an agent starts a demo; only the user does, because it opens a window
  * FORBIDDEN: `build`, `check` or `test` starting a demo, or another task depending on a demo task
* `check` compiles the demos, so they keep up with the application; Kover and Dokka exclude the source set

## Location

* Window classes MUST be placed under the root package in `ui.window`, one class per file
* Window FXML MUST be placed in the same directory within the resource directory
