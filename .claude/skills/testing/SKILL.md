---
name: testing
description: Rules for writing tests - JUnit, TestFX for headless Java FX UI tests, package mirroring, coverage and the developer test vs. integration test ("IT" suffix) vs. regression test ("RT" suffix) split. Load before creating or changing any test class.
---

# Testing

* JUnit test system MUST be used
* For Java FX UI tests use TestFX framework
  * Must run in the background without an open UI
* Every use case MUST be tested
* Code coverage should reach 100%
* The package structure of the production code is to be mirrored
* EVERY test method is to be documented with a detailed KDoc describing the use case
* ALL test data MUST be written in ENGLISH
    * This covers sample texts, names, JSON fixtures and expected values
    * Exception: a test that verifies a specific language or locale on purpose
* A test MUST NEVER call `now()` - `Instant.now()`, `LocalDateTime.now()` and every other reading of the
  current time (`System.currentTimeMillis()` included) - so that timestamps stay comparable
    * Timestamps are fixed values, for instance `Instant.parse("2026-01-01T10:00:00Z")`
    * A comparison MUST NEVER depend on the running time, also not through a production default (e.g.
      `created` and `modified` of `ProjectInfo`, `created` of `HistoryEntry`): both sides get the same
      fixed values, or the clock is fixed
    * The clock is fixed with `AppClock.clock = Clock.fixed(...)`; the previous clock MUST be restored
      afterwards (`@AfterEach`)
    * `AppClock` is `internal` to `lib/model`, tests of other modules pass fixed timestamps
* A component, a window and a dialog are ONE unit - Component (or Window, Dialog), View, ViewModel and FXML together -
  and MUST be tested as that unit, never part by part
    * The test creates the real component, window or dialog, as the application does, and operates its controls
    * FORBIDDEN: a test class of its own for a view model, a view or an FXML (`...ViewModelTest`, loading the view with
      `FluentViewLoader` in a test, `tuple.viewModel`, `tuple.codeBehind`)
    * FORBIDDEN: calling a method or reading a property of a view model or a view from a test; what a view model
      does is proven through what the user sees and does on the controls
    * The test class of a unit is ONE integration test (`...IT`), named after the component, window or dialog
    * Logic that is NOT part of the unit (writing files, name rules, helpers) lives in a class of its own and is tested
      on its own; a view model delegates to it
    * An action that opens a dialog of the system (file and folder chooser) cannot be operated; the logic behind it
      lives in such a class, and only the opening stays in the view
* A test reaches a UI element through the ID it has in the FXML (`fx:id`), exactly as TestFX offers it, and operates the
  element itself: fires the menu item, sends the event to the node, presses the button of the dialog pane
    * Lookup: `lookup("#id")` on the scene or the dialog pane; a popup (context menu, shown) is a window of its own and is
      found by its id in `Window.getWindows()`
    * An element without an `fx:id` that a test needs gets one in the FXML; the search by style class (`.list-cell`,
      `.scroll-bar`) is only for parts of a skin, which have no id of their own
    * FORBIDDEN: production code that exposes a UI element, its view (code behind) or a field only so that a test can reach it
      (`internal val`, a public getter, a property of the window or of the component)
    * FORBIDDEN: a test that calls an action method of a view (`view.selectAll()`) instead of operating the control
      that carries it
    * View models and FX models are no UI elements; a test MAY read and write them directly where the rule below asks
      for the proof on the real controls as well
* A UI component bound to an FX model MUST prove the binding in BOTH directions
    * The proof MUST be made on the real controls the user works with - the `TextField`, the
      `TextArea`, the button - NOT on the properties of the view model alone
    * Direction "UI -> model": what is written into EVERY control MUST stand in the POJO of
      `lib/model` afterwards, read from the POJO itself, not from a property
    * Direction "model -> UI": a value written through the FX model MUST stand in the
      control afterwards
    * A value written on the POJO past the model, followed by `refresh()`, MUST reach the
      control as well
    * Adding, removing and exchanging entries of a list MUST be proven in both directions, including
      that the remaining controls still write to their own entry
    * Exchanging the bound model MUST be proven where a component can get another one (the holder takes another
      object, a selection moves): the controls show the new model and write into it only, the one left behind
      stays untouched
* Tests are to be split into three categories
    * **Developer tests** - Simple unit tests covering individual pieces of functionality
      * All Test Classes without suffix of "IT" or "RT"
    * **Integration tests** - Tests covering complete features or aiming at performance
      * Identified by Class Name ending with "IT"
      * ONLY allowed in application modules under `app`
      * FORBIDDEN in library modules under `lib`
    * **Regression tests** - Tests feeding input through several classes of one or more libraries
      and comparing the produced result against a fixed reference (e.g. a golden file)
      * Identified by Class Name ending with "RT"
      * ONLY allowed in library modules under `lib`
      * FORBIDDEN in application modules under `app` - use "IT" there instead
      * A test spanning several library classes without comparing against a fixed reference stays
        a developer test without the "RT" suffix
