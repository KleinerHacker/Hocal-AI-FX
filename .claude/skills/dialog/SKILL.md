---
name: dialog
description: Basic architecture of a Java FX alert (dialog) component; required to create or edit Java FX alerts (dialogs).
---

# Java FX Dialogs

## Template

* Adopt the design and architecture (Component, View, ViewModel) of the templates under `templates/`, the same
  pattern as the `window` skill: `TemplateDialog.kt`, `TemplateDialogView.kt`, `TemplateDialogViewModel.kt`,
  `TemplateDialogView.fxml`; names and content are replaced for the new dialog
* `Alert` fixes the result type to `ButtonType`; a dialog that returns data reads it from its view
  model after `showAndWait()`, as `TemplateDialog.showAndSelect()` does
* `PasswordChoiceDialog`, `PasswordChoiceDialogView`, `PasswordChoiceDialogViewModel` and
  `PasswordChoiceDialogView.fxml` are the built example the templates follow
* The templates omit the license header; every real source file carries it

## Structure

* The dialog is based on the `Alert` class; integration always happens through the `dialogPane`
* A dialog is the EXCEPTION to the constructor rule of components and windows: its constructor MAY take parameters
  (the owner window, the data it shows), because a dialog is stateful through its initialization
  * The constructor hands them to the view model and sets owner and modality, as `PasswordChoiceDialog` does
* A dialog that the plain `Alert` already covers MUST stay a plain `Alert`
  * This is the case when caption, message, icon and buttons are all it shows
  * FORBIDDEN: an FXML, a view, a view model or a dialog class of its own for such a dialog
  * It is built where it is shown, in the object class `HocalDialog`
  * The standard buttons of Java FX (`ButtonType.OK`, `ButtonType.YES`, ...) MUST be used, because
    Java FX translates them itself; a button MUST NOT be translated through the message bundle again
* Only a dialog that shows more than the plain `Alert` offers - a details pane for instance - gets
  content of its own
  * The FXML then holds the complete dialog content, the components included
  * A component is declared in the FXML without any attribute for its model and bound by the VIEW in `initialize`
    with `bind`, exactly as in a window; see "Model Binding" of the `component` skill
  * The content is placed into the `dialogPane`, whose own header MUST be dropped
* You MUST ask the user which properties apply to the dialog - ALL of them are relevant:
  * Dialog title
  * Dialog parent?
  * Dialog buttons (options)?
  * Dialog default action (when the dialog is closed with ESCAPE or the 'X' button)?
  * Is an icon required, and if so, which one from the standard Java FX icon set, or must a new one be generated?

## Properties And Bindings

* The rules of `ui-styling` apply; `TemplateDialogViewModel.okDisabled` (`Bindings.isEmpty(value)`) is the template
* The view binds every control to the view model with `bind` or `bindBidirectional`; the result is read from the
  view model, never from a control
* Only the input handed in from outside and the result the user chooses are properties
  * A model that never changes is a binding without dependencies, not a property that holds it, see the `window` skill

## Manual check

* A dialog is looked at by a human being, because an assertion does not see the contrast of an icon,
  the wrapping of a text or a window that does not grow with its content
* EVERY dialog MUST be reachable in a demo, with one button per variant (buttons and details pane); the demo
  rules (source set `demo`, never started by `build`, `check` or `test`, never shipped, started only by the
  user) are those of the "Demo" section of the `component` skill
  * The build creates `runDemo<Name>` tasks for the package `ui.component` only; before the first dialog demo the
    user MUST be asked how the build is extended for `ui.dialog`
* After a dialog was created or changed, the user MUST be asked to look at it in the demo, in the
  light and in the dark colour scheme

## Location

* Dialog classes MUST be placed in `ui.dialog` under the root package, one class per file
* Dialog FXML MUST be placed in the matching directory of the resource directory
* All application dialogs are registered in the object class `HocalDialog` in the sub package `ui` under the root
  package; a new dialog is added there

## Built Dialogs

* `PasswordPromptDialog` (asks the password of an encrypted file) and `PasswordChoiceDialog` (asks whether and with
  which password to save) in `ui.dialog` are the first real examples of the template; the error alert is the first
  plain `Alert`, built by `HocalDialog.error`; `HocalDialog.confirmUnsavedChanges` is a second one (Yes, No, Cancel)
* The dialog classes are reached through `HocalDialog` (`passwordPrompt`, `passwordChoice`, `error`, `confirmUnsavedChanges`), always with the
  main window as owner
* A result with more than two outcomes is a sealed class (`PasswordChoice`: `Cancelled`, `Unprotected`,
  `Protected`), never a `null` that means two things
* A password is read ONCE from the `PasswordField` into a `CharArray` and the fields are cleared; the view model keeps
  only the finished result, and the caller wipes the array. A `PasswordField` only offers `String`, which cannot be
  wiped; this limit is named in the KDoc
* The package `ui.dialog` is opened to `javafx.fxml` and `de.saxsys.mvvmfx` in `module-info.java`
* Demos of dialogs live in `src/demo/kotlin/.../ui/dialog`; the build creates `runDemo<Name>` for both demo packages
  (`ui.component`, `ui.dialog`), and `-Pdemo=<Name>` finds the package by the name
* The icon of a dialog window is set with `useIcon(name)` (`ui.dialog`); the icons `lock`, `error` and `question` exist,
  only in their light variant; the plain alerts show `error` and `question` as their symbol too
* A wrong input is shown by the validation of ControlsFX (`ValidationSupport`: a marker with a tooltip at the field),
  never by a label that appears and moves the layout; the rule itself is a binding of the view model
