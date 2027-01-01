---
name: component
description: Architecture of a Java FX component (NOT a window) - structure, binding to the FX models. Load before a Java FX component is created or changed.
---

# Java FX Components

* The rules of `ui-architecture` apply; how a caller declares and binds a component is described there. Its texts and
  look follow `ui-styling`
* A component with business logic has a controller as fourth class (`ui-architecture`); one that only shows has none
* Templates: `TemplateComponent.kt`, `TemplateComponentView.kt`, `TemplateComponentViewModel.kt`,
  `TemplateComponentController.kt`, `TemplateComponentView.fxml` under `templates/`; `GalleryItem` with its view, view model and FXML is the built example

## Structure

* The FXML always contains the complete component content and uses the `fx:root` notation
* The component is assembled through any FX Node class; integration always happens via `root`
* A component whose view registers anything global keeps the `ViewTuple` (the view) of its FXML in a private field,
  see `fx-component-lifecycle`; one that registers nothing (`GalleryItem`) keeps the view model only

## Model Binding

* A component editing project data is bound to the FX models of `lib/fx-model` (`fx-model` skill); `ProjectTree` is the
  template
  * It MUST NOT copy the data, MUST NOT own a state of its own, never reaches the plain object and never builds a
    model; tree items only present the model
* EVERYTHING the component shows or reads from outside is a PROPERTY of the component: `projectProperty`,
  `folderProperty`, `selectedFolderProperty`
  * Offered only if production code binds or observes it; otherwise a plain `var` is enough (`ui-architecture`)
  * Typed with the model interface, `ObjectProperty<ProjectContainerModel?>`; the project root and a folder are one
    case, the holder `ProjectProperty` enters as `ProjectContainerModel`
  * The view model of the component owns the property and takes the model with a listener on it; before that the
    component shows nothing
* What such a property holds is the CHOICE of a model (a selection, a tile's medium, the project it shows); the model
  itself is fixed, so a component never handles an exchange inside it
  * The one `ProjectProperty` of the `ProjectManager` stays the same, only the `Project` inside it is exchanged
  * The medium of a tile or of a preview: one component per medium, released with its screen state
  * If the application really replaces the model while the component lives, the registration at the old model MUST be
    released and built up anew for the new one - by `showingBinding()`, never by writing `null` into the property
* FORBIDDEN: code and tests for a case the application cannot produce - an exchange that never happens, a `null` that
  never occurs - not even "for completeness"; a plan or this pattern does not replace this check
* A `ProjectFolder` is equal to another by VALUE, its model to itself only: everything that has to find a folder again
  (selection, expanded state) is keyed by the model, in a plain `HashMap` or with `===`
* The long-lived model is observed with an `InvalidationListener` bound to `showingBinding()` (`fx-component-lifecycle`)
* Icons that depend on a state (`folder` and `folder-open`) are reached through `HocalIcons`; the cell follows the state
  through a listener on the item
* Both directions MUST be proven by tests on the real controls, see the `testing` skill
