---
name: fx-component-lifecycle
description: Pattern for a Java FX component that registers itself somewhere global while it is on screen - listener, subscription, timer - and releases the registration again. Load before a view registers or deregisters anything outside itself, and before touching showingBinding.
---

# Component Lifecycle

* Applies to EVERY Java FX component that registers itself outside its own object graph while it is on screen: listener
  of a storage or a service, subscription, timer, scheduled task, watch service
* The registration MUST be bound to the SCREEN STATE OF THE COMPONENT, never to the window

## Screen State

* The screen state MUST be read through the `showingBinding()` extension function on `Node`; it is `true` while the node
  is visible, belongs to a scene and that scene belongs to a shown window (simplified in `templates/ShowingBinding.kt`)
* FORBIDDEN: `window.onShowing` / `window.onHiding` or `setOnShown` in a view
  * They assign instead of add and silently replace a handler the stage already carries
* FORBIDDEN: following the window yourself through `sceneProperty` plus `windowProperty` listeners
  * The listeners pile up on every scene change and the window is the wrong reference point anyway
* FORBIDDEN: binding the registration to `visibleProperty` alone
  * A closed window leaves the node visible, so the registration would survive the window

## Pattern

```kotlin
// Kept as a field: a garbage collected binding stops notifying, and the registration would stay.
private lateinit var showing: BooleanBinding

override fun initialize(location: URL?, resources: ResourceBundle?) {
    showing = pnlRoot.showingBinding()
    showing.addListener { _, _, onScreen -> if (onScreen) viewModel.onShow() else viewModel.onHide() }
}
```

* The view holds the binding in a FIELD, never in a local variable, and registers exactly one listener on it
  * `Bindings.select*` attaches itself with weak listeners; a binding nobody references is collected
    and never fires again, leaving the global registration in place forever
* The component class MUST keep the `ViewTuple` (the view) of its FXML in a field
  * Otherwise the view with its binding is collected, `onShow` never runs and the registration is lost without any error
* The registration itself MUST live in the view model, which offers `onShow()` and `onHide()`; the two MUST be symmetric
  * The chain `global registry -> view model -> view` leaks, so it MUST exist only between `onShow` and `onHide`
* The listener object MUST be kept as a field of the view model
  * A method reference creates a new instance per call, so removing it again would not find it
* A global registry MAY notify on any thread; the view model MUST dispatch with `runOnFxThread { ... }` (`ui-tooling`)

## Testing

* All three ways off screen MUST be covered: component set invisible, component removed from the scene, window hidden
* Reaching the state again MUST restore the registration, which is proven by a further change being
  noticed
