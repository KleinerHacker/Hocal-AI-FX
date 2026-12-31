---
name: dialog
description: Architecture of a Java FX alert (dialog) - plain Alert vs. own content, HocalDialog, result, passwords, validation. Load before a Java FX dialog is created or changed.
---

# Java FX Dialogs

* The rules of `ui-architecture` apply, those for declaring and binding components included; texts and look follow
  `ui-styling`
* Templates: `TemplateDialog.kt`, `TemplateDialogView.kt`, `TemplateDialogViewModel.kt`, `TemplateDialogView.fxml` under
  `templates/`; `PasswordChoiceDialog` with its view, view model and FXML is the built example

## Before The Start

* You MUST ask the user which properties apply to the dialog - ALL of them are relevant:
  * Dialog title
  * Dialog parent?
  * Dialog buttons (options)?
  * Dialog default action (when the dialog is closed with ESCAPE or the 'X' button)?
  * Is an icon required, and if so, which one from the standard Java FX icon set, or must a new one be generated?

## Structure

* The dialog is based on the `Alert` class; integration always happens through the `dialogPane`
* Every dialog is offered by the object class `HocalDialog` (`ui`) and reached through it only
* A dialog that shows only caption, message, icon and buttons MUST stay a plain `Alert`, built in `HocalDialog`
  * FORBIDDEN: an FXML, a view, a view model or a dialog class of its own for such a dialog
  * The standard buttons of Java FX (`ButtonType.OK`, `ButtonType.YES`, ...) MUST be used, because
    Java FX translates them itself; a button MUST NOT be translated through the message bundle again
* Only a dialog that shows more - a details pane for instance - gets content of its own
  * The FXML then holds the complete dialog content, the components included
  * It is placed into the `dialogPane`, whose own header MUST be dropped
* The constructor of a dialog MAY take parameters (the owner window, the data it shows), because a dialog is stateful
  through its initialization; it hands them to the view model and sets owner and modality
* The icon of the dialog window is set with `useIcon(name)` (`ui.dialog`)

## Input And Result

* Only the input handed in from outside and the result the user chooses are properties; the view binds every control to
  the view model with `bind` or `bindBidirectional`
* `Alert` fixes the result type to `ButtonType`; a dialog that returns data reads it from its view model after
  `showAndWait()`, never from a control, as `TemplateDialog.showAndSelect()` does
* A result with more than two outcomes is a type of its own (sealed class `PasswordChoice`: `Cancelled`, `Unprotected`,
  `Protected`), never a `null` that means two things
* A password is read ONCE from the `PasswordField` into a `CharArray` and the fields are cleared; the view model keeps
  only the finished result, and the caller wipes the array. A `PasswordField` only offers `String`, which cannot be
  wiped; this limit is named in the KDoc
* A wrong input is shown by the validation of ControlsFX (`ValidationSupport`: a marker with a tooltip at the field),
  never by a label that appears and moves the layout; the rule itself is a binding of the view model
  (`TemplateDialogViewModel.okDisabled`)

## Manual Check

* EVERY dialog MUST be reachable in a demo, see the "Demo" section of the `window` skill; the demo has one button per
  variant (buttons and details pane), which opens the dialog through `HocalDialog`
* After a dialog was created or changed, the user MUST be asked to look at it in the demo, in the light and in the dark
  colour scheme; an assertion does not see the contrast of an icon, the wrapping of a text or a window that does not
  grow with its content
