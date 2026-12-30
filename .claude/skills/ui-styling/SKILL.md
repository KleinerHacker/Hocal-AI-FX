---
name: ui-styling
description: Shared rules of the Java FX UI module app/ui - MVVM FX architecture, UI elements in FXML, properties vs. bindings, how a component is declared and bound, I18N. Load before creating or changing anything under app/ui (Kotlin, FXML, view model, message bundle), always together with the `component`, `dialog` or `window` skill where one of them applies.
---

# Architecture

* ALWAYS use MVVM based on the MVVM FX framework
  * It creates views and view models through their constructor without parameters; there is no injector and no registry,
    view models use the singleton `ProjectManager` directly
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

# I18N

* EVERY text of the UI comes from the resource bundle `messages/bundle`: `%key` in the FXML, `@InjectResourceBundle` in the
  view model
* The keys, the languages and every translation follow the `translation` skill
