---
name: window
description: Architecture of a Java FX window - PaneliumFX frame, structure, ribbon, menu and toolbar, editor windows. Also holds the rules of the demos. Load before a Java FX window is created or changed, and before a demo of a window or dialog is created or changed.
---

# Java FX Windows

* The rules of `ui-architecture` apply, those for declaring and binding components included; texts and look follow
  `ui-styling`
* A window with business logic has a controller as fourth class (`ui-architecture`); one that only shows has none
* Templates: `TemplateWindow.kt`, `TemplateWindowView.kt`, `TemplateWindowViewModel.kt`, `TemplateWindowController.kt`,
  `TemplateWindowView.fxml` under
  `templates/`; `MainWindow` with its view, view model and FXML is the built example

## Before The Start

* You MUST ask the user which properties apply to the window - ALL of them are relevant:
  * Window title
  * Modal?
  * Window size
  * Window position (relative to a parent?)
  * Fix the window size?
  * Is an icon required, and if so, which one or should a new one be generated?

## Structure

* The window is assembled through the `Stage` class; integration always happens via the `scene`
  * It loads its view with `FluentViewLoader` and the resource bundle `messages/bundle`
  * It sets size, minimum size, icons (`HocalIcons`) and position itself
  * Its title is bound to the view model (`titleProperty().bind(viewModel.title)`)
* The FXML always contains the complete window content, the components included

## Window Frame - ChromePane

* EVERY window of the application (every `Stage`) MUST use the `ChromePane` of PaneliumFX as its frame, so that the
  frame can be styled like the rest of the application; dialogs are NOT windows in this sense
  * FORBIDDEN: a window with the frame of the operating system (`StageStyle.DECORATED`, `UTILITY`, ...)
  * The one exception is `SplashWindow`: it has no frame at all (`StageStyle.TRANSPARENT`, no `ChromePane`), because
    only its picture is meant to be seen
* The root of the FXML is the `ChromePane`, its content is the layout of the window with the `fx:id`s of the controller
* The stage gets the frame with `useChromeFrame(tuple.view)` (`ui-tooling`), before it is shown
* A plain `ChromePane` has NO ribbon; the ribbon (`MenuChromePane`, `FXMenuPane`) belongs to the main window, the
  image editor window and the video editor window ONLY and MUST NOT appear in the templates or in another window
* A window that can only be closed locks the other actions on its `ChromePane`: `minimizable="false"`, and
  `maximizable="false"` if it is resizable (a window that is not resizable cannot be maximized anyway)
  * The caption bar then shows the close button only; FORBIDDEN: hiding caption buttons with a style sheet or taking a
    maximized or minimized state back by code
  * This applies to every window of a fixed size; `SettingsWindow` is resizable, locks both and sets its minimum size
* The size of the stage includes the frame: the content plus 24 in width and plus 58 in height

## Actions - Ribbon, Menu And Toolbar

* The FXML is the one definition of an action; FORBIDDEN: an own class or a list that defines it in code (text, icon,
  shortcut, handler)
* Every entry (`Button` of the ribbon or toolbar, `MenuItem`)
  * Text: `text="%key"`; a button without text carries its text as `Tooltip` (`%key`)
  * Icon: `<graphic><HocalIcon name="open"/></graphic>` (`ui-tooling`)
  * Enabled state: a fixed one is `disable="true"` in the FXML; one that follows the state of the window is bound
    to a binding of the view model in the view
  * Action: `onAction="#onName"`, a method of the view that calls ONE method of the view model; all entries of the same
    action name the same method
  * An entry without a function yet has no handler and is `disable="true"`

### Menu and toolbar (other windows)

* Defined as `MenuBar`, `Menu`, `MenuItem` and `ToolBar` with `Button` entries; the templates are the example
* Shortcut: the `accelerator` element with a `KeyCodeCombination`; every modifier is named
  (`control="DOWN" shift="UP" alt="UP" meta="UP" shortcut="UP"`), because the constructor requires them all

### Ribbon and caption bar (main window, editor windows)

* The content is the `MenuChromePane`, the `ChromePane` with a docked ribbon; `MainWindowView.fxml` is the example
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
* The elements of the backstage only exist while the "File" tab is open and their page is selected; in a test
  `RibbonSupport` opens both

## Editor Windows

* `ImageEditorWindow` and `VideoEditorWindow` extend `EditorWindow`; they have NO owner and no modality, so they stand
  on their own in the task bar
* Such windows belong to `EditorWindows` (`ui.window`), one per main window: one window per medium, closed when the
  medium leaves the project or the project is replaced
  * The main window asks before it replaces the project or closes while one of them is open
  * A new kind of window on a medium is opened and closed there as well
  * View models hold no windows, so the registry belongs to the view side
* Their ribbon has the tab "View" and NO file menu: neither `fileTab` nor `backstageContent` is set
  * What the ribbon does to the image goes through a method of the component (`ZoomImageView.zoomIn()`), and the enabled
    state comes from a property of the component
  * The tab of the video editor has no group yet

## Demo

* EVERY window and EVERY dialog MUST come with a demo, created in the SAME change set; `MainWindowDemo.kt` and
  `MainWindowDemoApplication.kt` are the template
* A demo shows REAL windows and REAL dialogs of the application ONLY, built as the application builds them
  * FORBIDDEN: a demo of a single component, a window or dialog the demo puts together itself, and a control that repeats
    one of the application (zoom, select, rename, save)
  * Allowed beside the real window: a small stage with buttons that open it, one per variant, where it needs an owner or
    has variants; and sample data in place of the files of the user
* The demo lives in the source set `demo` (`app/ui/src/demo/kotlin`), NEVER in `main` or `test`, in the mirrored package
  `ui.window` or `ui.dialog`
  * It sees the production code and its runtime classpath; nothing depends on it and it never ships
  * `<Name>Demo.kt` holds ONLY the top level `fun main`; the Java FX `Application` is the class `<Name>DemoApplication`
    in a file of its own (the launcher MUST NOT be a subclass of `Application` while the demo runs on the class path)
  * FORBIDDEN: a test class in the source set
  * `check` compiles the demos; Kover and Dokka exclude the source set
* Files (settings, status, templates, projects) are written into a new temporary folder, NEVER to those of the user;
  a window that needs a project gets the one of `DemoProject`, imported through the `ProjectManager`
  * Sample data is fixed; the demo itself reads no clock
  * The texts of the demo itself are plain English, no I18N
* The build creates the task `runDemo<Name>` (group `demo`) per file `<Name>Demo.kt`, so a new demo needs no build change:
  `gradlew :app:hocal-ui:runDemoMainWindow`, or `gradlew :app:hocal-ui:runDemo -Pdemo=<Name>`
  * ONLY the user starts a demo, because it opens a window; FORBIDDEN: a session, an agent, `build`, `check` or `test`
    starting one, and another task depending on a demo task
