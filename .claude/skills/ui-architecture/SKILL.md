---
name: ui-architecture
description: Source code architecture of the Java FX UI module app/ui - MVVM FX, the four classes View, ViewModel, Controller and FXML and where business logic lives, UI elements in FXML, properties vs. bindings, how a component is declared and bound. Load before creating or changing anything under app/ui (Kotlin, FXML, view model), together with the `component`, `dialog` or `window` skill where one of them applies.
---

# Architecture

* ALWAYS use MVVM based on the MVVM FX framework, extended by a controller for the business logic
  * MVVM FX creates views and view models through their constructor without parameters; there is no injector and no
    registry
* Classes live under the root package in `ui.component`, `ui.window` or `ui.dialog`, one class per file; the FXML lives in
  the same directory of the resource directory
  * Every package that holds a view or a view model is opened to `javafx.fxml` and `de.saxsys.mvvmfx` in
    `module-info.java`
* The constructor of a component or a window has NO required parameter; a dialog is the only exception
  * What it needs from outside (a model, a file, a start state) is a property, or a method used before a window is shown
  * A parameter is allowed ONLY with a default value and ONLY so that a test can replace it; production code never
    passes it (`MainWindow(statusFile = AppHome.statusFile)`)
* A property that a component or a window offers is a Kotlin `val <name>Property` with a getter, NEVER a
  `fun <name>Property()`; this includes the properties of the event handlers
  * `val onExportProperty: ObjectProperty<EventHandler<ActionEvent>?> get() = viewModel.onExport`
  * The `var onExport` that delegates to it stays, because the FXML loader needs the setter
  * The properties Java FX itself brings (`textProperty()`, `titleProperty()` of a stage) stay functions
* A component or a window offers `val <name>Property` ONLY if production code binds or observes it
  * A value that a caller only sets once is a plain `var` without the getter, for instance `ImageOperationGroupPane.group`
  * A getter that production code no longer uses is removed in the same change

# The Four Classes

* A window or component consists of View, ViewModel and FXML; business logic is a fourth class, the CONTROLLER
  `<Name>Controller` in the same package
* FORBIDDEN: business logic in a view, a view model, a window class or a component class
  * Business logic: changing the project, starting a background task (`ui-async`), reading or writing files and
    clipboards, the order of the steps of an action
* A window or component that only shows has NO controller; one is never created empty
* An operation outside of a window that computes, for instance an editor tool, has a controller as well
  (`CropController`)

## Controller

* It holds the flow of an action: what is checked, what is done, what follows
* FORBIDDEN in a controller: dialogs, controls, `@FXML`, texts of the message bundle
  * A text it needs, a default name for instance, is a parameter
* What it has to ask or tell the user comes from the view as a callback, or as an interface if there are several
  (`MainWindowPrompts`)
* A failure that needs a text of its own is a type (`ImageEditFailure`); the view model turns it into the text
* It is `internal`, needs no constructor parameter from production code and belongs to ONE view model
  * What a test replaces is set by a method (`MainWindowController.useFiles`)
* Logic that is a unit of its own (`MediaExport`, `DragExport`, `SystemClipboard`, `FilterRuntime`) stays a class of its
  own, which the controller uses
* It has a developer test of its own, `<Name>ControllerTest`, without a window (`testing`)

## View Model

* Holds the state of the display, reads the models and owns the controller (`private val controller`)
* Turns what is selected into the arguments of the controller and takes over its results into the display state
* It MAY read the singleton `ProjectManager`; it MUST NOT change the project, submit a task or touch a file

## View, Window And Component

* The view binds, asks the user with dialogs and calls the view model only
  * It MAY bind to observable state of models and settings; it MUST NOT call an operation of `ProjectManager`,
    `AsyncTasks` or a store
* A window class and a component class call the view model only as well
* `fx:controller` of an FXML names the VIEW (the code behind of MVVM FX), never a controller of this rule

# UI Elements In FXML

* EVERY UI element MUST be declared in the FXML file of its component, window or dialog: controls, menus and menu
  entries, context menus, tooltips, separators, icons (`HocalIcon`), layout nodes, components
  * A context menu belongs in the FXML of the component that opens it (`<fx:define>` and an `fx:id`); the view only
    shows it
* FORBIDDEN: creating a UI element in Kotlin code, and holding one in a view model (a `ContextMenu`, a `Node`, a
  `Label` as a property or a field of a view model)
  * What the component has to hand over to the caller (the choice of a menu entry) is an `EventHandler` property of the
    component, like `onAction` of a button (`Gallery.onExport`); the caller writes it in its FXML as
    `onExport="#method"`
* Exceptions are only what the FXML cannot express: elements created once per entry of the data (a tile per medium
  is a component with an FXML of its own, created by the view), and the plain `Alert` and the file choosers of the
  system in `HocalDialog`
* A different way MUST be asked of the user first, never decided alone

# Properties And Bindings

* A value that follows from other observables (an enabled state, a text built from input, a title built from the
  resource bundle) is a BINDING, never a property that a listener or a method writes afterwards
  * The tools are `Bindings.isEmpty(list)`, `property.isNull`, `property.not()`, `Bindings.createStringBinding`,
    `Bindings.createBooleanBinding` and `observableValue.flatMap { }` / `map { }`
  * `GalleryViewModel.empty` and `MainWindowViewModel.title` are the built examples; a binding on the injected bundle is
    built lazily, because the bundle arrives after the constructor
* Properties are ALWAYS connected with `bind`, `bindBidirectional`, `flatMap { }` and `map { }`
  * FORBIDDEN: copying a value from one property into another with a listener or a method; `other.set(f(this))` in a
    listener is the sign of a missing binding
  * A listener is for what a binding cannot do: an action such as rebuilding content or registering at a model
* A property stays a property only if it cannot be derived
  * A plain value written from outside (a text, a number, a flag)
  * A state that an action of the user or an operation sets, kept read-only from outside through a
    `ReadOnly...Wrapper`
  * A state that follows a long-lived model only between `onShow` and `onHide` (`fx-component-lifecycle`)
* NEVER an FX property (or any observable value) as the value of another FX property, e.g.
  `ObjectProperty<ObjectProperty<T>>` or `ObjectProperty<ProjectProperty>`
  * Unwrap it with `flatMap { }`; if that is impossible, the user MUST be asked before anything else is built

# Declaring And Binding A Component

* A window, a dialog or a component DECLARES a component in its FXML with an `fx:id` only:
  `<ProjectTree fx:id="tree"/>`
  * FORBIDDEN: handing a model over through the FXML or the constructor - an attribute, an expression
    (`project="$controller.project"`), `@NamedArg`, an argument
* The VIEW of the caller binds the properties of the component in `initialize`, with `bind`, never with `set` (only tests
  use `set`)
  * `tree.projectProperty.bind(project)`, `gallery.folderProperty.bind(viewModel.selectedFolder)`
  * A state that the component writes itself is bound both ways:
    `tree.selectedFolderProperty.bindBidirectional(viewModel.selectedFolder)`
  * The property that the others need (the project) is bound first
* A model that never changes (the project) is NOT offered by the view model of the caller: its view creates a BINDING
  without dependencies (`Bindings.createObjectBinding({ ProjectManager.projectProperty })`), never a property that holds
  it
* A model that the user chooses (the selection) is a property of the view model of the caller
  (`MainWindowViewModel.selectedFolder`), whose start value the view sets in `initialize`
