---
name: testing
description: Rules for writing tests - JUnit, TestFX for headless Java FX UI tests, package mirroring, coverage and the developer test vs. integration test ("IT" suffix) vs. regression test ("RT" suffix) split. Load before creating or changing any test class.
---

# Testing

* JUnit MUST be used, for Java FX UI tests with TestFX, which MUST run in the background without an open UI
* Every use case MUST be tested; code coverage should reach 100%
* The package structure of the production code is to be mirrored
* EVERY test method is to be documented with a detailed KDoc describing the use case
* ALL test data MUST be written in ENGLISH - sample texts, names, JSON fixtures and expected values
    * Exception: a test that verifies a specific language or locale on purpose

## Categories

* **Developer tests** - unit tests covering individual pieces of functionality; class name without "IT" or "RT"
* **Integration tests** - complete features or performance; class name ends with "IT"
    * ONLY allowed in application modules under `app`, FORBIDDEN in library modules under `lib`
* **Regression tests** - input fed through several classes of one or more libraries, the result compared against a
  fixed reference (e.g. a golden file); class name ends with "RT"
    * ONLY allowed in library modules under `lib`, FORBIDDEN in application modules under `app` - use "IT" there
    * Without the comparison against a fixed reference it stays a developer test without the "RT" suffix

## Time

* A test MUST NEVER read the current time (`now()` of any class, `System.currentTimeMillis()`), so that timestamps stay
  comparable; timestamps are fixed values, for instance `Instant.parse("2026-01-01T10:00:00Z")`
* A comparison MUST NEVER depend on the running time, also not through a production default (e.g. `created` and
  `modified` of `ProjectInfo`, `created` of `HistoryEntry`): both sides get the same fixed values, or the clock is fixed
* The clock is fixed with `AppClock.clock = Clock.fixed(...)` in every module; the previous clock MUST be restored
  afterwards (`@AfterEach`)

## Components, Windows And Dialogs

* A component, a window and a dialog are ONE unit - Component (or Window, Dialog), View, ViewModel and FXML together -
  tested by ONE integration test (`...IT`) named after it, never part by part
    * The test creates the real component, window or dialog, as the application does, and operates its controls;
      `MainWindowIT` is the example with `ApplicationExtension`
    * FORBIDDEN: a test class of its own for a view model, a view or an FXML (`...ViewModelTest`, loading the view with
      `FluentViewLoader`, `tuple.viewModel`, `tuple.codeBehind`)
    * FORBIDDEN: calling a method or reading or writing a property of a view model or a view (`view.selectAll()`); what
      they do is proven through what the user sees and does on the controls
    * Logic that is NOT part of the unit (writing files, name rules, helpers) lives in a class of its own and is tested
      on its own; a view model delegates to it
    * A controller (`ui-architecture`) is such a class: it has a developer test of its own, `<Name>ControllerTest`,
      which needs no window
    * An action that opens a dialog of the system (file and folder chooser) cannot be operated; the logic behind it
      lives in such a class, and only the opening stays in the view
* A test reaches a UI element through its `fx:id`, exactly as TestFX offers it, and operates the element itself: fires
  the menu item, sends the event to the node, presses the button of the dialog pane
    * Lookup: `lookup("#id")` on the scene or the dialog pane; a popup (context menu, shown) is a window of its own and is
      found by its id in `Window.getWindows()`
    * An element without an `fx:id` that a test needs gets one in the FXML; the search by style class (`.list-cell`,
      `.scroll-bar`) is only for parts of a skin, which have no id of their own
    * FORBIDDEN: production code that exposes a UI element, its view (code behind) or a field only so that a test can reach it
      (`internal val`, a public getter, a property of the window or of the component)

## Binding To An FX Model

* A UI component bound to an FX model MUST prove the binding in BOTH directions, on the real controls the user works
  with (the `TextField`, the `TextArea`, the button); the FX models of `lib/fx-model` MAY be read and written directly
    * "UI -> model": what is written into EVERY control MUST stand in the POJO of `lib/model` afterwards, read from the
      POJO itself, not from a property
    * "model -> UI": a value written through the FX model MUST stand in the control afterwards, and so MUST a value
      written on the POJO past the model, followed by `refresh()`
    * Adding, removing and exchanging entries of a list MUST be proven in both directions, including
      that the remaining controls still write to their own entry
    * Exchanging the bound model MUST be proven where a component can get another one (the holder takes another
      object, a selection moves): the controls show the new model and write into it only, the one left behind
      stays untouched
