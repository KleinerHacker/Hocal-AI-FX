---
Name: component
Description: Basic architecture for a Java FX component (NOT a window); required to create or edit Java FX components.
---

# Java FX Components

## Template

* A simplified template of the pattern is bundled with this skill under `templates/`
  * `TemplateComponent.kt`, `TemplateComponentView.kt`, `TemplateComponentViewModel.kt`,
    `TemplateComponentView.fxml`
  * Their design and architecture MUST be adopted (Component, View, ViewModel); names and content
    are replaced for the new component

## Structure

* The FXML always contains the component content
  * The content is fully defined there
  * The `fx:root` notation MUST be used
* The component is assembled through any FX Node class
  * Integration always happens via `root`
* The component class MUST keep the `ViewTuple` (the view) of its FXML in a private field
  * The `showing` binding lives in the view and its observers hold it only weakly; a view nobody references is
    collected and its registration (`fx-component-lifecycle`) is lost silently

## Model Binding

* A component editing project data MUST be bound to the FX property model of `lib/fx-model`
  * `ProjectTree` (`ui.component`) is the template: the caller passes the `ProjectProperty` of the project once,
    as constructor argument; the project node itself is the root of the tree, and the component observes that
    property model while it is on screen
  * The selection is `selectedFolderProperty()`, typed `ProjectContainerProperty` (the FX counterpart of
    `ProjectContainer`), so the project root and a `ProjectFolderProperty` are one case; it is writable
    from outside
  * The component MUST NOT copy the data and MUST NOT own a state of its own; tree items only present
    the model
* A property model MUST NOT be wrapped in a property of the component: no `ObjectProperty<ProjectProperty?>`,
  `ObjectProperty<ProjectContainerProperty?>`, `ObjectProperty<ProjectMediaProperty?>` or the like ("property in
  property"), unless there is really no other way
  * A model object that stays the same for the whole life of the component is passed ONCE as constructor argument
    * The one `ProjectProperty` of the `ProjectManager` (only the `Project` inside it is exchanged)
    * The medium of a tile or of a preview: one component per medium, released with its screen state
    * The view model takes it once through a `bind(...)`, as `ProjectTreeViewModel` does
  * A model object that changes while the component lives, but is the state of ANOTHER component (the selection of
    the tree), is passed as `ObservableValue<...Property?>` constructor argument
    * The component owns no property for it; the view model derives its values through bindings that depend on
      that observable; the caller connects the owner of the state with it
  * A property holding a property model is allowed ONLY where the component itself owns that state and writes it:
    the selection of `ProjectTree` (`selectedFolderProperty()`), written by the tree and from outside
  * A model object that the application really replaces while the component lives, and that no other component
    owns, is bound through a property of the component; the binding MUST be released when the object is
    exchanged, and built up anew for the new one
  * Releasing a registration at the model is the task of `showingBinding()` (`fx-component-lifecycle`), never of
    writing `null` into such a property
  * FORBIDDEN: the wrapping together with an exchange handling and exchange tests for a case that never happens
* FORBIDDEN: code for a case the application cannot produce - an exchange that never happens, a `null` that never
  occurs - not even "for completeness"; the plan and the component pattern do not replace this check
* Both directions MUST be proven by tests on the real controls, as described in the `testing` skill
* A `ProjectFolder` is a data class and equal to another by VALUE (name, folders, media); everything
  that has to find a folder again - selection, expanded state - MUST work on object identity of the
  property model (`IdentityHashMap`, `===`), never on `equals`, `hashCode` or a plain map
* The long-lived model is observed with an `InvalidationListener` bound to `showingBinding()`
  (`fx-component-lifecycle`); a `ChangeListener` does not report a change inside the wrapped object
* Icons that depend on a state (e.g. `folder` and `folder-open`) are reached through `HocalIcons`
  only; the cell follows the state through a listener on the item

## Properties And Bindings

* A value that follows from other observables is a BINDING, never a read-only property that a listener or a
  method writes afterwards
  * The tools are `Bindings.isEmpty(list)`, `property.isNull`, `property.not()`, `Bindings.createStringBinding`,
    `Bindings.createBooleanBinding` and `observableValue.flatMap { }` / `map { }`
  * The view binds to it (`bind`); it does not copy the value with a listener
  * `TemplateComponentViewModel.hasSelection` shows it; `GalleryViewModel.empty` and `MainWindowViewModel.title`
    are the built examples
* A property stays a property only if it cannot be derived
  * A plain value written from outside (a text, a number, a flag); a property model is NOT such a value, see
    "Model Binding"
  * A state that an action of the user or an operation sets (`selection`), kept read-only from outside through a
    `ReadOnly...Wrapper`
  * A state that has to follow a long-lived model only between `onShow` and `onHide`
    (`fx-component-lifecycle`)
* A listener whose only job is `other.set(f(this))` is the sign of a property that should be a binding

## Location

* Component classes MUST be placed under the root package in `ui.component`
  * Every required class MUST be placed in its own file
* Component FXML MUST be placed in the same directory within the resource directory

## Demo

* EVERY component MUST come with a demo that shows it on its own, without the main window
  * The demo is created in the SAME change set as the component
  * `ProjectTreeDemo.kt` and `ProjectTreeDemoApplication.kt` are the template
* The demo lives in the source set `demo` of `app/ui`, in `app/ui/src/demo/kotlin` - NEVER in `main` or `test`
  * It sees the production code and its runtime classpath; nothing depends on it and it never ships
  * The package of the component is mirrored: `org.pcsoft.app.hocal.app.ui.component`
  * `<Component>Demo.kt` holds ONLY the top level `fun main`
  * The Java FX `Application` is the class `<Component>DemoApplication` in a file of its own
    (the launcher MUST NOT be a subclass of `Application` while the demo runs on the class path)
* The demo binds the component the way the real window does and offers controls for EVERY change
  the component has to follow
  * For a bound model: add, remove, rename, write past the property model and call `refresh()`, select from
    outside, switch the component invisible; exchange the bound object and bind `null` only where the
    application can produce it
  * Sample data is fixed; the demo reads no clock
  * The texts of a demo are plain English, no I18N; a demo is a tool of the developer, no part of
    the application
* It is started with the task `runDemo<Component>` of the group `demo`, for example `gradlew :app:hocal-ui:runDemoProjectTree`
  * The build creates one task per file `<Component>Demo.kt` of the source set, so a new demo needs no build change
    and the Gradle tool window of the IDE lists it for a double click
  * `gradlew :app:hocal-ui:runDemo -Pdemo=<Component>` does the same by name; without the property it fails with
    a hint
  * FORBIDDEN: a session or an agent starts a demo; only the user does, because it opens a window
* `check` compiles the demo, so it keeps up with the component; Kover and Dokka exclude the source set
