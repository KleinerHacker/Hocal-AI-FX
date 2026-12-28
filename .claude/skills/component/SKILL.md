---
name: component
description: Basic architecture for a Java FX component (NOT a window); required to create or edit Java FX components.
---

# Java FX Components

## Template

* Adopt the design and architecture (Component, View, ViewModel) of the templates under `templates/`:
  `TemplateComponent.kt`, `TemplateComponentView.kt`, `TemplateComponentViewModel.kt`,
  `TemplateComponentView.fxml`; names and content are replaced for the new component
* `GalleryItem`, `GalleryItemView`, `GalleryItemViewModel` and `GalleryItemView.fxml` are the built example the
  templates follow
* The templates omit the license header; every real source file carries it

## Structure

* The FXML always contains the complete component content and uses the `fx:root` notation
* The component is assembled through any FX Node class; integration always happens via `root`
* The constructor of a component has NO required parameter (a dialog is the exception, see the `dialog` skill)
  * What the component needs (a model, a state) is handed in through a property (`mediaProperty`), see "Model
    Binding"
  * A parameter is allowed ONLY with a default value and ONLY so that a test can replace it; production code never
    passes it, the default always applies
* A component whose view registers anything global keeps the `ViewTuple` (the view) of its FXML in a private field,
  see `fx-component-lifecycle`; one that registers nothing (`GalleryItem`) keeps the view model only
* Classes live under the root package in `ui.component`, one class per file; the FXML in the same directory of the
  resource directory

## Properties Of A Component

* A property that a component or a window offers is a Kotlin `val <name>Property` with a getter, NEVER a
  `fun <name>Property()`; this includes the properties of the event handlers
  * `val onExportProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onExport`
  * The `var onExport` that delegates to it stays, because the FXML loader needs the setter
  * The properties Java FX itself brings (`textProperty()`, `titleProperty()` of a stage) stay functions

## Model Binding

* A component editing project data is bound to the FX models of `lib/fx-model` (`fx-model` skill)
  * It MUST NOT copy the data, MUST NOT own a state of its own, never reaches the plain object and never builds a
    model; tree items only present the model
  * `ProjectTree` (`ui.component`) is the template: the project node itself is the root of the tree, and the
    component observes that model while it is on screen
* A component is DECLARED in an FXML file (of a window, a dialog or another component)
  * Its constructor has NO parameters, and the FXML carries NO attribute and NO expression for its model
    * FORBIDDEN: a constructor argument, `@NamedArg`, `project="$controller.project"` or any other way to hand a model
      over through the FXML
    * The FXML only declares the component with an `fx:id`: `<ProjectTree fx:id="tree"/>`
  * EVERYTHING the component shows or reads from outside is a PROPERTY of the component: `projectProperty`,
    `folderProperty`, `selectedFolderProperty`
    * Typed with the model interface, `ObjectProperty<ProjectContainerModel?>`; the project root and a folder are one
      case. The holder `ProjectProperty` enters as `ProjectContainerModel`
    * The view model of the component owns the property and takes the model when the property gets its value, with a
      listener on it; before that the component shows nothing
  * The view of the CALLER binds it in `initialize`, with `bind` - never in the FXML and never with `set`
    * `tree.projectProperty.bind(project)` (the binding of the project is created in the view itself),
      `gallery.folderProperty.bind(viewModel.selectedFolder)`,
      `statusBar.selectedFolderProperty.bind(viewModel.selectedFolder)`
    * A state that the component writes itself and the caller keeps in step is bound both ways:
      `tree.selectedFolderProperty.bindBidirectional(viewModel.selectedFolder)`
    * The order follows the dependency: the property that the others need (the project) is bound first
    * Only tests and demos write a property directly with `set`
  * The view model of the caller offers
    * a model that never changes (the project) NOT at all: the view of the caller creates the BINDING without
      dependencies itself (`Bindings.createObjectBinding({ ProjectManager.projectProperty })`), never a property that
      holds it
    * a model that the user chooses (the selection) as a property, `MainWindowViewModel.selectedFolder`
* "Property in property" never occurs: the holder `ProjectProperty` is an `ObservableValue`, so it is NEVER the value
  type of a property (`ObjectProperty<ProjectProperty>` is FORBIDDEN); the models of the entries are only
  `Observable` and are held in a property of the interface type
* A model is fixed, so a component never handles its exchange; what it holds in a property is the CHOICE of
  a model (a selection, a tile's medium, the project it shows), not a value that is replaced inside it
  * The one `ProjectProperty` of the `ProjectManager` stays the same (only the `Project` inside it is exchanged)
  * The medium of a tile or of a preview: one component per medium, released with its screen state
  * A model that the application really replaces while the component lives, and that no other component
    owns, is bound through the same property; the registration at the model MUST be released when
    the model is replaced, and built up anew for the new one - by `showingBinding()`
    (`fx-component-lifecycle`), never by writing `null` into such a property
* FORBIDDEN: code for a case the application cannot produce - an exchange that never happens, a `null` that never
  occurs - not even "for completeness", and no exchange tests for it; the plan and the component pattern do not
  replace this check
* A `ProjectFolder` is a data class and equal to another by VALUE, but its model is equal to itself only
  * Everything that has to find a folder again - selection, expanded state - is keyed by the model, in a plain
    `HashMap` or with `===`
* The long-lived model is observed with an `InvalidationListener` bound to `showingBinding()`
  (`fx-component-lifecycle`)
* Icons that depend on a state (e.g. `folder` and `folder-open`) are reached through `HocalIcons`
  only; the cell follows the state through a listener on the item
* Both directions MUST be proven by tests on the real controls, see the `testing` skill

## Properties And Bindings

* The rules of `ui-styling` apply; `TemplateComponentViewModel.name`, `GalleryViewModel.empty` and
  `MainWindowViewModel.title` are the built examples
* A model is NOT a plain value; a state that has to follow a long-lived model only between `onShow` and `onHide`
  (`fx-component-lifecycle`) stays a property

## UI Elements

* Every UI element of the component, a context menu included, is declared in its FXML; the view model holds no node, see
  "UI Elements In FXML" of `ui-styling`. What a component hands over to its caller, for instance the choice of an entry of
  its context menu, is an `EventHandler` property like `Gallery.onExport`

## Demo

* EVERY component MUST come with a demo that shows it on its own, without the main window, created in the SAME
  change set as the component; `GalleryItemDemo.kt` and `GalleryItemDemoApplication.kt` are the template
* The demo lives in the source set `demo` of `app/ui`, in `app/ui/src/demo/kotlin` - NEVER in `main` or `test`
  * It sees the production code and its runtime classpath; nothing depends on it and it never ships
  * The package of the component is mirrored: `org.pcsoft.app.hocal.app.ui.component`
  * `<Component>Demo.kt` holds ONLY the top level `fun main`
  * The Java FX `Application` is the class `<Component>DemoApplication` in a file of its own
    (the launcher MUST NOT be a subclass of `Application` while the demo runs on the class path)
  * FORBIDDEN: a test class in the source set
* The demo binds the component the way the real window does (a property with `bind`; the demo owns the state it
  writes, so it may use `set` for that) and offers controls for EVERY change
  the component has to follow
  * For a bound model: add, remove, rename, write past the model and call `refresh()`, select from
    outside, switch the component invisible; exchange the object of the holder and bind `null` only where the
    application can produce it
  * Sample data is fixed; the demo reads no clock
  * The texts of a demo are plain English, no I18N; a demo is a tool of the developer, no part of
    the application
* It is started with the task `runDemo<Component>` of the group `demo`, for example `gradlew :app:hocal-ui:runDemoGalleryItem`
  * The build creates one task per file `<Component>Demo.kt` of the source set, so a new demo needs no build change
    and the Gradle tool window of the IDE lists it for a double click
  * `gradlew :app:hocal-ui:runDemo -Pdemo=<Component>` does the same by name; without the property it fails with
    a hint
  * FORBIDDEN: a session or an agent starts a demo; only the user does, because it opens a window
  * FORBIDDEN: `build`, `check` or `test` starting a demo, or another task depending on a demo task
* `check` compiles the demo, so it keeps up with the component; Kover and Dokka exclude the source set
